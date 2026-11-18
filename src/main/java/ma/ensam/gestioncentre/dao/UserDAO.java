
package ma.ensam.gestioncentre.dao;

import ma.ensam.gestioncentre.config.DatabaseConnection;
import ma.ensam.gestioncentre.model.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class UserDAO {

    public Optional<User> findByIdentifier(String identifier) throws SQLException {

        if (identifier == null || identifier.isBlank()) {
            return Optional.empty();
        }

        String sql = """
            SELECT id, nom, login, email, mot_de_passe,
                   role, enseignant_id, statut
            FROM utilisateur
            WHERE login = ? OR email = ?
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, identifier.trim());
            statement.setString(2, identifier.trim());

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {

                    int enseignantIdValue = resultSet.getInt("enseignant_id");

                    Integer enseignantId = resultSet.wasNull()
                            ? null
                            : enseignantIdValue;

                    User user = new User(
                            resultSet.getInt("id"),
                            resultSet.getString("nom"),
                            resultSet.getString("login"),
                            resultSet.getString("email"),
                            resultSet.getString("mot_de_passe"),
                            resultSet.getString("role"),
                            enseignantId,
                            resultSet.getString("statut")
                    );

                    return Optional.of(user);
                }
            }
        }

        return Optional.empty();
    }

    public void createAdmin(String nom, String login,
                            String email, String hashedPassword)
            throws SQLException {

        String sql = """
            INSERT INTO utilisateur
                (nom, login, email, mot_de_passe, role, enseignant_id)
            VALUES (?, ?, ?, ?, 'ADMIN', NULL)
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, nom);
            statement.setString(2, login);
            statement.setString(3, email);
            statement.setString(4, hashedPassword);

            statement.executeUpdate();
        }
    }

    public boolean adminExists() throws SQLException {

        String sql = """
            SELECT 1
            FROM utilisateur
            WHERE role = 'ADMIN'
            LIMIT 1
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            return resultSet.next();
        }
    }

    public List<User> findAll() throws SQLException {

        String sql = """
            SELECT id, nom, login, email, mot_de_passe,
                   role, enseignant_id, statut
            FROM utilisateur
            ORDER BY id
            """;

        List<User> users = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {

                users.add(new User(
                        resultSet.getInt("id"),
                        resultSet.getString("nom"),
                        resultSet.getString("login"),
                        resultSet.getString("email"),
                        resultSet.getString("mot_de_passe"),
                        resultSet.getString("role"),
                        (Integer) resultSet.getObject("enseignant_id"),
                        resultSet.getString("statut")
                ));
            }
        }

        return users;
    }

    public boolean existsByLoginOrEmail(String login, String email)
            throws SQLException {

        String sql = """
        SELECT 1
        FROM utilisateur
        WHERE login = ? OR email = ?
        LIMIT 1
        """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, login);
            statement.setString(2, email);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    public boolean existsByLoginOrEmailExcludingUser(
            String login, String email, int userId) throws SQLException {

        String sql = """
        SELECT 1
        FROM utilisateur
        WHERE (login = ? OR email = ?)
        AND id <> ?
        LIMIT 1
        """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, login);
            statement.setString(2, email);
            statement.setInt(3, userId);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    public void updateUser(int userId, String nom, String login,
                           String email, String role) throws SQLException {

        String sql = """
        UPDATE utilisateur
        SET nom = ?, login = ?, email = ?, role = ?
        WHERE id = ?
        """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, nom);
            statement.setString(2, login);
            statement.setString(3, email);
            statement.setString(4, role);
            statement.setInt(5, userId);

            statement.executeUpdate();
        }
    }

    public void createUser(String nom, String login, String email,
                           String hashedPassword, String role)
            throws SQLException {

        String sql = """
        INSERT INTO utilisateur
            (nom, login, email, mot_de_passe, role)
        VALUES (?, ?, ?, ?, ?)
        """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, nom);
            statement.setString(2, login);
            statement.setString(3, email);
            statement.setString(4, hashedPassword);
            statement.setString(5, role);

            statement.executeUpdate();
        }
    }

    public void updateStatus(int userId, String statut)
            throws SQLException {

        String sql = """
        UPDATE utilisateur
        SET statut = ?
        WHERE id = ?
        """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, statut);
            statement.setInt(2, userId);

            statement.executeUpdate();
        }
    }

    public int countActiveAdmins() throws SQLException {

        String sql = """
        SELECT COUNT(*)
        FROM utilisateur
        WHERE role = 'ADMIN'
        AND statut = 'ACTIF'
        """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            if (resultSet.next()) {
                return resultSet.getInt(1);
            }
        }

        return 0;
    }

    public boolean isActiveAdmin(int userId) throws SQLException {

        String sql = """
        SELECT 1
        FROM utilisateur
        WHERE id = ?
        AND role = 'ADMIN'
        AND statut = 'ACTIF'
        LIMIT 1
        """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, userId);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    public void updatePassword(int userId, String hashedPassword)
            throws SQLException {

        String sql = """
        UPDATE utilisateur
        SET mot_de_passe = ?
        WHERE id = ?
        """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, hashedPassword);
            statement.setInt(2, userId);

            statement.executeUpdate();
        }
    }
}
