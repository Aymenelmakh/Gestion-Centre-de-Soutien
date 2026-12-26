package ma.ensam.gestioncentre.dao;

import ma.ensam.gestioncentre.config.DatabaseConnection;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;

public class DashboardDAO {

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
            SELECT COALESCE(
                100.0 * SUM(
                    CASE
                        WHEN LOWER(TRIM(p.statut)) IN ('present', 'présent', 'presente', 'présente')
                        THEN 1
                        ELSE 0
                    END
                ) / NULLIF(COUNT(*), 0),
                0
            ) AS attendance_rate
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
                    return resultSet.getDouble("attendance_rate");
                }
            }
        }

        return 0.0;
    }

    public double findRoomOccupancyRate() throws SQLException {
        String sql = """
            SELECT COALESCE(
                100.0 * SUM(COALESCE(inscrits.nombre, 0))
                    / NULLIF(SUM(s.capacite), 0),
                0
            ) AS occupancy_rate
            FROM creneau cr
            JOIN salle s ON s.id = cr.salle_id
            LEFT JOIN (
                SELECT cours_id, COUNT(*) AS nombre
                FROM inscription
                GROUP BY cours_id
            ) inscrits ON inscrits.cours_id = cr.cours_id
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            if (resultSet.next()) {
                return resultSet.getDouble("occupancy_rate");
            }
        }

        return 0.0;
    }
}