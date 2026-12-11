package ma.ensam.gestioncentre.dao;

import ma.ensam.gestioncentre.config.DatabaseConnection;
import ma.ensam.gestioncentre.model.Seance;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SeanceDAO {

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

    public Optional<Seance> findById(int id) throws SQLException {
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

    public boolean existsConflict(int creneauId, java.time.LocalDate dateSeance, Integer excludeSeanceId) throws SQLException {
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

    private Seance mapRow(ResultSet rs) throws SQLException {
        return new Seance(
                rs.getInt("id"),
                rs.getInt("creneau_id"),
                rs.getDate("date_seance").toLocalDate()
        );
    }
}