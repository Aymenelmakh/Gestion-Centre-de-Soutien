package ma.ensam.gestioncentre.service;

import ma.ensam.gestioncentre.model.Cours;
import ma.ensam.gestioncentre.model.Enseignant;
import ma.ensam.gestioncentre.model.Matiere;
import ma.ensam.gestioncentre.model.User;
import ma.ensam.gestioncentre.service.Part3Fakes.FakeCoursDAO;
import ma.ensam.gestioncentre.service.Part3Fakes.FakeEnseignantDAO;
import ma.ensam.gestioncentre.service.Part3Fakes.FakeMatiereDAO;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests de CoursService sans base de données (faux DAO en mémoire). */
class CoursServiceTest {

    private FakeMatiereDAO matiereDAO;
    private FakeEnseignantDAO enseignantDAO;
    private FakeCoursDAO dao;
    private CoursService service;

    private int matiereId;
    private int enseignantId;

    private final User admin = user("ADMIN");
    private final User secretaire = user("SECRETAIRE");
    private final User enseignant = user("ENSEIGNANT");

    @BeforeEach
    void setUp() {
        matiereDAO = new FakeMatiereDAO();
        enseignantDAO = new FakeEnseignantDAO(matiereDAO);
        dao = new FakeCoursDAO();
        service = new CoursService(dao, enseignantDAO, matiereDAO);

        // Données de base : un enseignant qui enseigne une matière
        matiereId = matiereDAO.insert(new Matiere("Maths"));
        enseignantId = enseignantDAO.insert(new Enseignant("Alami", "alami@test.ma"));
        enseignantDAO.replaceMatieres(enseignantId, List.of(matiereId));
    }

    private static User user(String role) {
        return new User(1, "Test", "test", "test@mail.com", "hash", role, null, "ACTIF");
    }

    private int createDefault() throws SQLException {
        return service.createCours(admin, "Maths 2 bac", matiereId, enseignantId,
                15, new BigDecimal("250.00"));
    }

    // ------------------------------------------------------------------
    // Création
    // ------------------------------------------------------------------

    @Test
    void createCours_valide_enregistreEtRetourneId() throws SQLException {
        int id = createDefault();

        assertEquals(1, id);
        assertEquals(1, dao.data.size());
        assertEquals("Maths 2 bac", dao.data.get(0).getIntitule());
        assertEquals(15, dao.data.get(0).getCapaciteMax());
    }

    @Test
    void createCours_retireLesEspacesEtArrondiLeTarif() throws SQLException {
        service.createCours(admin, "  Maths 2 bac  ", matiereId, enseignantId,
                15, new BigDecimal("250"));

        Cours saved = dao.data.get(0);
        assertEquals("Maths 2 bac", saved.getIntitule());
        assertEquals(new BigDecimal("250.00"), saved.getTarif());
    }

    @Test
    void createCours_secretairePeutCreer() throws SQLException {
        service.createCours(secretaire, "Maths 1 bac", matiereId, enseignantId,
                10, BigDecimal.TEN);

        assertEquals(1, dao.data.size());
    }

    @Test
    void createCours_enseignantRefuse() {
        IllegalArgumentException e = assertThrows(
                IllegalArgumentException.class,
                () -> service.createCours(enseignant, "Maths", matiereId, enseignantId,
                        15, BigDecimal.TEN)
        );

        assertTrue(e.getMessage().contains("droits"));
        assertTrue(dao.data.isEmpty());
    }

    @Test
    void createCours_utilisateurNulRefuse() {
        assertThrows(IllegalArgumentException.class,
                () -> service.createCours(null, "Maths", matiereId, enseignantId,
                        15, BigDecimal.TEN));
    }

