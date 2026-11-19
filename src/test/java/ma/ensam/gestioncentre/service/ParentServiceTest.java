package ma.ensam.gestioncentre.service;

import ma.ensam.gestioncentre.dao.ParentDAO;
import ma.ensam.gestioncentre.model.Parent;
import ma.ensam.gestioncentre.model.ParentLien;
import ma.ensam.gestioncentre.model.User;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests de ParentService sans base de données :
 * le DAO est remplacé par un faux DAO qui garde parents et liens en mémoire.
 */
class ParentServiceTest {

    private FakeParentDAO dao;
    private ParentService service;

    private final User admin = user("ADMIN");
    private final User secretaire = user("SECRETAIRE");
    private final User enseignant = user("ENSEIGNANT");

    @BeforeEach
    void setUp() {
        dao = new FakeParentDAO();
        service = new ParentService(dao);
    }

    private static User user(String role) {
        return new User(1, "Test", "test", "test@mail.com", "hash", role, null, "ACTIF");
    }

    // ------------------------------------------------------------------
    // Création d'un parent
    // ------------------------------------------------------------------

    @Test
    void createParent_valide_enregistreEtRetourneId() throws SQLException {
        int id = service.createParent(admin, "Karim Benali", "0612345678");

        assertEquals(1, id);
        assertEquals("Karim Benali", dao.parents.get(0).getNom());
    }

    @Test
    void createParent_secretairePeutCreer() throws SQLException {
        service.createParent(secretaire, "Karim Benali", "0612345678");

        assertEquals(1, dao.parents.size());
    }

    @Test
    void createParent_telephoneAvecEspacesEstNormalise() throws SQLException {
        service.createParent(admin, "Karim Benali", "06 12-34.56 78");

        assertEquals("0612345678", dao.parents.get(0).getTelephone());
    }

    @Test
    void createParent_formatInternationalAccepte() throws SQLException {
        service.createParent(admin, "Karim Benali", "+212612345678");

        assertEquals("+212612345678", dao.parents.get(0).getTelephone());
    }

    @Test
    void createParent_telephoneInvalideRefuse() {
        IllegalArgumentException e = assertThrows(
                IllegalArgumentException.class,
                () -> service.createParent(admin, "Karim Benali", "123")
        );

        assertTrue(e.getMessage().contains("téléphone"));
        assertTrue(dao.parents.isEmpty());
    }

    @Test
    void createParent_telephoneAvecLettresRefuse() {
        assertThrows(IllegalArgumentException.class,
                () -> service.createParent(admin, "Karim Benali", "06abcdefgh"));
    }

    @Test
    void createParent_champsVidesRefuses() {
        assertThrows(IllegalArgumentException.class,
                () -> service.createParent(admin, "", "0612345678"));

        assertThrows(IllegalArgumentException.class,
                () -> service.createParent(admin, "Karim Benali", "  "));

        assertThrows(IllegalArgumentException.class,
                () -> service.createParent(admin, null, null));
    }

    @Test
    void createParent_nomAvecChiffreRefuse() {
        assertThrows(IllegalArgumentException.class,
                () -> service.createParent(admin, "Karim7", "0612345678"));
    }

    @Test
    void createParent_telephoneEnDoubleRefuse() throws SQLException {
        service.createParent(admin, "Karim Benali", "0612345678");

        IllegalArgumentException e = assertThrows(
                IllegalArgumentException.class,
                () -> service.createParent(admin, "Autre Parent", "06 12 34 56 78")
        );

        assertTrue(e.getMessage().contains("existe déjà"));
        assertEquals(1, dao.parents.size());
    }

    @Test
    void createParent_enseignantRefuse() {
        IllegalArgumentException e = assertThrows(
                IllegalArgumentException.class,
                () -> service.createParent(enseignant, "Karim Benali", "0612345678")
        );

        assertTrue(e.getMessage().contains("droits"));
        assertTrue(dao.parents.isEmpty());
    }

    // ------------------------------------------------------------------
    // Modification et suppression d'un parent
    // ------------------------------------------------------------------

