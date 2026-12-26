package ma.ensam.gestioncentre.service;

import ma.ensam.gestioncentre.dao.CoursDAO;
import ma.ensam.gestioncentre.dao.CreneauDAO;
import ma.ensam.gestioncentre.dao.SalleDAO;
import ma.ensam.gestioncentre.model.Cours;
import ma.ensam.gestioncentre.model.Creneau;
import ma.ensam.gestioncentre.model.Salle;
import ma.ensam.gestioncentre.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CreneauServiceTest {

    private FakeCreneauDAO creneauDAO;
    private FakeCoursDAO coursDAO;
    private FakeSalleDAO salleDAO;
    private CreneauService service;

    private final User admin = new User(1, "Admin", "admin", "admin@mail.com", "hash", "ADMIN", null, "ACTIF");
    private final User enseignant = new User(2, "Prof", "prof", "prof@mail.com", "hash", "ENSEIGNANT", 10, "ACTIF");

    @BeforeEach
    void setUp() {
        coursDAO = new FakeCoursDAO();
        coursDAO.data.put(1, new Cours(1, "Maths", 1, 10, 20, BigDecimal.TEN));
        coursDAO.data.put(2, new Cours(2, "Physique", 2, 10, 20, BigDecimal.TEN));
        coursDAO.data.put(3, new Cours(3, "Français", 3, 20, 20, BigDecimal.TEN));

        salleDAO = new FakeSalleDAO();
        salleDAO.data.put(1, new Salle(1, "Salle A1", 25));
        salleDAO.data.put(2, new Salle(2, "Salle B1", 25));

        creneauDAO = new FakeCreneauDAO(coursDAO);
        service = new CreneauService(creneauDAO, coursDAO, salleDAO);
    }

    @Test
    void ajouterCreneau_valideEtConsecutifAutorise() throws SQLException {
        Creneau c1 = service.ajouterCreneau(admin, 1, 1, 1, LocalTime.of(9, 0), LocalTime.of(11, 0));
        Creneau c2 = service.ajouterCreneau(admin, 3, 1, 1, LocalTime.of(11, 0), LocalTime.of(13, 0));

        assertEquals(1, c1.getId());
        assertEquals(2, c2.getId());
        assertEquals(2, creneauDAO.data.size());
    }

    @Test
    void ajouterCreneau_enseignantRefuse() {
        IllegalArgumentException e = assertThrows(
                IllegalArgumentException.class,
                () -> service.ajouterCreneau(enseignant, 1, 1, 1, LocalTime.of(9, 0), LocalTime.of(11, 0))
        );
        assertEquals("Droits insuffisants.", e.getMessage());
    }

    @Test
    void ajouterCreneau_conflitSalleRefuse() throws SQLException {
        service.ajouterCreneau(admin, 1, 1, 1, LocalTime.of(9, 0), LocalTime.of(11, 0));

        IllegalStateException e = assertThrows(
                IllegalStateException.class,
                () -> service.ajouterCreneau(admin, 3, 1, 1, LocalTime.of(10, 0), LocalTime.of(12, 0))
        );
        assertTrue(e.getMessage().contains("salle"));
    }

    @Test
    void ajouterCreneau_conflitEnseignantRefuse() throws SQLException {
        service.ajouterCreneau(admin, 1, 1, 1, LocalTime.of(9, 0), LocalTime.of(11, 0));

        // Cours 2 a le même enseignant (10), salle différente (2)
        IllegalStateException e = assertThrows(
                IllegalStateException.class,
                () -> service.ajouterCreneau(admin, 2, 2, 1, LocalTime.of(10, 0), LocalTime.of(12, 0))
        );
        assertTrue(e.getMessage().contains("enseignant"));
    }

    @Test
    void ajouterCreneau_horairesInvalidesRefuses() {
        assertThrows(IllegalArgumentException.class,
                () -> service.ajouterCreneau(admin, 1, 1, 1, LocalTime.of(11, 0), LocalTime.of(9, 0)));
        assertThrows(IllegalArgumentException.class,
                () -> service.ajouterCreneau(admin, 1, 1, 8, LocalTime.of(9, 0), LocalTime.of(11, 0)));
    }

    @Test
    void modifierCreneau_soiMemeAutoriseMaisConflitAutreRefuse() throws SQLException {
        Creneau c1 = service.ajouterCreneau(admin, 1, 1, 1, LocalTime.of(9, 0), LocalTime.of(11, 0));
        service.ajouterCreneau(admin, 3, 2, 1, LocalTime.of(10, 0), LocalTime.of(12, 0));

        c1.setHeureFin(LocalTime.of(10, 30));
        assertTrue(service.modifierCreneau(admin, c1));

        c1.setSalleId(2);
        assertThrows(IllegalStateException.class, () -> service.modifierCreneau(admin, c1));
    }

    @Test
    void modifierJour_avecSeancesRefuse() throws SQLException {
        Creneau c1 = service.ajouterCreneau(admin, 1, 1, 1, LocalTime.of(9, 0), LocalTime.of(11, 0));
        creneauDAO.creneauxAvecSeances.add(c1.getId());

        c1.setJourSemaine(2);
        assertThrows(IllegalStateException.class, () -> service.modifierCreneau(admin, c1));
    }

    @Test
    void supprimerCreneau_avecSeancesRefuse() throws SQLException {
        Creneau c1 = service.ajouterCreneau(admin, 1, 1, 1, LocalTime.of(9, 0), LocalTime.of(11, 0));
        creneauDAO.creneauxAvecSeances.add(c1.getId());

        assertThrows(IllegalStateException.class, () -> service.supprimerCreneau(admin, c1.getId()));

        creneauDAO.creneauxAvecSeances.clear();
        assertTrue(service.supprimerCreneau(admin, c1.getId()));
        assertTrue(creneauDAO.data.isEmpty());
    }

    private static class FakeCoursDAO extends CoursDAO {
        final Map<Integer, Cours> data = new HashMap<>();

        @Override
        public Optional<Cours> findById(int id) {
            return Optional.ofNullable(data.get(id));
        }
    }

    private static class FakeSalleDAO extends SalleDAO {
        final Map<Integer, Salle> data = new HashMap<>();

        @Override
        public Optional<Salle> findById(int id) {
            return Optional.ofNullable(data.get(id));
        }
    }

    private static class FakeCreneauDAO extends CreneauDAO {
        final List<Creneau> data = new ArrayList<>();
        final Set<Integer> creneauxAvecSeances = new HashSet<>();
        final FakeCoursDAO coursDAO;
        int nextId = 1;

        FakeCreneauDAO(FakeCoursDAO coursDAO) {
            this.coursDAO = coursDAO;
        }

        @Override
        public Creneau create(Creneau creneau) {
            creneau.setId(nextId++);
            data.add(new Creneau(
                    creneau.getId(), creneau.getCoursId(), creneau.getSalleId(),
                    creneau.getJourSemaine(), creneau.getHeureDebut(), creneau.getHeureFin()
            ));
            return creneau;
        }

        @Override
        public List<Creneau> findAll() {
            return new ArrayList<>(data);
        }

        @Override
        public Optional<Creneau> findById(int id) {
            return data.stream().filter(c -> c.getId() == id).findFirst();
        }

        @Override
        public boolean update(Creneau creneau) {
            for (int i = 0; i < data.size(); i++) {
                if (data.get(i).getId() == creneau.getId()) {
                    data.set(i, new Creneau(
                            creneau.getId(), creneau.getCoursId(), creneau.getSalleId(),
                            creneau.getJourSemaine(), creneau.getHeureDebut(), creneau.getHeureFin()
                    ));
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean deleteById(int id) {
            return data.removeIf(c -> c.getId() == id);
        }

        @Override
        public boolean existsSalleConflict(int salleId, int jourSemaine,
                                           LocalTime heureDebut, LocalTime heureFin,
                                           Integer excludeCreneauId) {
            return data.stream().anyMatch(c ->
                    (excludeCreneauId == null || c.getId() != excludeCreneauId)
                            && c.getSalleId() == salleId
                            && c.getJourSemaine() == jourSemaine
                            && c.getHeureDebut().isBefore(heureFin)
                            && c.getHeureFin().isAfter(heureDebut)
            );
        }

        @Override
        public boolean existsEnseignantConflict(int enseignantId, int jourSemaine,
                                                LocalTime heureDebut, LocalTime heureFin,
                                                Integer excludeCreneauId) {
            return data.stream().anyMatch(c -> {
                if (excludeCreneauId != null && c.getId() == excludeCreneauId) return false;
                Cours cours = coursDAO.data.get(c.getCoursId());
                return cours != null
                        && cours.getEnseignantId() == enseignantId
                        && c.getJourSemaine() == jourSemaine
                        && c.getHeureDebut().isBefore(heureFin)
                        && c.getHeureFin().isAfter(heureDebut);
            });
        }

        @Override
        public boolean hasSeances(int creneauId) {
            return creneauxAvecSeances.contains(creneauId);
        }
    }
}