    @Test
    void createCours_intituleVideRefuse() {
        assertThrows(IllegalArgumentException.class,
                () -> service.createCours(admin, "", matiereId, enseignantId,
                        15, BigDecimal.TEN));
        assertThrows(IllegalArgumentException.class,
                () -> service.createCours(admin, "   ", matiereId, enseignantId,
                        15, BigDecimal.TEN));
        assertThrows(IllegalArgumentException.class,
                () -> service.createCours(admin, null, matiereId, enseignantId,
                        15, BigDecimal.TEN));

        assertTrue(dao.data.isEmpty());
    }

    @Test
    void createCours_tarifNulRefuse() {
        assertThrows(IllegalArgumentException.class,
                () -> service.createCours(admin, "Maths", matiereId, enseignantId,
                        15, null));
    }

    @Test
    void createCours_capaciteZeroRefusee() {
        IllegalArgumentException e = assertThrows(
                IllegalArgumentException.class,
                () -> service.createCours(admin, "Maths", matiereId, enseignantId,
                        0, BigDecimal.TEN)
        );

        assertTrue(e.getMessage().contains("supérieure à 0"));
    }

    @Test
    void createCours_capaciteNegativeRefusee() {
        assertThrows(IllegalArgumentException.class,
                () -> service.createCours(admin, "Maths", matiereId, enseignantId,
                        -5, BigDecimal.TEN));
    }

    @Test
    void createCours_tarifNegatifRefuse() {
        IllegalArgumentException e = assertThrows(
                IllegalArgumentException.class,
                () -> service.createCours(admin, "Maths", matiereId, enseignantId,
                        15, new BigDecimal("-1"))
        );

        assertTrue(e.getMessage().contains("négatif"));
    }

    @Test
    void createCours_tarifZeroAccepte() throws SQLException {
        service.createCours(admin, "Séance d'essai", matiereId, enseignantId,
                15, BigDecimal.ZERO);

        assertEquals(1, dao.data.size());
    }

    @Test
    void createCours_intituleTropLongRefuse() {
        String longTitle = "A".repeat(151);

        assertThrows(IllegalArgumentException.class,
                () -> service.createCours(admin, longTitle, matiereId, enseignantId,
                        15, BigDecimal.TEN));
    }

    @Test
    void createCours_matiereInexistanteRefusee() {
        IllegalArgumentException e = assertThrows(
                IllegalArgumentException.class,
                () -> service.createCours(admin, "Maths", 999, enseignantId,
                        15, BigDecimal.TEN)
        );

        assertTrue(e.getMessage().contains("introuvable"));
    }

    @Test
    void createCours_enseignantInexistantRefuse() {
        IllegalArgumentException e = assertThrows(
                IllegalArgumentException.class,
                () -> service.createCours(admin, "Maths", matiereId, 999,
                        15, BigDecimal.TEN)
        );

        assertTrue(e.getMessage().contains("introuvable"));
    }

    @Test
    void createCours_enseignantQuiNEnseignePasLaMatiereRefuse() {
        int physique = matiereDAO.insert(new Matiere("Physique"));

        IllegalArgumentException e = assertThrows(
                IllegalArgumentException.class,
                () -> service.createCours(admin, "Physique 2 bac", physique, enseignantId,
                        15, BigDecimal.TEN)
        );

        assertTrue(e.getMessage().contains("n'enseigne pas"));
        assertTrue(dao.data.isEmpty());
    }

    @Test
    void createCours_doublonRefuse_sansTenirCompteDeLaCasse() throws SQLException {
        createDefault();

        IllegalArgumentException e = assertThrows(
                IllegalArgumentException.class,
                () -> service.createCours(admin, "MATHS 2 BAC", matiereId, enseignantId,
                        20, BigDecimal.TEN)
        );

        assertTrue(e.getMessage().contains("existe déjà"));
        assertEquals(1, dao.data.size());
    }

