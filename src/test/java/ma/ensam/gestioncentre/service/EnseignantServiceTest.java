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
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests de EnseignantService sans base de données (faux DAO en mémoire). */
class EnseignantServiceTest {

    private FakeMatiereDAO matiereDAO;
    private FakeEnseignantDAO dao;
    private FakeCoursDAO coursDAO;
    private EnseignantService service;

    private final User admin = user("ADMIN");
    private final User secretaire = user("SECRETAIRE");
    private final User enseignant = user("ENSEIGNANT");

    @BeforeEach
    void setUp() {
        matiereDAO = new FakeMatiereDAO();
        dao = new FakeEnseignantDAO(matiereDAO);
        coursDAO = new FakeCoursDAO();
        service = new EnseignantService(dao, matiereDAO, coursDAO);
    }

    private static User user(String role) {
        return new User(1, "Test", "test", "test@mail.com", "hash", role, null, "ACTIF");
    }

    // ------------------------------------------------------------------
    // Création
    // ------------------------------------------------------------------

    @Test
    void createEnseignant_valide_enregistreEtRetourneId() throws SQLException {
        int id = service.createEnseignant(admin, "Alami", "alami@test.ma");

        assertEquals(1, id);
        assertEquals("Alami", dao.data.get(0).getNom());
        assertEquals("alami@test.ma", dao.data.get(0).getEmail());
    }

    @Test
    void createEnseignant_secretairePeutCreer() throws SQLException {
        service.createEnseignant(secretaire, "Alami", null);

        assertEquals(1, dao.data.size());
    }

    @Test
    void createEnseignant_emailFacultatif_stockeNull() throws SQLException {
        service.createEnseignant(admin, "Alami", null);

        assertNull(dao.data.get(0).getEmail());
    }

    @Test
    void createEnseignant_emailBlanc_devientNull() throws SQLException {
        service.createEnseignant(admin, "Alami", "   ");

        assertNull(dao.data.get(0).getEmail());
    }

    @Test
    void createEnseignant_retireLesEspaces() throws SQLException {
        service.createEnseignant(admin, "  Alami ", "  alami@test.ma ");

        assertEquals("Alami", dao.data.get(0).getNom());
        assertEquals("alami@test.ma", dao.data.get(0).getEmail());
    }

    @Test
    void createEnseignant_enseignantRefuse() {
        IllegalArgumentException e = assertThrows(
                IllegalArgumentException.class,
                () -> service.createEnseignant(enseignant, "Alami", null)
        );

        assertTrue(e.getMessage().contains("droits"));
        assertTrue(dao.data.isEmpty());
    }

    @Test
    void createEnseignant_nomVideRefuse() {
        assertThrows(IllegalArgumentException.class,
                () -> service.createEnseignant(admin, "", null));
        assertThrows(IllegalArgumentException.class,
                () -> service.createEnseignant(admin, "  ", null));
        assertThrows(IllegalArgumentException.class,
                () -> service.createEnseignant(admin, null, null));

        assertTrue(dao.data.isEmpty());
    }

    @Test
    void createEnseignant_nomAvecChiffreRefuse() {
        IllegalArgumentException e = assertThrows(
                IllegalArgumentException.class,
                () -> service.createEnseignant(admin, "Ali2", null)
        );

        assertTrue(e.getMessage().contains("lettres"));
    }

    @Test
    void createEnseignant_emailInvalideRefuse() {
        IllegalArgumentException e = assertThrows(
                IllegalArgumentException.class,
                () -> service.createEnseignant(admin, "Alami", "pas-un-email")
        );

        assertTrue(e.getMessage().contains("email"));
        assertTrue(dao.data.isEmpty());
    }

    @Test
    void createEnseignant_emailDoublonRefuse_sansTenirCompteDeLaCasse() throws SQLException {
        service.createEnseignant(admin, "Alami", "alami@test.ma");

        IllegalArgumentException e = assertThrows(
                IllegalArgumentException.class,
                () -> service.createEnseignant(admin, "Bennani", "ALAMI@test.ma")
        );

        assertTrue(e.getMessage().contains("existe déjà"));
        assertEquals(1, dao.data.size());
    }

    @Test
    void createEnseignant_deuxSansEmailAcceptes() throws SQLException {
        service.createEnseignant(admin, "Alami", null);
        service.createEnseignant(admin, "Bennani", "");

        assertEquals(2, dao.data.size());
    }

    // ------------------------------------------------------------------
    // Modification
    // ------------------------------------------------------------------

    @Test
    void updateEnseignant_valide_modifieLesChamps() throws SQLException {
        int id = service.createEnseignant(admin, "Alami", "alami@test.ma");

        service.updateEnseignant(admin, id, "Alami Idrissi", "nouveau@test.ma");

        assertEquals("Alami Idrissi", dao.data.get(0).getNom());
        assertEquals("nouveau@test.ma", dao.data.get(0).getEmail());
    }

    @Test
    void updateEnseignant_inexistantRefuse() {
        IllegalArgumentException e = assertThrows(
                IllegalArgumentException.class,
                () -> service.updateEnseignant(admin, 99, "Alami", null)
        );

        assertTrue(e.getMessage().contains("introuvable"));
    }

    @Test
    void updateEnseignant_emailDUnAutreRefuse() throws SQLException {
        service.createEnseignant(admin, "Alami", "alami@test.ma");
        int secondId = service.createEnseignant(admin, "Bennani", "bennani@test.ma");

        assertThrows(IllegalArgumentException.class,
                () -> service.updateEnseignant(admin, secondId, "Bennani", "alami@test.ma"));
    }

