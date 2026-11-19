package ma.ensam.gestioncentre.dao;

import ma.ensam.gestioncentre.config.DatabaseConnection;
import ma.ensam.gestioncentre.model.Parent;
import ma.ensam.gestioncentre.model.ParentLien;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ParentDAO {

    private Parent mapRow(ResultSet resultSet) throws SQLException {
        return new Parent(
                resultSet.getInt("id"),
                resultSet.getString("nom"),
                resultSet.getString("telephone")
        );
    }

    // ------------------------------------------------------------------
    // CRUD parent
    // ------------------------------------------------------------------

    public List<Parent> findAll() throws SQLException {

        String sql = """
            SELECT id, nom, telephone
            FROM parent
            ORDER BY nom
            """;

        List<Parent> parents = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                parents.add(mapRow(resultSet));
            }
        }

        return parents;
    }

    public Optional<Parent> findById(int id) throws SQLException {

        String sql = """
            SELECT id, nom, telephone
            FROM parent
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

    /** Recherche par nom ou téléphone. keyword vide = tous les parents. */
    public List<Parent> search(String keyword) throws SQLException {

        String sql = """
            SELECT id, nom, telephone
            FROM parent
            WHERE nom LIKE ? OR telephone LIKE ?
            ORDER BY nom
            """;

        String pattern = "%" + (keyword == null ? "" : keyword.trim()) + "%";

        List<Parent> parents = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, pattern);
            statement.setString(2, pattern);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    parents.add(mapRow(resultSet));
                }
            }
        }

        return parents;
    }

    /** Insère le parent et retourne l'id généré. */
    public int insert(Parent parent) throws SQLException {

        String sql = """
            INSERT INTO parent (nom, telephone)
            VALUES (?, ?)
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            statement.setString(1, parent.getNom());
            statement.setString(2, parent.getTelephone());

            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }

        return 0;
    }

    public void update(Parent parent) throws SQLException {

        String sql = """
            UPDATE parent
            SET nom = ?, telephone = ?
            WHERE id = ?
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, parent.getNom());
            statement.setString(2, parent.getTelephone());
            statement.setInt(3, parent.getId());

            statement.executeUpdate();
        }
    }

    /** Les liens eleve_parent sont supprimés automatiquement (ON DELETE CASCADE). */
    public void delete(int id) throws SQLException {

        String sql = """
            DELETE FROM parent
            WHERE id = ?
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, id);

            statement.executeUpdate();
        }
    }

    public boolean existsByTelephone(String telephone) throws SQLException {

        String sql = """
            SELECT 1
            FROM parent
            WHERE telephone = ?
            LIMIT 1
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, telephone);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    public boolean existsByTelephoneExcluding(String telephone, int parentId)
            throws SQLException {

        String sql = """
            SELECT 1
            FROM parent
            WHERE telephone = ?
              AND id <> ?
            LIMIT 1
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, telephone);
            statement.setInt(2, parentId);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    // ------------------------------------------------------------------
    // Liaison élève - parent (table eleve_parent)
    // ------------------------------------------------------------------

    /** Parents d'un élève, le payeur en premier. */
    public List<ParentLien> findByEleveId(int eleveId) throws SQLException {

        String sql = """
            SELECT p.id, p.nom, p.telephone, ep.payeur
            FROM parent p
            JOIN eleve_parent ep ON ep.parent_id = p.id
            WHERE ep.eleve_id = ?
            ORDER BY ep.payeur DESC, p.nom
            """;

        List<ParentLien> liens = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, eleveId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    liens.add(new ParentLien(
                            mapRow(resultSet),
                            resultSet.getBoolean("payeur")
                    ));
                }
            }
        }

        return liens;
    }

    public boolean isLinked(int eleveId, int parentId) throws SQLException {

        String sql = """
            SELECT 1
            FROM eleve_parent
            WHERE eleve_id = ? AND parent_id = ?
            LIMIT 1
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, eleveId);
            statement.setInt(2, parentId);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    public void linkToEleve(int eleveId, int parentId, boolean payeur)
            throws SQLException {

        String sql = """
            INSERT INTO eleve_parent (eleve_id, parent_id, payeur)
            VALUES (?, ?, ?)
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, eleveId);
            statement.setInt(2, parentId);
            statement.setBoolean(3, payeur);

            statement.executeUpdate();
        }
    }

    public void unlink(int eleveId, int parentId) throws SQLException {

        String sql = """
            DELETE FROM eleve_parent
            WHERE eleve_id = ? AND parent_id = ?
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, eleveId);
            statement.setInt(2, parentId);

            statement.executeUpdate();
        }
    }

    public void setPayeur(int eleveId, int parentId, boolean payeur)
            throws SQLException {

        String sql = """
            UPDATE eleve_parent
            SET payeur = ?
            WHERE eleve_id = ? AND parent_id = ?
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setBoolean(1, payeur);
            statement.setInt(2, eleveId);
            statement.setInt(3, parentId);

            statement.executeUpdate();
        }
    }

    /** Retire le statut de payeur à tous les parents de l'élève (avant d'en désigner un autre). */
    public void clearPayeurs(int eleveId) throws SQLException {

        String sql = """
            UPDATE eleve_parent
            SET payeur = FALSE
            WHERE eleve_id = ?
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, eleveId);

            statement.executeUpdate();
        }
    }
}
