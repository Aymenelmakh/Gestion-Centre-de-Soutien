package ma.ensam.gestioncentre.dao;

import ma.ensam.gestioncentre.config.DatabaseConnection;
import ma.ensam.gestioncentre.model.CoursOption;
import ma.ensam.gestioncentre.model.Inscription;
import ma.ensam.gestioncentre.model.StatutInscription;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** SQL uniquement : aucune règle métier ici, sauf l'atomicité du contrôle de capacité. */
public class InscriptionDAO {

    public enum Resultat { CREEE, REACTIVEE, COMPLET, DEJA_INSCRIT, COURS_INTROUVABLE }

    private static final String COLONNES = "id, eleve_id, cours_id, statut, date_inscription";

    /**
     * Contrôle de capacité + insertion dans UNE transaction. La ligne du cours est verrouillée
     * (FOR UPDATE) : deux inscriptions simultanées sur la dernière place sont sérialisées.
     */
    public Resultat inscrireSiPlaceDisponible(int eleveId, int coursId) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                Integer capacite = null;
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT capacite_max FROM cours WHERE id = ? FOR UPDATE")) {
                    ps.setInt(1, coursId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) capacite = rs.getInt(1);
                    }
                }
                if (capacite == null) { c.rollback(); return Resultat.COURS_INTROUVABLE; }

                Integer existantId = null;
                StatutInscription existantStatut = null;
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT id, statut FROM inscription WHERE eleve_id = ? AND cours_id = ?")) {
                    ps.setInt(1, eleveId);
                    ps.setInt(2, coursId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            existantId = rs.getInt("id");
                            existantStatut = StatutInscription.valueOf(rs.getString("statut"));
                        }
                    }
                }
                if (existantStatut == StatutInscription.ACTIVE) { c.rollback(); return Resultat.DEJA_INSCRIT; }

                int actives = 0;
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT COUNT(*) FROM inscription WHERE cours_id = ? AND statut = 'ACTIVE'")) {
                    ps.setInt(1, coursId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) actives = rs.getInt(1);
                    }
                }
                if (actives >= capacite) { c.rollback(); return Resultat.COMPLET; }

                if (existantId != null) {
                    // (eleve_id, cours_id) est UNIQUE : on réactive l'ancienne inscription annulée
                    try (PreparedStatement ps = c.prepareStatement(
                            "UPDATE inscription SET statut = 'ACTIVE', date_inscription = ? WHERE id = ?")) {
                        ps.setDate(1, Date.valueOf(LocalDate.now()));
                        ps.setInt(2, existantId);
                        ps.executeUpdate();
                    }
                    c.commit();
                    return Resultat.REACTIVEE;
                }
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO inscription (eleve_id, cours_id, statut, date_inscription) VALUES (?, ?, 'ACTIVE', ?)")) {
                    ps.setInt(1, eleveId);
                    ps.setInt(2, coursId);
                    ps.setDate(3, Date.valueOf(LocalDate.now()));
                    ps.executeUpdate();
                }
                c.commit();
                return Resultat.CREEE;
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        }
    }

    public void annuler(int inscriptionId) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "UPDATE inscription SET statut = 'ANNULEE' WHERE id = ?")) {
            ps.setInt(1, inscriptionId);
            ps.executeUpdate();
        }
    }

    public Inscription findById(int id) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT " + COLONNES + " FROM inscription WHERE id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    public List<Inscription> findByCours(int coursId, boolean activesSeulement) throws SQLException {
        String sql = "SELECT " + COLONNES + " FROM inscription WHERE cours_id = ?"
                + (activesSeulement ? " AND statut = 'ACTIVE'" : "") + " ORDER BY id";
        return lister(sql, coursId);
    }

    public List<Inscription> findByEleve(int eleveId, boolean activesSeulement) throws SQLException {
        String sql = "SELECT " + COLONNES + " FROM inscription WHERE eleve_id = ?"
                + (activesSeulement ? " AND statut = 'ACTIVE'" : "") + " ORDER BY id";
        return lister(sql, eleveId);
    }

    public int countActives(int coursId) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT COUNT(*) FROM inscription WHERE cours_id = ? AND statut = 'ACTIVE'")) {
            ps.setInt(1, coursId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    // TODO : remplacer les deux lectures ci-dessous par CoursService (partie 3) une fois fusionnée.

    public Integer findCapaciteMax(int coursId) throws SQLException {
        return lireEntier("SELECT capacite_max FROM cours WHERE id = ?", coursId);
    }

    public Integer findEnseignantIdDuCours(int coursId) throws SQLException {
        return lireEntier("SELECT enseignant_id FROM cours WHERE id = ?", coursId);
    }

    public List<CoursOption> findCoursOptions(Integer enseignantId) throws SQLException {
        String sql = "SELECT id, intitule FROM cours"
                + (enseignantId != null ? " WHERE enseignant_id = ?" : "") + " ORDER BY intitule";
        List<CoursOption> liste = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            if (enseignantId != null) {
                ps.setInt(1, enseignantId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(new CoursOption(rs.getInt("id"), rs.getString("intitule")));
                }
            }
        }
        return liste;
    }

    // ---------- helpers ----------

    private List<Inscription> lister(String sql, int param) throws SQLException {
        List<Inscription> liste = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) liste.add(map(rs));
            }
        }
        return liste;
    }

    private Integer lireEntier(String sql, int param) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : null;
            }
        }
    }

    private Inscription map(ResultSet rs) throws SQLException {
        return new Inscription(
                rs.getInt("id"),
                rs.getInt("eleve_id"),
                rs.getInt("cours_id"),
                StatutInscription.valueOf(rs.getString("statut")),
                rs.getObject("date_inscription", LocalDate.class));
    }
}
