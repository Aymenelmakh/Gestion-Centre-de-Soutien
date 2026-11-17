package ma.ensam.gestioncentre.dao;

import ma.ensam.gestioncentre.config.DatabaseConnection;
import ma.ensam.gestioncentre.model.Eleve;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class EleveDAO {

    private Eleve mapRow(ResultSet resultSet) throws SQLException {
        return new Eleve(
                resultSet.getInt("id"),
                resultSet.getString("nom"),
                resultSet.getString("prenom"),
                resultSet.getString("niveau")
        );
    }

    public List<Eleve> findAll() throws SQLException {

        String sql = """
            SELECT id, nom, prenom, niveau
            FROM eleve
            ORDER BY nom, prenom
            """;

        List<Eleve> eleves = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                eleves.add(mapRow(resultSet));
            }
        }

        return eleves;
    }

    public Optional<Eleve> findById(int id) throws SQLException {

        String sql = """
            SELECT id, nom, prenom, niveau
            FROM eleve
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

    /**
     * Recherche par mot-clé (nom ou prénom) et filtre de niveau.
     * keyword null ou vide = pas de filtre texte ; niveau null ou vide = tous les niveaux.
     */
    public List<Eleve> search(String keyword, String niveau) throws SQLException {

        String sql = """
            SELECT id, nom, prenom, niveau
            FROM eleve
            WHERE (nom LIKE ? OR prenom LIKE ? OR CONCAT(prenom, ' ', nom) LIKE ?)
              AND (? = '' OR niveau = ?)
            ORDER BY nom, prenom
            """;

        String pattern = "%" + (keyword == null ? "" : keyword.trim()) + "%";
        String niveauValue = niveau == null ? "" : niveau.trim();

        List<Eleve> eleves = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, pattern);
            statement.setString(2, pattern);
            statement.setString(3, pattern);
            statement.setString(4, niveauValue);
            statement.setString(5, niveauValue);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    eleves.add(mapRow(resultSet));
                }
            }
        }

        return eleves;
    }

    public List<String> findDistinctNiveaux() throws SQLException {

        String sql = """
            SELECT DISTINCT niveau
            FROM eleve
            ORDER BY niveau
            """;

        List<String> niveaux = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                niveaux.add(resultSet.getString("niveau"));
            }
        }

        return niveaux;
    }

    /** Liste des élèves liés à un parent (écran parents). */
    public List<Eleve> findByParentId(int parentId) throws SQLException {

        String sql = """
            SELECT e.id, e.nom, e.prenom, e.niveau
            FROM eleve e
            JOIN eleve_parent ep ON ep.eleve_id = e.id
            WHERE ep.parent_id = ?
            ORDER BY e.nom, e.prenom
            """;

        List<Eleve> eleves = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, parentId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    eleves.add(mapRow(resultSet));
                }
            }
        }

        return eleves;
    }

    /** Insère l'élève et retourne l'id généré. */
    public int insert(Eleve eleve) throws SQLException {

        String sql = """
            INSERT INTO eleve (nom, prenom, niveau)
            VALUES (?, ?, ?)
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            statement.setString(1, eleve.getNom());
            statement.setString(2, eleve.getPrenom());
            statement.setString(3, eleve.getNiveau());

            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }

        return 0;
    }

    public void update(Eleve eleve) throws SQLException {

        String sql = """
            UPDATE eleve
            SET nom = ?, prenom = ?, niveau = ?
            WHERE id = ?
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, eleve.getNom());
            statement.setString(2, eleve.getPrenom());
            statement.setString(3, eleve.getNiveau());
            statement.setInt(4, eleve.getId());

            statement.executeUpdate();
        }
    }

    public void delete(int id) throws SQLException {

        String sql = """
            DELETE FROM eleve
            WHERE id = ?
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, id);

            statement.executeUpdate();
        }
    }

    public boolean existsByNomPrenomNiveau(String nom, String prenom, String niveau)
            throws SQLException {

        String sql = """
            SELECT 1
            FROM eleve
            WHERE LOWER(nom) = LOWER(?)
              AND LOWER(prenom) = LOWER(?)
              AND LOWER(niveau) = LOWER(?)
            LIMIT 1
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, nom);
            statement.setString(2, prenom);
            statement.setString(3, niveau);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    public boolean existsByNomPrenomNiveauExcluding(String nom, String prenom,
                                                    String niveau, int eleveId)
            throws SQLException {

        String sql = """
            SELECT 1
            FROM eleve
            WHERE LOWER(nom) = LOWER(?)
              AND LOWER(prenom) = LOWER(?)
              AND LOWER(niveau) = LOWER(?)
              AND id <> ?
            LIMIT 1
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, nom);
            statement.setString(2, prenom);
            statement.setString(3, niveau);
            statement.setInt(4, eleveId);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    /**
     * Vrai si l'élève a des inscriptions, présences ou factures :
     * dans ce cas la suppression est refusée par la base (clés étrangères).
     */
    public boolean hasDependencies(int eleveId) throws SQLException {

        String sql = """
            SELECT (SELECT COUNT(*) FROM inscription WHERE eleve_id = ?)
                 + (SELECT COUNT(*) FROM presence WHERE eleve_id = ?)
                 + (SELECT COUNT(*) FROM facture WHERE eleve_id = ?)
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, eleveId);
            statement.setInt(2, eleveId);
            statement.setInt(3, eleveId);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return resultSet.getInt(1) > 0;
                }
            }
        }

        return false;
    }
}
