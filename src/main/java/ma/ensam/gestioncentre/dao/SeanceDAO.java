package ma.ensam.gestioncentre.dao;

import ma.ensam.gestioncentre.config.DatabaseConnection;
import ma.ensam.gestioncentre.model.Seance;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class SeanceDAO {

    /** Crée la séance si (creneau, date) n'existe pas déjà. Retourne true si elle a été créée. */
    public boolean creerSiAbsente(int creneauId, LocalDate date) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "INSERT IGNORE INTO seance (creneau_id, date_seance) VALUES (?, ?)")) {
            ps.setInt(1, creneauId);
            ps.setDate(2, Date.valueOf(date));
            return ps.executeUpdate() == 1;
        }
    }

    public Seance findById(int id) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT id, creneau_id, date_seance FROM seance WHERE id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    public List<Seance> findByCours(int coursId) throws SQLException {
        List<Seance> liste = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT s.id, s.creneau_id, s.date_seance FROM seance s "
                             + "JOIN creneau cr ON cr.id = s.creneau_id "
                             + "WHERE cr.cours_id = ? ORDER BY s.date_seance")) {
            ps.setInt(1, coursId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) liste.add(map(rs));
            }
        }
        return liste;
    }

    public Integer findCoursIdBySeance(int seanceId) throws SQLException {
        return lireEntier("SELECT cr.cours_id FROM seance s JOIN creneau cr ON cr.id = s.creneau_id WHERE s.id = ?",
                seanceId);
    }

    // TODO : remplacer par le service de la partie 4 (créneaux) une fois fusionné.
    // jour_semaine : 1 = lundi ... 7 = dimanche (même valeur que DayOfWeek.getValue()), à confirmer avec la partie 4.
    public Integer findJourSemaine(int creneauId) throws SQLException {
        return lireEntier("SELECT jour_semaine FROM creneau WHERE id = ?", creneauId);
    }

    // TODO : remplacer par le service de la partie 4 (créneaux) une fois fusionné.
    public List<Integer> findCreneauIdsByCours(int coursId) throws SQLException {
        List<Integer> ids = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT id FROM creneau WHERE cours_id = ? ORDER BY id")) {
            ps.setInt(1, coursId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getInt(1));
                }
            }
        }
        return ids;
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

    private Seance map(ResultSet rs) throws SQLException {
        return new Seance(rs.getInt("id"), rs.getInt("creneau_id"), rs.getDate("date_seance").toLocalDate());
    }
}
