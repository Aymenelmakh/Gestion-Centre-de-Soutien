package ma.ensam.gestioncentre.dao;

import ma.ensam.gestioncentre.config.DatabaseConnection;
import ma.ensam.gestioncentre.model.Facture;
import ma.ensam.gestioncentre.model.FactureLigne;
import ma.ensam.gestioncentre.model.StatutFacture;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class FactureDAO {

    private static final String SELECT_BASE = """
        SELECT f.id, f.numero, f.eleve_id,
               CONCAT(e.prenom, ' ', e.nom) AS eleve_nom,
               f.montant_total, f.statut, f.date_emission,
               f.montant_brut, f.remise, f.motif_remise,
               COALESCE((SELECT SUM(p.montant)
                         FROM paiement p
                         WHERE p.facture_id = f.id), 0) AS montant_paye
        FROM facture f
        JOIN eleve e ON e.id = f.eleve_id
        """;

    private Facture mapRow(ResultSet rs) throws SQLException {
        Facture f = new Facture();
        f.setId(rs.getInt("id"));
        f.setNumero(rs.getString("numero"));
        f.setEleveId(rs.getInt("eleve_id"));
        f.setEleveNom(rs.getString("eleve_nom"));
        f.setMontantTotal(rs.getBigDecimal("montant_total"));
        f.setMontantPaye(rs.getBigDecimal("montant_paye"));
        f.setStatut(StatutFacture.valueOf(rs.getString("statut")));
        f.setDateEmission(rs.getDate("date_emission").toLocalDate());
        f.setMontantBrut(rs.getBigDecimal("montant_brut"));
        f.setRemise(rs.getBigDecimal("remise"));
        f.setMotifRemise(rs.getString("motif_remise"));
        return f;
    }

    /** Recherche par n° de facture ou nom d'élève ; statut null = tous. */
    public List<Facture> search(String keyword, StatutFacture statut) throws SQLException {

        String sql = SELECT_BASE + """
            WHERE (f.numero LIKE ? OR e.nom LIKE ? OR e.prenom LIKE ?)
              AND (? IS NULL OR f.statut = ?)
            ORDER BY f.id DESC
            """;

        String pattern = "%" + (keyword == null ? "" : keyword.trim()) + "%";
        String statutValue = statut == null ? null : statut.name();

        List<Facture> factures = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, pattern);
            statement.setString(2, pattern);
            statement.setString(3, pattern);
            statement.setString(4, statutValue);
            statement.setString(5, statutValue);

            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    factures.add(mapRow(rs));
                }
            }
        }

        return factures;
    }

    public Optional<Facture> findById(int id) throws SQLException {

        String sql = SELECT_BASE + " WHERE f.id = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, id);

            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    Facture f = mapRow(rs);
                    f.setLignes(findLignes(connection, id));
                    return Optional.of(f);
                }
            }
        }

        return Optional.empty();
    }

    private List<FactureLigne> findLignes(Connection connection, int factureId)
            throws SQLException {

        String sql = """
            SELECT id, facture_id, cours_id, libelle, prix_unitaire, mois
            FROM facture_ligne
            WHERE facture_id = ?
            ORDER BY id
            """;

        List<FactureLigne> lignes = new ArrayList<>();

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, factureId);

            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    int coursId = rs.getInt("cours_id");
                    boolean sansCours = rs.wasNull();
                    Date mois = rs.getDate("mois");
                    lignes.add(new FactureLigne(
                            rs.getInt("id"),
                            rs.getInt("facture_id"),
                            sansCours ? null : coursId,
                            rs.getString("libelle"),
                            rs.getBigDecimal("prix_unitaire"),
                            mois == null ? null : mois.toLocalDate()
                    ));
                }
            }
        }

        return lignes;
    }

    /** Insère la facture et ses lignes dans une seule transaction. Retourne l'id. */
    public int insert(Facture facture) throws SQLException {

        String sqlFacture = """
            INSERT INTO facture (numero, eleve_id, montant_brut, remise, motif_remise,
                                 montant_total, statut, date_emission)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            """;

        String sqlLigne = """
            INSERT INTO facture_ligne (facture_id, cours_id, libelle, prix_unitaire, mois)
            VALUES (?, ?, ?, ?, ?)
            """;

        try (Connection connection = DatabaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {
                int factureId;

                try (PreparedStatement statement = connection.prepareStatement(
                        sqlFacture, Statement.RETURN_GENERATED_KEYS)) {

                    statement.setString(1, facture.getNumero());
                    statement.setInt(2, facture.getEleveId());
                    statement.setBigDecimal(3, facture.getMontantBrut());
                    statement.setBigDecimal(4, facture.getRemise());
                    statement.setString(5, facture.getMotifRemise());
                    statement.setBigDecimal(6, facture.getMontantTotal());
                    statement.setString(7, facture.getStatut().name());
                    statement.setDate(8, Date.valueOf(facture.getDateEmission()));

                    statement.executeUpdate();   // <-- la ligne qui manquait

                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Facture non créée.");
                        }
                        factureId = keys.getInt(1);
                    }
                }

                try (PreparedStatement statement = connection.prepareStatement(sqlLigne)) {
                    for (FactureLigne ligne : facture.getLignes()) {
                        statement.setInt(1, factureId);
                        if (ligne.getCoursId() == null) {
                            statement.setNull(2, java.sql.Types.INTEGER);
                        } else {
                            statement.setInt(2, ligne.getCoursId());
                        }
                        statement.setString(3, ligne.getLibelle());
                        statement.setBigDecimal(4, ligne.getPrixUnitaire());
                        if (ligne.getMois() == null) {
                            statement.setNull(5, java.sql.Types.DATE);
                        } else {
                            statement.setDate(5, Date.valueOf(ligne.getMois()));
                        }
                        statement.addBatch();
                    }
                    statement.executeBatch();
                }

                connection.commit();
                return factureId;

            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    public void updateStatut(int factureId, StatutFacture statut) throws SQLException {

        String sql = "UPDATE facture SET statut = ? WHERE id = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, statut.name());
            statement.setInt(2, factureId);
            statement.executeUpdate();
        }
    }

    /** Prochain numéro de l'année : F-2026-0001, F-2026-0002... */
    public String nextNumero(int annee) throws SQLException {

        String prefix = "F-" + annee + "-";

        String sql = """
            SELECT COALESCE(MAX(CAST(SUBSTRING_INDEX(numero, '-', -1) AS UNSIGNED)), 0)
            FROM facture
            WHERE numero LIKE ?
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, prefix + "%");

            try (ResultSet rs = statement.executeQuery()) {
                rs.next();
                return String.format("%s%04d", prefix, rs.getInt(1) + 1);
            }
        }
    }

    /** Vrai si cette ligne est déjà sur une facture non annulée. */
    public boolean libelleDejaFacture(int eleveId, String libelle) throws SQLException {

        String sql = """
            SELECT 1
            FROM facture_ligne l
            JOIN facture f ON f.id = l.facture_id
            WHERE f.eleve_id = ? AND l.libelle = ? AND f.statut <> 'ANNULEE'
            LIMIT 1
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, eleveId);
            statement.setString(2, libelle);

            try (ResultSet rs = statement.executeQuery()) {
                return rs.next();
            }
        }
    }
        /** Met à jour la remise d'une facture et son total (le brut ne change pas). */
    public void updateRemise(int factureId, BigDecimal remise, String motif,
                             BigDecimal total) throws SQLException {

        String sql = """
            UPDATE facture
            SET remise = ?, motif_remise = ?, montant_total = ?
            WHERE id = ?
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setBigDecimal(1, remise);
            statement.setString(2, motif);
            statement.setBigDecimal(3, total);
            statement.setInt(4, factureId);
            statement.executeUpdate();
        }
    }
}