package ma.ensam.gestioncentre.dao;

import ma.ensam.gestioncentre.config.DatabaseConnection;
import ma.ensam.gestioncentre.model.Matiere;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class MatiereDAO {

    private Matiere mapRow(ResultSet resultSet) throws SQLException {
        return new Matiere(
                resultSet.getInt("id"),
                resultSet.getString("nom")
        );
    }

    public List<Matiere> findAll() throws SQLException {

        String sql = """
            SELECT id, nom
            FROM matiere
            ORDER BY nom
            """;

        List<Matiere> matieres = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                matieres.add(mapRow(resultSet));
            }
        }

        return matieres;
    }

    public Optional<Matiere> findById(int id) throws SQLException {

        String sql = """
            SELECT id, nom
            FROM matiere
            WHERE id = ?
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return Optional.of(mapRow(resultSet));
                }
            }
        }

        return Optional.empty();
    }

    /** Recherche par mot-clé (nom). keyword null ou vide = toutes les matières. */
    public List<Matiere> search(String keyword) throws SQLException {

        String sql = """
            SELECT id, nom
            FROM matiere
            WHERE nom LIKE ?
            ORDER BY nom
            """;

        String pattern = "%" + (keyword == null ? "" : keyword.trim()) + "%";

        List<Matiere> matieres = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, pattern);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    matieres.add(mapRow(resultSet));
                }
            }
        }

        return matieres;
    }

    /** Insère la matière et retourne l'id généré. */
    public int insert(Matiere matiere) throws SQLException {

        String sql = """
            INSERT INTO matiere (nom)
            VALUES (?)
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            statement.setString(1, matiere.getNom());

            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }

        return 0;
    }

    public void update(Matiere matiere) throws SQLException {

        String sql = """
            UPDATE matiere
            SET nom = ?
            WHERE id = ?
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, matiere.getNom());
            statement.setInt(2, matiere.getId());

            statement.executeUpdate();
        }
    }

    public void delete(int id) throws SQLException {

        String sql = """
            DELETE FROM matiere
            WHERE id = ?
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, id);

            statement.executeUpdate();
        }
    }

    public boolean existsByNom(String nom) throws SQLException {

        String sql = """
            SELECT 1
            FROM matiere
            WHERE LOWER(nom) = LOWER(?)
            LIMIT 1
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, nom);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    public boolean existsByNomExcluding(String nom, int matiereId) throws SQLException {

        String sql = """
            SELECT 1
            FROM matiere
            WHERE LOWER(nom) = LOWER(?)
              AND id <> ?
            LIMIT 1
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, nom);
            statement.setInt(2, matiereId);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    /**
     * Vrai si la matière est utilisée par au moins un cours :
     * dans ce cas la suppression est refusée par la base (clé étrangère).
     * Les liens enseignant_matiere, eux, sont supprimés automatiquement (CASCADE).
     */
    public boolean hasDependencies(int matiereId) throws SQLException {

        String sql = """
            SELECT COUNT(*)
            FROM cours
            WHERE matiere_id = ?
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, matiereId);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return resultSet.getInt(1) > 0;
                }
            }
        }

        return false;
    }
}
