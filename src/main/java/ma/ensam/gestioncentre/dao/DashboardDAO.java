package ma.ensam.gestioncentre.dao;

import ma.ensam.gestioncentre.config.DatabaseConnection;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.ArrayList;

public class DashboardDAO {

    public record Activity(long students, long teachers, long courses, List<Long> enrollments, long undated) {
        public Activity(long students, long teachers, long courses, List<Long> enrollments) {
            this(students, teachers, courses, enrollments, 0);
        }
    }

    /** Six calendar months, including the current month. Keep zero months in the series. */
    public Activity activity(LocalDate today) throws SQLException {
        LocalDate start = today.withDayOfMonth(1).minusMonths(5);
        String sql = """
                SELECT (SELECT COUNT(*) FROM eleve), (SELECT COUNT(*) FROM enseignant),
                       (SELECT COUNT(*) FROM cours),
                       (SELECT COUNT(*) FROM inscription WHERE statut = 'ACTIVE' AND date_inscription IS NULL)
                """;
        String monthly = """
                SELECT YEAR(date_inscription), MONTH(date_inscription), COUNT(*)
                FROM inscription WHERE date_inscription BETWEEN ? AND ? AND statut = 'ACTIVE'
                GROUP BY YEAR(date_inscription), MONTH(date_inscription)
                """;
        var counts = new ArrayList<>(java.util.Collections.nCopies(6, 0L));
        try (Connection db = DatabaseConnection.getConnection();
             PreparedStatement totals = db.prepareStatement(sql);
             PreparedStatement months = db.prepareStatement(monthly)) {
            months.setDate(1, Date.valueOf(start));
            months.setDate(2, Date.valueOf(today));
            try (ResultSet row = months.executeQuery()) {
                while (row.next()) {
                    LocalDate month = LocalDate.of(row.getInt(1), row.getInt(2), 1);
                    counts.set((int) java.time.temporal.ChronoUnit.MONTHS.between(start, month), row.getLong(3));
                }
            }
            try (ResultSet row = totals.executeQuery()) {
                if (!row.next()) throw new SQLException("Indicateurs indisponibles");
                return new Activity(row.getLong(1), row.getLong(2), row.getLong(3), List.copyOf(counts), row.getLong(4));
            }
        }
    }

    public record Session(LocalDate day, LocalTime time, String course, String room, LocalTime end,
                          String teacher, int recorded, boolean ongoing) {}

    public List<Session> findSessions(boolean upcoming) throws SQLException {
        String range = upcoming
                ? ">= CURRENT_TIMESTAMP ORDER BY s.date_seance, cr.heure_debut, s.id"
                : "< CURRENT_TIMESTAMP ORDER BY s.date_seance DESC, cr.heure_debut DESC, s.id DESC";
        String sql = """
                SELECT s.date_seance, cr.heure_debut, c.intitule, r.nom, cr.heure_fin, e.nom,
                       (SELECT COUNT(*) FROM presence p WHERE p.seance_id = s.id),
                       TIMESTAMP(s.date_seance, cr.heure_fin) > CURRENT_TIMESTAMP
                FROM seance s JOIN creneau cr ON cr.id = s.creneau_id
                JOIN cours c ON c.id = cr.cours_id JOIN salle r ON r.id = cr.salle_id
                JOIN enseignant e ON e.id = c.enseignant_id
                WHERE TIMESTAMP(s.date_seance, cr.heure_debut)
                """ + range + " LIMIT 3";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rows = statement.executeQuery()) {
            var sessions = new ArrayList<Session>();
            while (rows.next()) {
                sessions.add(new Session(rows.getDate(1).toLocalDate(), rows.getTime(2).toLocalTime(),
                        rows.getString(3), rows.getString(4), rows.getTime(5).toLocalTime(),
                        rows.getString(6), rows.getInt(7), rows.getBoolean(8)));
            }
            return sessions;
        }
    }

    public BigDecimal findTotalPayments() throws SQLException {
        String sql = """
            SELECT COALESCE(SUM(montant), 0) AS total_payments
            FROM paiement
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            if (resultSet.next()) {
                return resultSet.getBigDecimal("total_payments");
            }
        }

        return BigDecimal.ZERO;
    }

    public double findAttendanceRate(LocalDate start, LocalDate end) throws SQLException {
        if (start == null || end == null || start.isAfter(end)) {
            throw new IllegalArgumentException("La période de présence est invalide.");
        }

        String sql = """
            SELECT 100.0 * SUM(p.statut IN ('PRESENT', 'RETARD'))
                   / NULLIF(SUM(p.statut <> 'EXCUSE'), 0) AS attendance_rate
            FROM presence p
            JOIN seance s ON s.id = p.seance_id
            WHERE s.date_seance BETWEEN ? AND ?
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setDate(1, Date.valueOf(start));
            statement.setDate(2, Date.valueOf(end));

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    double rate = resultSet.getDouble("attendance_rate");
                    return resultSet.wasNull() ? Double.NaN : rate;
                }
            }
        }

        return Double.NaN;
    }

    public double findRoomOccupancyRate() throws SQLException {
        String sql = """
            SELECT 100.0 * SUM(COALESCE(inscrits.nombre, 0))
                   / NULLIF(SUM(s.capacite), 0) AS occupancy_rate
            FROM creneau cr
            JOIN salle s ON s.id = cr.salle_id
            LEFT JOIN (
                SELECT cours_id, COUNT(*) AS nombre
                FROM inscription WHERE statut = 'ACTIVE'
                GROUP BY cours_id
            ) inscrits ON inscrits.cours_id = cr.cours_id
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            if (resultSet.next()) {
                double rate = resultSet.getDouble("occupancy_rate");
                return resultSet.wasNull() ? Double.NaN : rate;
            }
        }

        return Double.NaN;
    }
}
