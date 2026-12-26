package ma.ensam.gestioncentre.dao;

import ma.ensam.gestioncentre.config.DatabaseConnection;
import ma.ensam.gestioncentre.model.Creneau;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CreneauDAO {

    private static final String SELECT_BASE = """
            SELECT cr.id,
                   cr.cours_id,
                   cr.salle_id,
                   cr.jour_semaine,
                   cr.heure_debut,
                   cr.heure_fin,
                   c.intitule AS cours_intitule,
                   c.enseignant_id AS enseignant_id,
                   e.nom AS enseignant_nom,
                   s.nom AS salle_nom
            FROM creneau cr
            LEFT JOIN cours c ON cr.cours_id = c.id
            LEFT JOIN enseignant e ON c.enseignant_id = e.id
            LEFT JOIN salle s ON cr.salle_id = s.id
            """;

    public Creneau create(Creneau creneau) throws SQLException {
        String sql = """
                INSERT INTO creneau (cours_id, salle_id, jour_semaine, heure_debut, heure_fin)
                VALUES (?, ?, ?, ?, ?)
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setInt(1, creneau.getCoursId());
            stmt.setInt(2, creneau.getSalleId());
            stmt.setInt(3, creneau.getJourSemaine());
            stmt.setTime(4, Time.valueOf(creneau.getHeureDebut()));
            stmt.setTime(5, Time.valueOf(creneau.getHeureFin()));
            stmt.executeUpdate();

            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    creneau.setId(keys.getInt(1));
                }
            }
            return creneau;
        }
    }

    public List<Creneau> findAll() throws SQLException {
        String sql = SELECT_BASE + " ORDER BY cr.jour_semaine, cr.heure_debut, cr.id";
        List<Creneau> creneaux = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                creneaux.add(mapRow(rs));
            }
        }
        return creneaux;
    }

    public Optional<Creneau> findById(int id) throws SQLException {
        String sql = SELECT_BASE + " WHERE cr.id = ?";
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

    public boolean update(Creneau creneau) throws SQLException {
        String sql = """
                UPDATE creneau
                SET cours_id = ?, salle_id = ?, jour_semaine = ?, heure_debut = ?, heure_fin = ?
                WHERE id = ?
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, creneau.getCoursId());
            stmt.setInt(2, creneau.getSalleId());
            stmt.setInt(3, creneau.getJourSemaine());
            stmt.setTime(4, Time.valueOf(creneau.getHeureDebut()));
            stmt.setTime(5, Time.valueOf(creneau.getHeureFin()));
            stmt.setInt(6, creneau.getId());
            return stmt.executeUpdate() > 0;
        }
    }

    public boolean deleteById(int id) throws SQLException {
        String sql = "DELETE FROM creneau WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, id);
            return stmt.executeUpdate() > 0;
        }
    }

    public boolean existsSalleConflict(int salleId, int jourSemaine,
                                       LocalTime heureDebut, LocalTime heureFin,
                                       Integer excludeCreneauId) throws SQLException {
        StringBuilder sql = new StringBuilder("""
                SELECT COUNT(*)
                FROM creneau
                WHERE salle_id = ?
                  AND jour_semaine = ?
                  AND heure_debut < ?
                  AND heure_fin > ?
                """);
        if (excludeCreneauId != null) {
            sql.append(" AND id <> ?");
        }

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql.toString())) {

            stmt.setInt(1, salleId);
            stmt.setInt(2, jourSemaine);
            stmt.setTime(3, Time.valueOf(heureFin));
            stmt.setTime(4, Time.valueOf(heureDebut));
            if (excludeCreneauId != null) {
                stmt.setInt(5, excludeCreneauId);
            }

            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    public boolean existsEnseignantConflict(int enseignantId, int jourSemaine,
                                            LocalTime heureDebut, LocalTime heureFin,
                                            Integer excludeCreneauId) throws SQLException {
        StringBuilder sql = new StringBuilder("""
                SELECT COUNT(*)
                FROM creneau cr
                JOIN cours c ON c.id = cr.cours_id
                WHERE c.enseignant_id = ?
                  AND cr.jour_semaine = ?
                  AND cr.heure_debut < ?
                  AND cr.heure_fin > ?
                """);
        if (excludeCreneauId != null) {
            sql.append(" AND cr.id <> ?");
        }

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql.toString())) {

            stmt.setInt(1, enseignantId);
            stmt.setInt(2, jourSemaine);
            stmt.setTime(3, Time.valueOf(heureFin));
            stmt.setTime(4, Time.valueOf(heureDebut));
            if (excludeCreneauId != null) {
                stmt.setInt(5, excludeCreneauId);
            }

            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    public boolean hasSeances(int creneauId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM seance WHERE creneau_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, creneauId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    private Creneau mapRow(ResultSet rs) throws SQLException {
        Creneau creneau = new Creneau(
                rs.getInt("id"),
                rs.getInt("cours_id"),
                rs.getInt("salle_id"),
                rs.getInt("jour_semaine"),
                rs.getTime("heure_debut").toLocalTime(),
                rs.getTime("heure_fin").toLocalTime()
        );
        creneau.setCoursIntitule(rs.getString("cours_intitule"));
        creneau.setEnseignantId(rs.getInt("enseignant_id"));
        creneau.setEnseignantNom(rs.getString("enseignant_nom"));
        creneau.setSalleNom(rs.getString("salle_nom"));
        return creneau;
    }
}