    @Test
    void updateParent_valide_modifieLesChamps() throws SQLException {
        int id = service.createParent(admin, "Karim Benali", "0612345678");

        service.updateParent(admin, id, "Karim Alami", "0612345678");

        assertEquals("Karim Alami", dao.parents.get(0).getNom());
    }

    @Test
    void updateParent_telephoneDunAutreParentRefuse() throws SQLException {
        service.createParent(admin, "Karim Benali", "0612345678");
        int secondId = service.createParent(admin, "Sara Alami", "0698765432");

        assertThrows(
                IllegalArgumentException.class,
                () -> service.updateParent(admin, secondId, "Sara Alami", "0612345678")
        );
    }

    @Test
    void updateParent_inexistantRefuse() {
        IllegalArgumentException e = assertThrows(
                IllegalArgumentException.class,
                () -> service.updateParent(admin, 99, "Karim Benali", "0612345678")
        );

        assertTrue(e.getMessage().contains("introuvable"));
    }

    @Test
    void deleteParent_supprimeLeParent() throws SQLException {
        int id = service.createParent(admin, "Karim Benali", "0612345678");

        service.deleteParent(admin, id);

        assertTrue(dao.parents.isEmpty());
    }

    @Test
    void deleteParent_enseignantRefuse() throws SQLException {
        int id = service.createParent(admin, "Karim Benali", "0612345678");

        assertThrows(IllegalArgumentException.class,
                () -> service.deleteParent(enseignant, id));

        assertFalse(dao.parents.isEmpty());
    }

    // ------------------------------------------------------------------
    // Liaison élève - parent
    // ------------------------------------------------------------------

    @Test
    void linkParent_creeLeLien() throws SQLException {
        int parentId = service.createParent(admin, "Karim Benali", "0612345678");

        service.linkParent(admin, 10, parentId, false);

        List<ParentLien> liens = service.findByEleve(10);
        assertEquals(1, liens.size());
        assertFalse(liens.get(0).isPayeur());
    }

    @Test
    void linkParent_dejaLieRefuse() throws SQLException {
        int parentId = service.createParent(admin, "Karim Benali", "0612345678");
        service.linkParent(admin, 10, parentId, false);

        IllegalArgumentException e = assertThrows(
                IllegalArgumentException.class,
                () -> service.linkParent(admin, 10, parentId, false)
        );

        assertTrue(e.getMessage().contains("déjà lié"));
        assertEquals(1, service.findByEleve(10).size());
    }

    @Test
    void linkParent_unSeulPayeurParEleve() throws SQLException {
        int premier = service.createParent(admin, "Karim Benali", "0612345678");
        int second = service.createParent(admin, "Sara Alami", "0698765432");

        service.linkParent(admin, 10, premier, true);
        service.linkParent(admin, 10, second, true);

        List<ParentLien> payeurs = service.findByEleve(10).stream()
                .filter(ParentLien::isPayeur)
                .collect(Collectors.toList());

        assertEquals(1, payeurs.size());
        assertEquals(second, payeurs.get(0).getParent().getId());
    }

    @Test
    void linkParent_enseignantRefuse() throws SQLException {
        int parentId = service.createParent(admin, "Karim Benali", "0612345678");

        assertThrows(IllegalArgumentException.class,
                () -> service.linkParent(enseignant, 10, parentId, false));

        assertTrue(service.findByEleve(10).isEmpty());
    }

    @Test
    void unlinkParent_supprimeLeLien() throws SQLException {
        int parentId = service.createParent(admin, "Karim Benali", "0612345678");
        service.linkParent(admin, 10, parentId, false);

        service.unlinkParent(admin, 10, parentId);

        assertTrue(service.findByEleve(10).isEmpty());
    }

    @Test
    void unlinkParent_pasLieRefuse() throws SQLException {
        int parentId = service.createParent(admin, "Karim Benali", "0612345678");

        assertThrows(IllegalArgumentException.class,
                () -> service.unlinkParent(admin, 10, parentId));
    }

