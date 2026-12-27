package ma.ensam.gestioncentre.dao;

import ma.ensam.gestioncentre.config.DatabaseConnection;
import ma.ensam.gestioncentre.model.Seance;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SeanceDAO {

    public record Slot(int id, LocalDate day, java.time.LocalTime start, java.time.LocalTime end,
                       String teacher, String room) {}

    public List<Slot> slots(int course) throws SQLException {
        String sql = """
                SELECT s.id, s.date_seance, cr.heure_debut, cr.heure_fin, e.nom, r.nom
                FROM seance s JOIN creneau cr ON cr.id = s.creneau_id
                JOIN cours c ON c.id = cr.cours_id JOIN enseignant e ON e.id = c.enseignant_id
                JOIN salle r ON r.id = cr.salle_id WHERE c.id = ?
                ORDER BY s.date_seance, cr.heure_debut, s.id
                """;
        try (Connection db = DatabaseConnection.getConnection();
             PreparedStatement query = db.prepareStatement(sql)) {
            query.setInt(1, course);
            var slots = new ArrayList<Slot>();
            try (ResultSet rows = query.executeQuery()) {
                while (rows.next()) slots.add(new Slot(rows.getInt(1), rows.getDate(2).toLocalDate(),
                        rows.getTime(3).toLocalTime(), rows.getTime(4).toLocalTime(),
                        rows.getString(5), rows.getString(6)));
            }
            return slots;
        }
    }

    public Seance create(Seance seance) throws SQLException {
        String sql = "INSERT INTO seance (creneau_id, date_seance) VALUES (?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setInt(1, seance.getCreneauId());
            stmt.setDate(2, Date.valueOf(seance.getDateSeance()));
            stmt.executeUpdate();

            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    seance.setId(keys.getInt(1));
                }
            }
            return seance;
        }
    }

    /** Crée la séance si (creneau, date) n'existe pas déjà. Retourne true si elle a été créée. */
    public boolean creerSiAbsente(int creneauId, LocalDate date) throws SQLException {
        String sql = "INSERT INTO seance (creneau_id, date_seance) VALUES (?, ?)";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, creneauId);
            ps.setDate(2, Date.valueOf(date));
            try {
                return ps.executeUpdate() == 1;
            } catch (SQLException error) {
                if (error.getErrorCode() == 1062) return false;
                throw error;
            }
        }
    }

    public List<Seance> findAll() throws SQLException {
        String sql = "SELECT id, creneau_id, date_seance FROM seance ORDER BY date_seance ASC, id ASC";
        List<Seance> seances = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                seances.add(mapRow(rs));
            }
        }
        return seances;
    }

    public Optional<Seance> findOptionalById(int id) throws SQLException {
        String sql = "SELECT id, creneau_id, date_seance FROM seance WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    public Seance findById(int id) throws SQLException {
        String sql = "SELECT id, creneau_id, date_seance FROM seance WHERE id = ?";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    public List<Seance> findByCours(int coursId) throws SQLException {
        String sql = "SELECT s.id, s.creneau_id, s.date_seance FROM seance s "
                + "JOIN creneau cr ON cr.id = s.creneau_id "
                + "WHERE cr.cours_id = ? ORDER BY s.date_seance";
        List<Seance> liste = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, coursId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(mapRow(rs));
                }
            }
        }
        return liste;
    }

    public Integer findCoursIdBySeance(int seanceId) throws SQLException {
        return lireEntier(
                "SELECT cr.cours_id FROM seance s JOIN creneau cr ON cr.id = s.creneau_id WHERE s.id = ?",
                seanceId
        );
    }

    // jour_semaine : 1 = lundi ... 7 = dimanche (même valeur que DayOfWeek.getValue())
    public Integer findJourSemaine(int creneauId) throws SQLException {
        return lireEntier("SELECT jour_semaine FROM creneau WHERE id = ?", creneauId);
    }

    public List<Integer> findCreneauIdsByCours(int coursId) throws SQLException {
        String sql = "SELECT id FROM creneau WHERE cours_id = ? ORDER BY id";
        List<Integer> ids = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, coursId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getInt(1));
                }
            }
        }
        return ids;
    }

    public boolean existsConflict(int creneauId, LocalDate dateSeance, Integer excludeSeanceId) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT COUNT(*) FROM seance WHERE creneau_id = ? AND date_seance = ?"
        );
        if (excludeSeanceId != null) {
            sql.append(" AND id <> ?");
        }

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql.toString())) {

            stmt.setInt(1, creneauId);
            stmt.setDate(2, Date.valueOf(dateSeance));
            if (excludeSeanceId != null) {
                stmt.setInt(3, excludeSeanceId);
            }

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }
        }
        return false;
    }

    public boolean update(Seance seance) throws SQLException {
        String sql = "UPDATE seance SET creneau_id = ?, date_seance = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, seance.getCreneauId());
            stmt.setDate(2, Date.valueOf(seance.getDateSeance()));
            stmt.setInt(3, seance.getId());
            return stmt.executeUpdate() > 0;
        }
    }

    public boolean deleteById(int id) throws SQLException {
        String sql = "DELETE FROM seance WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, id);
            return stmt.executeUpdate() > 0;
        }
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

    private Seance mapRow(ResultSet rs) throws SQLException {
        return new Seance(
                rs.getInt("id"),
                rs.getInt("creneau_id"),
                rs.getDate("date_seance").toLocalDate()
        );
    }
}
