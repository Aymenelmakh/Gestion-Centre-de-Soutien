package ma.ensam.gestioncentre.dao;

import ma.ensam.gestioncentre.config.DatabaseConnection;
import ma.ensam.gestioncentre.model.Enseignant;
import ma.ensam.gestioncentre.model.Matiere;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;

public class EnseignantDAO {

    private Enseignant mapRow(ResultSet resultSet) throws SQLException {
        return new Enseignant(
                resultSet.getInt("id"),
                resultSet.getString("nom"),
                resultSet.getString("email") // null si non renseigné
        );
    }

    public List<Enseignant> findAll() throws SQLException {

        String sql = """
            SELECT id, nom, email
            FROM enseignant
            ORDER BY nom
            """;

        List<Enseignant> enseignants = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                enseignants.add(mapRow(resultSet));
            }
        }

        return enseignants;
    }

    public Optional<Enseignant> findById(int id) throws SQLException {

        String sql = """
            SELECT id, nom, email
            FROM enseignant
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

    /** Recherche par mot-clé (nom ou email). keyword null ou vide = pas de filtre. */
    public List<Enseignant> search(String keyword) throws SQLException {

        String sql = """
            SELECT id, nom, email
            FROM enseignant
            WHERE nom LIKE ? OR IFNULL(email, '') LIKE ?
            ORDER BY nom
            """;

        String pattern = "%" + (keyword == null ? "" : keyword.trim()) + "%";

        List<Enseignant> enseignants = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, pattern);
            statement.setString(2, pattern);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    enseignants.add(mapRow(resultSet));
                }
            }
        }

        return enseignants;
    }

    /** Enseignants qui peuvent enseigner une matière (liste du formulaire de cours). */
    public List<Enseignant> findByMatiereId(int matiereId) throws SQLException {

        String sql = """
            SELECT e.id, e.nom, e.email
            FROM enseignant e
            JOIN enseignant_matiere em ON em.enseignant_id = e.id
            WHERE em.matiere_id = ?
            ORDER BY e.nom
            """;

        List<Enseignant> enseignants = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, matiereId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    enseignants.add(mapRow(resultSet));
                }
            }
        }

        return enseignants;
    }

    /** Insère l'enseignant et retourne l'id généré. */
    public int insert(Enseignant enseignant) throws SQLException {

        String sql = """
            INSERT INTO enseignant (nom, email)
            VALUES (?, ?)
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            statement.setString(1, enseignant.getNom());
            statement.setString(2, enseignant.getEmail()); // null accepté

            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }

        return 0;
    }

    public void update(Enseignant enseignant) throws SQLException {

        String sql = """
            UPDATE enseignant
            SET nom = ?, email = ?
            WHERE id = ?
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, enseignant.getNom());
            statement.setString(2, enseignant.getEmail()); // null accepté
            statement.setInt(3, enseignant.getId());

            statement.executeUpdate();
        }
    }

    public void delete(int id) throws SQLException {

        String sql = """
            DELETE FROM enseignant
            WHERE id = ?
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, id);

            statement.executeUpdate();
        }
    }

    public boolean existsByEmail(String email) throws SQLException {

        String sql = """
            SELECT 1
            FROM enseignant
            WHERE LOWER(email) = LOWER(?)
            LIMIT 1
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, email);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    public boolean existsByEmailExcluding(String email, int enseignantId) throws SQLException {

        String sql = """
            SELECT 1
            FROM enseignant
            WHERE LOWER(email) = LOWER(?)
              AND id <> ?
            LIMIT 1
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, email);
            statement.setInt(2, enseignantId);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    /**
     * Vrai si l'enseignant est affecté à au moins un cours :
     * dans ce cas la suppression est refusée par la base (clé étrangère).
     * Les liens enseignant_matiere sont supprimés automatiquement (CASCADE) et
     * le compte utilisateur lié, s'il existe, perd simplement son enseignant_id.
     */
    public boolean hasDependencies(int enseignantId) throws SQLException {

        String sql = """
            SELECT COUNT(*)
            FROM cours
            WHERE enseignant_id = ?
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, enseignantId);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return resultSet.getInt(1) > 0;
                }
            }
        }

        return false;
    }

    // ------------------------------------------------------------------
    // Attribution des matières (table enseignant_matiere)
    // ------------------------------------------------------------------

    public List<Matiere> findMatieresByEnseignantId(int enseignantId) throws SQLException {

        String sql = """
            SELECT m.id, m.nom
            FROM matiere m
            JOIN enseignant_matiere em ON em.matiere_id = m.id
            WHERE em.enseignant_id = ?
            ORDER BY m.nom
            """;

        List<Matiere> matieres = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, enseignantId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    matieres.add(new Matiere(
                            resultSet.getInt("id"),
                            resultSet.getString("nom")
                    ));
                }
            }
        }

        return matieres;
    }

    public boolean teachesMatiere(int enseignantId, int matiereId) throws SQLException {

        String sql = """
            SELECT 1
            FROM enseignant_matiere
            WHERE enseignant_id = ?
              AND matiere_id = ?
            LIMIT 1
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, enseignantId);
            statement.setInt(2, matiereId);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    /**
     * Remplace toutes les matières d'un enseignant par la liste donnée.
     * Une seule transaction : tout réussit ou rien n'est modifié.
     */
    public void replaceMatieres(int enseignantId, List<Integer> matiereIds)
            throws SQLException {

        String deleteSql = """
            DELETE FROM enseignant_matiere
            WHERE enseignant_id = ?
            """;

        String insertSql = """
            INSERT INTO enseignant_matiere (enseignant_id, matiere_id)
            VALUES (?, ?)
            """;

        try (Connection connection = DatabaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try (PreparedStatement delete = connection.prepareStatement(deleteSql);
                 PreparedStatement insert = connection.prepareStatement(insertSql)) {

                delete.setInt(1, enseignantId);
                delete.executeUpdate();

                // LinkedHashSet : évite un doublon qui violerait la clé primaire
                for (int matiereId : new LinkedHashSet<>(matiereIds)) {
                    insert.setInt(1, enseignantId);
                    insert.setInt(2, matiereId);
                    insert.addBatch();
                }

                insert.executeBatch();

                connection.commit();

            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        }
    }
}