    @Test
    void createCours_memeIntituleAutreEnseignantAccepte() throws SQLException {
        createDefault();
        int autreProf = enseignantDAO.insert(new Enseignant("Bennani", "bennani@test.ma"));
        enseignantDAO.replaceMatieres(autreProf, List.of(matiereId));

        service.createCours(admin, "Maths 2 bac", matiereId, autreProf,
                15, BigDecimal.TEN);

        assertEquals(2, dao.data.size());
    }

    // ------------------------------------------------------------------
    // Modification
    // ------------------------------------------------------------------

    @Test
    void updateCours_valide_modifieLesChamps() throws SQLException {
        int id = createDefault();

        service.updateCours(admin, id, "Maths 2 bac SM", matiereId, enseignantId,
                20, new BigDecimal("300"));

        Cours saved = dao.data.get(0);
        assertEquals("Maths 2 bac SM", saved.getIntitule());
        assertEquals(20, saved.getCapaciteMax());
        assertEquals(new BigDecimal("300.00"), saved.getTarif());
    }

    @Test
    void updateCours_inexistantRefuse() {
        IllegalArgumentException e = assertThrows(
                IllegalArgumentException.class,
                () -> service.updateCours(admin, 99, "Maths", matiereId, enseignantId,
                        15, BigDecimal.TEN)
        );

        assertTrue(e.getMessage().contains("introuvable"));
    }

    @Test
    void updateCours_doublonAvecUnAutreCoursRefuse() throws SQLException {
        createDefault();
        int secondId = service.createCours(admin, "Maths 1 bac", matiereId, enseignantId,
                15, BigDecimal.TEN);

        assertThrows(IllegalArgumentException.class,
                () -> service.updateCours(admin, secondId, "Maths 2 bac", matiereId,
                        enseignantId, 15, BigDecimal.TEN));
    }

    @Test
    void updateCours_garderSesPropresValeursEstAutorise() throws SQLException {
        int id = createDefault();

        service.updateCours(admin, id, "Maths 2 bac", matiereId, enseignantId,
                15, new BigDecimal("250.00"));

        assertEquals(1, dao.data.size());
    }

    @Test
    void updateCours_enseignantQuiNEnseignePasLaMatiereRefuse() throws SQLException {
        int id = createDefault();
        int physique = matiereDAO.insert(new Matiere("Physique"));

        assertThrows(IllegalArgumentException.class,
                () -> service.updateCours(admin, id, "Maths 2 bac", physique,
                        enseignantId, 15, BigDecimal.TEN));

        assertEquals(matiereId, dao.data.get(0).getMatiereId());
    }

    @Test
    void updateCours_enseignantRefuse() throws SQLException {
        int id = createDefault();

        assertThrows(IllegalArgumentException.class,
                () -> service.updateCours(enseignant, id, "Autre", matiereId,
                        enseignantId, 15, BigDecimal.TEN));

        assertEquals("Maths 2 bac", dao.data.get(0).getIntitule());
    }

    // ------------------------------------------------------------------
    // Suppression
    // ------------------------------------------------------------------

    @Test
    void deleteCours_sansDependances_supprime() throws SQLException {
        int id = createDefault();

        service.deleteCours(admin, id);

        assertTrue(dao.data.isEmpty());
    }

    @Test
    void deleteCours_avecDependancesRefuse() throws SQLException {
        int id = createDefault();
        dao.hasDependencies = true;

        IllegalArgumentException e = assertThrows(
                IllegalArgumentException.class,
                () -> service.deleteCours(admin, id)
        );

        assertTrue(e.getMessage().contains("Impossible de supprimer"));
        assertEquals(1, dao.data.size());
    }

    @Test
    void deleteCours_inexistantRefuse() {
        assertThrows(IllegalArgumentException.class,
                () -> service.deleteCours(admin, 42));
    }

    @Test
    void deleteCours_enseignantRefuse() throws SQLException {
        int id = createDefault();

        assertThrows(IllegalArgumentException.class,
                () -> service.deleteCours(enseignant, id));

        assertFalse(dao.data.isEmpty());
    }
}