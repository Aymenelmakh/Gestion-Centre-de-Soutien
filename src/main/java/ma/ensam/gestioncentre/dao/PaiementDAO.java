package ma.ensam.gestioncentre.dao;

import ma.ensam.gestioncentre.config.DatabaseConnection;
import ma.ensam.gestioncentre.model.ModePaiement;
import ma.ensam.gestioncentre.model.Paiement;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class PaiementDAO {

    public int insert(Paiement paiement) throws SQLException {

        String sql = """
            INSERT INTO paiement (facture_id, montant, mode, date_paiement)
            VALUES (?, ?, ?, ?)
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            statement.setInt(1, paiement.getFactureId());
            statement.setBigDecimal(2, paiement.getMontant());
            statement.setString(3, paiement.getMode().name());
            statement.setDate(4, Date.valueOf(paiement.getDatePaiement()));
            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }

        return 0;
    }

    public List<Paiement> findByFactureId(int factureId) throws SQLException {

        String sql = """
            SELECT id, facture_id, montant, mode, date_paiement
            FROM paiement
            WHERE facture_id = ?
            ORDER BY id
            """;

        List<Paiement> paiements = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, factureId);

            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    paiements.add(new Paiement(
                            rs.getInt("id"),
                            rs.getInt("facture_id"),
                            rs.getBigDecimal("montant"),
                            ModePaiement.valueOf(rs.getString("mode")),
                            rs.getDate("date_paiement").toLocalDate()
                    ));
                }
            }
        }

        return paiements;
    }
}