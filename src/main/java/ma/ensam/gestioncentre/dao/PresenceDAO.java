package ma.ensam.gestioncentre.dao;

import ma.ensam.gestioncentre.config.DatabaseConnection;
import ma.ensam.gestioncentre.model.AlerteAbsence;
import ma.ensam.gestioncentre.model.Eleve;
import ma.ensam.gestioncentre.model.LignePresence;
import ma.ensam.gestioncentre.model.StatutPresence;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PresenceDAO {

    public List<LignePresence> roster(int course, int session) throws SQLException {
        String sql = """
                SELECT e.id, e.nom, e.prenom, e.niveau, p.statut
                FROM inscription i JOIN eleve e ON e.id = i.eleve_id
                LEFT JOIN presence p ON p.eleve_id = e.id AND p.seance_id = ?
                WHERE i.cours_id = ? AND i.statut = 'ACTIVE'
                ORDER BY e.nom, e.prenom, e.id
                """;
        try (Connection db = DatabaseConnection.getConnection();
             PreparedStatement query = db.prepareStatement(sql)) {
            query.setInt(1, session);
            query.setInt(2, course);
            List<LignePresence> rows = new ArrayList<>();
            try (ResultSet rs = query.executeQuery()) {
                while (rs.next()) {
                    var student = new Eleve(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4));
                    String status = rs.getString(5);
                    rows.add(new LignePresence(student, status == null ? null : StatutPresence.valueOf(status)));
                }
            }
            return rows;
        }
    }

    /** eleveId -> statut déjà saisi pour cette séance. */
    public Map<Integer, StatutPresence> findBySeance(int seanceId) throws SQLException {
        Map<Integer, StatutPresence> saisies = new HashMap<>();
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT eleve_id, statut FROM presence WHERE seance_id = ?")) {
            ps.setInt(1, seanceId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    saisies.put(rs.getInt("eleve_id"), StatutPresence.valueOf(rs.getString("statut")));
                }
            }
        }
        return saisies;
    }

    /** Nombre de présences déjà saisies pour une séance. */
    public int countBySeance(int seanceId) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT COUNT(*) FROM presence WHERE seance_id = ?")) {
            ps.setInt(1, seanceId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    /** Enregistre (ou corrige) toute la feuille de présence en une transaction. */
    public void saveAll(int seanceId, Map<Integer, StatutPresence> presences) throws SQLException {
        String sql = "INSERT INTO presence (seance_id, eleve_id, statut) VALUES (?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE statut = VALUES(statut)";
        try (Connection c = DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                for (Map.Entry<Integer, StatutPresence> e : presences.entrySet()) {
                    ps.setInt(1, seanceId);
                    ps.setInt(2, e.getKey());
                    ps.setString(3, e.getValue().name());
                    ps.addBatch();
                }
                ps.executeBatch();
                c.commit();
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        }
    }

    /** Nombre de séances saisies par statut pour un élève dans un cours. */
    public Map<StatutPresence, Integer> compterParStatut(int eleveId, int coursId) throws SQLException {
        Map<StatutPresence, Integer> resultat = new EnumMap<>(StatutPresence.class);
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT p.statut, COUNT(*) AS nb FROM presence p "
                             + "JOIN seance s ON s.id = p.seance_id "
                             + "JOIN creneau cr ON cr.id = s.creneau_id "
                             + "WHERE p.eleve_id = ? AND cr.cours_id = ? GROUP BY p.statut")) {
            ps.setInt(1, eleveId);
            ps.setInt(2, coursId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    resultat.put(StatutPresence.valueOf(rs.getString("statut")), rs.getInt("nb"));
                }
            }
        }
        return resultat;
    }

    /** Élèves inscrits (actifs) ayant au moins {@code seuil} absences non excusées dans un cours. */
    public List<AlerteAbsence> findAlertes(int seuil) throws SQLException {
        return findAlertes(seuil, null);
    }

    public List<AlerteAbsence> findAlertes(int seuil, Integer course) throws SQLException {
        List<AlerteAbsence> alertes = new ArrayList<>();
        String sql = "SELECT p.eleve_id, cr.cours_id, COUNT(*) AS nb FROM presence p "
                + "JOIN seance s ON s.id = p.seance_id "
                + "JOIN creneau cr ON cr.id = s.creneau_id "
                + "JOIN inscription i ON i.eleve_id = p.eleve_id AND i.cours_id = cr.cours_id AND i.statut = 'ACTIVE' "
                + "WHERE p.statut = 'ABSENT' "
                + (course == null ? "" : "AND cr.cours_id = ? ")
                + "GROUP BY p.eleve_id, cr.cours_id HAVING COUNT(*) >= ? ORDER BY nb DESC";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            if (course != null) ps.setInt(1, course);
            ps.setInt(course == null ? 1 : 2, seuil);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    alertes.add(new AlerteAbsence(rs.getInt("eleve_id"), rs.getInt("cours_id"), rs.getInt("nb")));
                }
            }
        }
        return alertes;
    }
}
