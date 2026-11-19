package ma.ensam.gestioncentre.service;

import ma.ensam.gestioncentre.dao.EleveDAO;
import ma.ensam.gestioncentre.model.Eleve;
import ma.ensam.gestioncentre.model.User;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests de EleveService sans base de données :
 * le DAO est remplacé par un faux DAO qui garde les élèves en mémoire.
 */
class EleveServiceTest {

    private FakeEleveDAO dao;
    private EleveService service;

    private final User admin = user("ADMIN");
    private final User secretaire = user("SECRETAIRE");
    private final User enseignant = user("ENSEIGNANT");

    @BeforeEach
    void setUp() {
        dao = new FakeEleveDAO();
        service = new EleveService(dao);
    }

    private static User user(String role) {
        return new User(1, "Test", "test", "test@mail.com", "hash", role, null, "ACTIF");
    }

    // ------------------------------------------------------------------
    // Création
    // ------------------------------------------------------------------

    @Test
    void createEleve_valide_enregistreEtRetourneId() throws SQLException {
        int id = service.createEleve(admin, "Benali", "Sara", "3ème année collège");

        assertEquals(1, id);
        assertEquals(1, dao.data.size());
        assertEquals("Benali", dao.data.get(0).getNom());
    }

    @Test
    void createEleve_secretairePeutCreer() throws SQLException {
        service.createEleve(secretaire, "Benali", "Sara", "2 bac SM");

        assertEquals(1, dao.data.size());
    }

    @Test
    void createEleve_retireLesEspacesAutourDesChamps() throws SQLException {
        service.createEleve(admin, "  Benali ", " Sara ", "  2 bac SM ");

        Eleve saved = dao.data.get(0);
        assertEquals("Benali", saved.getNom());
        assertEquals("Sara", saved.getPrenom());
        assertEquals("2 bac SM", saved.getNiveau());
    }

    @Test
    void createEleve_enseignantRefuse() {
        IllegalArgumentException e = assertThrows(
                IllegalArgumentException.class,
                () -> service.createEleve(enseignant, "Benali", "Sara", "2 bac SM")
        );

        assertTrue(e.getMessage().contains("droits"));
        assertTrue(dao.data.isEmpty());
    }

