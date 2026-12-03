package ma.ensam.gestioncentre.dao;

import ma.ensam.gestioncentre.config.DatabaseConnection;
import ma.ensam.gestioncentre.model.Cours;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CoursDAO {

    // Requête de base : jointures pour récupérer les noms de la matière et de l'enseignant
    private static final String SELECT_BASE = """
        SELECT c.id, c.intitule, c.matiere_id, c.enseignant_id,
               c.capacite_max, c.tarif,
               m.nom AS matiere_nom, e.nom AS enseignant_nom
        FROM cours c
        JOIN matiere m ON m.id = c.matiere_id
        JOIN enseignant e ON e.id = c.enseignant_id
        """;

    private Cours mapRow(ResultSet resultSet) throws SQLException {

        Cours cours = new Cours(
                resultSet.getInt("id"),
                resultSet.getString("intitule"),
                resultSet.getInt("matiere_id"),
                resultSet.getInt("enseignant_id"),
                resultSet.getInt("capacite_max"),
                resultSet.getBigDecimal("tarif")
        );

        cours.setMatiereNom(resultSet.getString("matiere_nom"));
        cours.setEnseignantNom(resultSet.getString("enseignant_nom"));

        return cours;
    }

    public List<Cours> findAll() throws SQLException {

        String sql = SELECT_BASE + " ORDER BY c.intitule";

        List<Cours> liste = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                liste.add(mapRow(resultSet));
            }
        }

        return liste;
    }

    public Optional<Cours> findById(int id) throws SQLException {

        String sql = SELECT_BASE + " WHERE c.id = ?";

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
     * Recherche par mot-clé (intitulé, matière ou enseignant) avec filtres.
     * keyword null ou vide = pas de filtre texte ;
     * matiereId = 0 : toutes les matières ; enseignantId = 0 : tous les enseignants.
     */
    public List<Cours> search(String keyword, int matiereId, int enseignantId)
            throws SQLException {

        String sql = SELECT_BASE + """
            WHERE (c.intitule LIKE ? OR m.nom LIKE ? OR e.nom LIKE ?)
              AND (? = 0 OR c.matiere_id = ?)
              AND (? = 0 OR c.enseignant_id = ?)
            ORDER BY c.intitule
            """;

        String pattern = "%" + (keyword == null ? "" : keyword.trim()) + "%";

        List<Cours> liste = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, pattern);
            statement.setString(2, pattern);
            statement.setString(3, pattern);
            statement.setInt(4, matiereId);
            statement.setInt(5, matiereId);
            statement.setInt(6, enseignantId);
            statement.setInt(7, enseignantId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    liste.add(mapRow(resultSet));
                }
            }
        }

        return liste;
    }

    /** Insère le cours et retourne l'id généré. */
    public int insert(Cours cours) throws SQLException {

        String sql = """
            INSERT INTO cours (intitule, matiere_id, enseignant_id, capacite_max, tarif)
            VALUES (?, ?, ?, ?, ?)
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            statement.setString(1, cours.getIntitule());
            statement.setInt(2, cours.getMatiereId());
            statement.setInt(3, cours.getEnseignantId());
            statement.setInt(4, cours.getCapaciteMax());
            statement.setBigDecimal(5, cours.getTarif());

            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }

        return 0;
    }

    public void update(Cours cours) throws SQLException {

        String sql = """
            UPDATE cours
            SET intitule = ?, matiere_id = ?, enseignant_id = ?,
                capacite_max = ?, tarif = ?
            WHERE id = ?
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, cours.getIntitule());
            statement.setInt(2, cours.getMatiereId());
            statement.setInt(3, cours.getEnseignantId());
            statement.setInt(4, cours.getCapaciteMax());
            statement.setBigDecimal(5, cours.getTarif());
            statement.setInt(6, cours.getId());

            statement.executeUpdate();
        }
    }

    public void delete(int id) throws SQLException {

        String sql = """
            DELETE FROM cours
            WHERE id = ?
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, id);

            statement.executeUpdate();
        }
    }

    /** Doublon : même intitulé donné par le même enseignant. */
    public boolean existsByIntituleAndEnseignant(String intitule, int enseignantId)
            throws SQLException {

        String sql = """
            SELECT 1
            FROM cours
            WHERE LOWER(intitule) = LOWER(?)
              AND enseignant_id = ?
            LIMIT 1
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, intitule);
            statement.setInt(2, enseignantId);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    public boolean existsByIntituleAndEnseignantExcluding(String intitule,
                                                          int enseignantId,
                                                          int coursId)
            throws SQLException {

        String sql = """
            SELECT 1
            FROM cours
            WHERE LOWER(intitule) = LOWER(?)
              AND enseignant_id = ?
              AND id <> ?
            LIMIT 1
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, intitule);
            statement.setInt(2, enseignantId);
            statement.setInt(3, coursId);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    /**
     * Vrai si l'enseignant donne au moins un cours dans cette matière
     * (on ne peut alors pas lui retirer cette matière).
     */
    public boolean existsByEnseignantAndMatiere(int enseignantId, int matiereId)
            throws SQLException {

        String sql = """
            SELECT 1
            FROM cours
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
     * Vrai si le cours a des créneaux, des inscriptions ou des lignes de facture :
     * dans ce cas la suppression est refusée par la base (clés étrangères).
     */
    public boolean hasDependencies(int coursId) throws SQLException {

        String sql = """
            SELECT (SELECT COUNT(*) FROM creneau WHERE cours_id = ?)
                 + (SELECT COUNT(*) FROM inscription WHERE cours_id = ?)
                 + (SELECT COUNT(*) FROM facture_ligne WHERE cours_id = ?)
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, coursId);
            statement.setInt(2, coursId);
            statement.setInt(3, coursId);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return resultSet.getInt(1) > 0;
                }
            }
        }

        return false;
    }
}
