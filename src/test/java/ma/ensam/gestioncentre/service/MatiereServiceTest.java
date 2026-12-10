package ma.ensam.gestioncentre.service;

import ma.ensam.gestioncentre.model.Matiere;
import ma.ensam.gestioncentre.model.User;
import ma.ensam.gestioncentre.service.Part3Fakes.FakeMatiereDAO;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests de MatiereService sans base de données (faux DAO en mémoire). */
class MatiereServiceTest {

    private FakeMatiereDAO dao;
    private MatiereService service;

    private final User admin = user("ADMIN");
    private final User secretaire = user("SECRETAIRE");
    private final User enseignant = user("ENSEIGNANT");

    @BeforeEach
    void setUp() {
        dao = new FakeMatiereDAO();
        service = new MatiereService(dao);
    }

    private static User user(String role) {
        return new User(1, "Test", "test", "test@mail.com", "hash", role, null, "ACTIF");
    }

    // ------------------------------------------------------------------
    // Création
    // ------------------------------------------------------------------

    @Test
    void createMatiere_valide_enregistreEtRetourneId() throws SQLException {
        int id = service.createMatiere(admin, "Mathématiques");

        assertEquals(1, id);
        assertEquals("Mathématiques", dao.data.get(0).getNom());
    }

    @Test
    void createMatiere_secretairePeutCreer() throws SQLException {
        service.createMatiere(secretaire, "Physique");

        assertEquals(1, dao.data.size());
    }

    @Test
    void createMatiere_retireLesEspaces() throws SQLException {
        service.createMatiere(admin, "  Chimie  ");

        assertEquals("Chimie", dao.data.get(0).getNom());
    }

    @Test
    void createMatiere_enseignantRefuse() {
        IllegalArgumentException e = assertThrows(
                IllegalArgumentException.class,
                () -> service.createMatiere(enseignant, "Maths")
        );

        assertTrue(e.getMessage().contains("droits"));
        assertTrue(dao.data.isEmpty());
    }

    @Test
    void createMatiere_utilisateurNulRefuse() {
        assertThrows(IllegalArgumentException.class,
                () -> service.createMatiere(null, "Maths"));
    }

    @Test
    void createMatiere_nomVideRefuse() {
        assertThrows(IllegalArgumentException.class,
                () -> service.createMatiere(admin, ""));
        assertThrows(IllegalArgumentException.class,
                () -> service.createMatiere(admin, "   "));
        assertThrows(IllegalArgumentException.class,
                () -> service.createMatiere(admin, null));

        assertTrue(dao.data.isEmpty());
    }

    @Test
    void createMatiere_nomTropLongRefuse() {
        String longName = "A".repeat(101);

        assertThrows(IllegalArgumentException.class,
                () -> service.createMatiere(admin, longName));
    }

    @Test
    void createMatiere_doublonRefuse_sansTenirCompteDeLaCasse() throws SQLException {
        service.createMatiere(admin, "Maths");

        IllegalArgumentException e = assertThrows(
                IllegalArgumentException.class,
                () -> service.createMatiere(admin, "MATHS")
        );

        assertTrue(e.getMessage().contains("existe déjà"));
        assertEquals(1, dao.data.size());
    }

    // ------------------------------------------------------------------
    // Modification
    // ------------------------------------------------------------------

    @Test
    void updateMatiere_valide_modifieLeNom() throws SQLException {
        int id = service.createMatiere(admin, "Maths");

        service.updateMatiere(admin, id, "Mathématiques");

        assertEquals("Mathématiques", dao.data.get(0).getNom());
    }

    @Test
    void updateMatiere_inexistanteRefusee() {
        IllegalArgumentException e = assertThrows(
                IllegalArgumentException.class,
                () -> service.updateMatiere(admin, 99, "Maths")
        );

        assertTrue(e.getMessage().contains("introuvable"));
    }

    @Test
    void updateMatiere_doublonAvecUneAutreRefuse() throws SQLException {
        service.createMatiere(admin, "Maths");
        int secondId = service.createMatiere(admin, "Physique");

        assertThrows(IllegalArgumentException.class,
                () -> service.updateMatiere(admin, secondId, "maths"));
    }

    @Test
    void updateMatiere_garderSonPropreNomEstAutorise() throws SQLException {
        int id = service.createMatiere(admin, "Maths");

        service.updateMatiere(admin, id, "Maths");

        assertEquals(1, dao.data.size());
    }

    @Test
    void updateMatiere_enseignantRefuse() throws SQLException {
        int id = service.createMatiere(admin, "Maths");

        assertThrows(IllegalArgumentException.class,
                () -> service.updateMatiere(enseignant, id, "Physique"));

        assertEquals("Maths", dao.data.get(0).getNom());
    }

    // ------------------------------------------------------------------
    // Suppression
    // ------------------------------------------------------------------

    @Test
    void deleteMatiere_sansDependances_supprime() throws SQLException {
        int id = service.createMatiere(admin, "Maths");

        service.deleteMatiere(admin, id);

        assertTrue(dao.data.isEmpty());
    }

    @Test
    void deleteMatiere_utiliseeParUnCoursRefuse() throws SQLException {
        int id = service.createMatiere(admin, "Maths");
        dao.hasDependencies = true;

        IllegalArgumentException e = assertThrows(
                IllegalArgumentException.class,
                () -> service.deleteMatiere(admin, id)
        );

        assertTrue(e.getMessage().contains("Impossible de supprimer"));
        assertEquals(1, dao.data.size());
    }

    @Test
    void deleteMatiere_inexistanteRefusee() {
        assertThrows(IllegalArgumentException.class,
                () -> service.deleteMatiere(admin, 42));
    }

    @Test
    void deleteMatiere_enseignantRefuse() throws SQLException {
        int id = service.createMatiere(admin, "Maths");

        assertThrows(IllegalArgumentException.class,
                () -> service.deleteMatiere(enseignant, id));

        assertFalse(dao.data.isEmpty());
    }
}