    @Test
    void updateEnseignant_garderSonPropreEmailEstAutorise() throws SQLException {
        int id = service.createEnseignant(admin, "Alami", "alami@test.ma");

        service.updateEnseignant(admin, id, "Alami", "alami@test.ma");

        assertEquals(1, dao.data.size());
    }

    @Test
    void updateEnseignant_enseignantRefuse() throws SQLException {
        int id = service.createEnseignant(admin, "Alami", "alami@test.ma");

        assertThrows(IllegalArgumentException.class,
                () -> service.updateEnseignant(enseignant, id, "Autre", null));

        assertEquals("Alami", dao.data.get(0).getNom());
    }

    // ------------------------------------------------------------------
    // Suppression
    // ------------------------------------------------------------------

    @Test
    void deleteEnseignant_sansDependances_supprime() throws SQLException {
        int id = service.createEnseignant(admin, "Alami", null);

        service.deleteEnseignant(admin, id);

        assertTrue(dao.data.isEmpty());
    }

    @Test
    void deleteEnseignant_avecCoursRefuse() throws SQLException {
        int id = service.createEnseignant(admin, "Alami", null);
        dao.hasDependencies = true;

        IllegalArgumentException e = assertThrows(
                IllegalArgumentException.class,
                () -> service.deleteEnseignant(admin, id)
        );

        assertTrue(e.getMessage().contains("Impossible de supprimer"));
        assertEquals(1, dao.data.size());
    }

    @Test
    void deleteEnseignant_inexistantRefuse() {
        assertThrows(IllegalArgumentException.class,
                () -> service.deleteEnseignant(admin, 42));
    }

    // ------------------------------------------------------------------
    // Attribution des matières
    // ------------------------------------------------------------------

    @Test
    void setMatieres_valide_enregistreLesLiens() throws SQLException {
        int ensId = service.createEnseignant(admin, "Alami", null);
        int maths = matiereDAO.insert(new Matiere("Maths"));
        int physique = matiereDAO.insert(new Matiere("Physique"));

        service.setMatieres(admin, ensId, List.of(maths, physique));

        assertEquals(Set.of(maths, physique), dao.links.get(ensId));
    }

    @Test
    void setMatieres_doublonsIgnores() throws SQLException {
        int ensId = service.createEnseignant(admin, "Alami", null);
        int maths = matiereDAO.insert(new Matiere("Maths"));

        service.setMatieres(admin, ensId, List.of(maths, maths));

        assertEquals(1, dao.links.get(ensId).size());
    }

    @Test
    void setMatieres_retirerUneMatiereSansCoursEstAutorise() throws SQLException {
        int ensId = service.createEnseignant(admin, "Alami", null);
        int maths = matiereDAO.insert(new Matiere("Maths"));
        int physique = matiereDAO.insert(new Matiere("Physique"));
        service.setMatieres(admin, ensId, List.of(maths, physique));

        service.setMatieres(admin, ensId, List.of(maths));

        assertEquals(Set.of(maths), dao.links.get(ensId));
    }

    @Test
    void setMatieres_retirerUneMatiereAvecCoursRefuse() throws SQLException {
        int ensId = service.createEnseignant(admin, "Alami", null);
        int maths = matiereDAO.insert(new Matiere("Maths"));
        int physique = matiereDAO.insert(new Matiere("Physique"));
        service.setMatieres(admin, ensId, List.of(maths, physique));
        coursDAO.insert(new Cours("Maths 2 bac", maths, ensId, 15, new BigDecimal("250.00")));

        IllegalArgumentException e = assertThrows(
                IllegalArgumentException.class,
                () -> service.setMatieres(admin, ensId, List.of(physique))
        );

        assertTrue(e.getMessage().contains("Impossible de retirer"));
        assertEquals(Set.of(maths, physique), dao.links.get(ensId));
    }

    @Test
    void setMatieres_matiereInexistanteRefusee() throws SQLException {
        int ensId = service.createEnseignant(admin, "Alami", null);

        IllegalArgumentException e = assertThrows(
                IllegalArgumentException.class,
                () -> service.setMatieres(admin, ensId, List.of(999))
        );

        assertTrue(e.getMessage().contains("introuvable"));
        assertFalse(dao.links.containsKey(ensId));
    }

    @Test
    void setMatieres_enseignantInexistantRefuse() {
        int maths = matiereDAO.insert(new Matiere("Maths"));

        assertThrows(IllegalArgumentException.class,
                () -> service.setMatieres(admin, 99, List.of(maths)));
    }

    @Test
    void setMatieres_enseignantRefuse() throws SQLException {
        int ensId = service.createEnseignant(admin, "Alami", null);
        int maths = matiereDAO.insert(new Matiere("Maths"));

        assertThrows(IllegalArgumentException.class,
                () -> service.setMatieres(enseignant, ensId, List.of(maths)));

        assertFalse(dao.links.containsKey(ensId));
    }

    @Test
    void setMatieres_listeNulleVideLesMatieres() throws SQLException {
        int ensId = service.createEnseignant(admin, "Alami", null);
        int maths = matiereDAO.insert(new Matiere("Maths"));
        service.setMatieres(admin, ensId, List.of(maths));

        service.setMatieres(admin, ensId, null);

        assertTrue(dao.links.get(ensId).isEmpty());
    }
}