    @Test
    void definePayeur_changeLePayeurEtGardeUnSeul() throws SQLException {
        int premier = service.createParent(admin, "Karim Benali", "0612345678");
        int second = service.createParent(admin, "Sara Alami", "0698765432");
        service.linkParent(admin, 10, premier, true);
        service.linkParent(admin, 10, second, false);

        service.definePayeur(admin, 10, second);

        for (ParentLien lien : service.findByEleve(10)) {
            assertEquals(lien.getParent().getId() == second, lien.isPayeur());
        }
    }

    @Test
    void definePayeur_parentNonLieRefuse() throws SQLException {
        int parentId = service.createParent(admin, "Karim Benali", "0612345678");

        assertThrows(IllegalArgumentException.class,
                () -> service.definePayeur(admin, 10, parentId));
    }

    @Test
    void lecture_ouverteAuxEnseignants() throws SQLException {
        int parentId = service.createParent(admin, "Karim Benali", "0612345678");
        service.linkParent(admin, 10, parentId, true);

        // La consultation ne demande aucun droit d'écriture
        assertEquals(1, service.findByEleve(10).size());
        assertTrue(service.findById(parentId).isPresent());
    }

    // ------------------------------------------------------------------
    // Faux DAO en mémoire (aucun accès à MySQL)
    // ------------------------------------------------------------------

    private static class FakeParentDAO extends ParentDAO {

        private static class Link {
            final int eleveId;
            final int parentId;
            boolean payeur;

            Link(int eleveId, int parentId, boolean payeur) {
                this.eleveId = eleveId;
                this.parentId = parentId;
                this.payeur = payeur;
            }
        }

        final List<Parent> parents = new ArrayList<>();
        final List<Link> links = new ArrayList<>();
        int nextId = 1;

        // --- parents ---

        @Override
        public int insert(Parent parent) {
            parent.setId(nextId++);
            parents.add(parent);
            return parent.getId();
        }

        @Override
        public Optional<Parent> findById(int id) {
            return parents.stream().filter(p -> p.getId() == id).findFirst();
        }

        @Override
        public void update(Parent parent) {
            for (int i = 0; i < parents.size(); i++) {
                if (parents.get(i).getId() == parent.getId()) {
                    parents.set(i, parent);
                    return;
                }
            }
        }

        @Override
        public void delete(int id) {
            parents.removeIf(p -> p.getId() == id);
            links.removeIf(l -> l.parentId == id);
        }

        @Override
        public boolean existsByTelephone(String telephone) {
            return parents.stream().anyMatch(p -> telephone.equals(p.getTelephone()));
        }

        @Override
        public boolean existsByTelephoneExcluding(String telephone, int parentId) {
            return parents.stream()
                    .anyMatch(p -> p.getId() != parentId
                            && telephone.equals(p.getTelephone()));
        }

        // --- liens élève - parent ---

        @Override
        public boolean isLinked(int eleveId, int parentId) {
            return links.stream()
                    .anyMatch(l -> l.eleveId == eleveId && l.parentId == parentId);
        }

        @Override
        public void linkToEleve(int eleveId, int parentId, boolean payeur) {
            links.add(new Link(eleveId, parentId, payeur));
        }

        @Override
        public void unlink(int eleveId, int parentId) {
            links.removeIf(l -> l.eleveId == eleveId && l.parentId == parentId);
        }

        @Override
        public void setPayeur(int eleveId, int parentId, boolean payeur) {
            for (Link link : links) {
                if (link.eleveId == eleveId && link.parentId == parentId) {
                    link.payeur = payeur;
                }
            }
        }

        @Override
        public void clearPayeurs(int eleveId) {
            for (Link link : links) {
                if (link.eleveId == eleveId) {
                    link.payeur = false;
                }
            }
        }

        @Override
        public List<ParentLien> findByEleveId(int eleveId) {
            List<ParentLien> result = new ArrayList<>();

            for (Link link : links) {
                if (link.eleveId == eleveId) {
                    findById(link.parentId).ifPresent(
                            parent -> result.add(new ParentLien(parent, link.payeur))
                    );
                }
            }

            return result;
        }
    }
}