    @Test
    void createEleve_utilisateurNulRefuse() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.createEleve(null, "Benali", "Sara", "2 bac SM")
        );
    }

    @Test
    void createEleve_champsVidesRefuses() {
        assertThrows(IllegalArgumentException.class,
                () -> service.createEleve(admin, "", "Sara", "2 bac SM"));

        assertThrows(IllegalArgumentException.class,
                () -> service.createEleve(admin, "Benali", "   ", "2 bac SM"));

        assertThrows(IllegalArgumentException.class,
                () -> service.createEleve(admin, "Benali", "Sara", null));

        assertTrue(dao.data.isEmpty());
    }

    @Test
    void createEleve_nomAvecChiffreRefuse() {
        IllegalArgumentException e = assertThrows(
                IllegalArgumentException.class,
                () -> service.createEleve(admin, "Ali2", "Sara", "2 bac SM")
        );

        assertTrue(e.getMessage().contains("lettres"));
    }

    @Test
    void createEleve_nomTropLongRefuse() {
        String longName = "A".repeat(101);

        assertThrows(IllegalArgumentException.class,
                () -> service.createEleve(admin, longName, "Sara", "2 bac SM"));
    }

    @Test
    void createEleve_doublonRefuse_sansTenirCompteDeLaCasse() throws SQLException {
        service.createEleve(admin, "Benali", "Sara", "2 bac SM");

        IllegalArgumentException e = assertThrows(
                IllegalArgumentException.class,
                () -> service.createEleve(admin, "BENALI", "sara", "2 BAC SM")
        );

        assertTrue(e.getMessage().contains("existe déjà"));
        assertEquals(1, dao.data.size());
    }

    @Test
    void createEleve_memeNomAutreNiveauAccepte() throws SQLException {
        service.createEleve(admin, "Benali", "Sara", "2 bac SM");
        service.createEleve(admin, "Benali", "Sara", "1 bac SM");

        assertEquals(2, dao.data.size());
    }

    // ------------------------------------------------------------------
    // Modification
    // ------------------------------------------------------------------

    @Test
    void updateEleve_valide_modifieLesChamps() throws SQLException {
        int id = service.createEleve(admin, "Benali", "Sara", "2 bac SM");

        service.updateEleve(admin, id, "Benali", "Sara", "Terminale");

        assertEquals("Terminale", dao.data.get(0).getNiveau());
    }

    @Test
    void updateEleve_inexistantRefuse() {
        IllegalArgumentException e = assertThrows(
                IllegalArgumentException.class,
                () -> service.updateEleve(admin, 99, "Benali", "Sara", "2 bac SM")
        );

        assertTrue(e.getMessage().contains("introuvable"));
    }

    @Test
    void updateEleve_doublonAvecUnAutreEleveRefuse() throws SQLException {
        service.createEleve(admin, "Benali", "Sara", "2 bac SM");
        int secondId = service.createEleve(admin, "Alami", "Yassine", "2 bac SM");

        assertThrows(
                IllegalArgumentException.class,
                () -> service.updateEleve(admin, secondId, "Benali", "Sara", "2 bac SM")
        );
    }

    @Test
    void updateEleve_garderSesPropresValeursEstAutorise() throws SQLException {
        int id = service.createEleve(admin, "Benali", "Sara", "2 bac SM");

        // Même nom, prénom, niveau que lui-même : pas un doublon
        service.updateEleve(admin, id, "Benali", "Sara", "2 bac SM");

        assertEquals(1, dao.data.size());
    }

    @Test
    void updateEleve_enseignantRefuse() throws SQLException {
        int id = service.createEleve(admin, "Benali", "Sara", "2 bac SM");

        assertThrows(
                IllegalArgumentException.class,
                () -> service.updateEleve(enseignant, id, "Benali", "Sara", "Terminale")
        );

        assertEquals("2 bac SM", dao.data.get(0).getNiveau());
    }

    // ------------------------------------------------------------------
    // Suppression
    // ------------------------------------------------------------------

    @Test
    void deleteEleve_sansDependances_supprime() throws SQLException {
        int id = service.createEleve(admin, "Benali", "Sara", "2 bac SM");

        service.deleteEleve(admin, id);

        assertTrue(dao.data.isEmpty());
    }

    @Test
    void deleteEleve_avecInscriptionsRefuse() throws SQLException {
        int id = service.createEleve(admin, "Benali", "Sara", "2 bac SM");
        dao.hasDependencies = true;

        IllegalArgumentException e = assertThrows(
                IllegalArgumentException.class,
                () -> service.deleteEleve(admin, id)
        );

        assertTrue(e.getMessage().contains("Impossible de supprimer"));
        assertEquals(1, dao.data.size());
    }

    @Test
    void deleteEleve_enseignantRefuse() throws SQLException {
        int id = service.createEleve(admin, "Benali", "Sara", "2 bac SM");

        assertThrows(
                IllegalArgumentException.class,
                () -> service.deleteEleve(enseignant, id)
        );

        assertFalse(dao.data.isEmpty());
    }

    @Test
    void deleteEleve_inexistantRefuse() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.deleteEleve(admin, 42)
        );
    }

    // ------------------------------------------------------------------
    // Faux DAO en mémoire (aucun accès à MySQL)
    // ------------------------------------------------------------------

    private static class FakeEleveDAO extends EleveDAO {

        final List<Eleve> data = new ArrayList<>();
        int nextId = 1;
        boolean hasDependencies = false;

        @Override
        public int insert(Eleve eleve) {
            eleve.setId(nextId++);
            data.add(eleve);
            return eleve.getId();
        }

        @Override
        public Optional<Eleve> findById(int id) {
            return data.stream().filter(e -> e.getId() == id).findFirst();
        }

        @Override
        public void update(Eleve eleve) {
            for (int i = 0; i < data.size(); i++) {
                if (data.get(i).getId() == eleve.getId()) {
                    data.set(i, eleve);
                    return;
                }
            }
        }

        @Override
        public void delete(int id) {
            data.removeIf(e -> e.getId() == id);
        }

        @Override
        public boolean existsByNomPrenomNiveau(String nom, String prenom, String niveau) {
            return data.stream().anyMatch(e -> same(e, nom, prenom, niveau));
        }

        @Override
        public boolean existsByNomPrenomNiveauExcluding(String nom, String prenom,
                                                        String niveau, int eleveId) {
            return data.stream()
                    .anyMatch(e -> e.getId() != eleveId && same(e, nom, prenom, niveau));
        }

        @Override
        public boolean hasDependencies(int eleveId) {
            return hasDependencies;
        }

        private boolean same(Eleve e, String nom, String prenom, String niveau) {
            return e.getNom().equalsIgnoreCase(nom)
                    && e.getPrenom().equalsIgnoreCase(prenom)
                    && e.getNiveau().equalsIgnoreCase(niveau);
        }
    }
}
