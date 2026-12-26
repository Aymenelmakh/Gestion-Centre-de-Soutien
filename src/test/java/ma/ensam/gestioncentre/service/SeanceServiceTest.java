package ma.ensam.gestioncentre.service;

import ma.ensam.gestioncentre.dao.PresenceDAO;
import ma.ensam.gestioncentre.dao.SeanceDAO;
import ma.ensam.gestioncentre.model.Seance;
import ma.ensam.gestioncentre.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SeanceServiceTest {

    private FakeSeanceDAO seanceDAO;
    private FakePresenceDAO presenceDAO;
    private SeanceService service;

    private final User admin = new User(1, "Admin", "admin", "admin@mail.com", "hash", "ADMIN", null, "ACTIF");
    private final User enseignant = new User(2, "Prof", "prof", "prof@mail.com", "hash", "ENSEIGNANT", 10, "ACTIF");

    @BeforeEach
    void setUp() {
        seanceDAO = new FakeSeanceDAO();
        seanceDAO.joursParCreneau.put(1, 1); // Lundi
        seanceDAO.joursParCreneau.put(2, 3); // Mercredi
        presenceDAO = new FakePresenceDAO();
        service = new SeanceService(seanceDAO, presenceDAO);
    }

    @Test
    void planifierSeance_bonJour_enregistre() throws SQLException {
        // 2026-12-28 est un lundi (DayOfWeek.MONDAY = 1)
        Seance s = service.planifierSeance(admin, 1, LocalDate.of(2026, 12, 28));
        assertEquals(1, s.getId());
        assertEquals(LocalDate.of(2026, 12, 28), s.getDate());
    }

    @Test
    void planifierSeance_mauvaisJour_refuse() {
        // 2026-12-29 est un mardi (2 != 1)
        IllegalArgumentException e = assertThrows(
                IllegalArgumentException.class,
                () -> service.planifierSeance(admin, 1, LocalDate.of(2026, 12, 29))
        );
        assertTrue(e.getMessage().contains("Mardi"));
        assertTrue(e.getMessage().contains("Lundi"));
    }

    @Test
    void planifierSeance_enseignantRefuse() {
        IllegalArgumentException e = assertThrows(
                IllegalArgumentException.class,
                () -> service.planifierSeance(enseignant, 1, LocalDate.of(2026, 12, 28))
        );
        assertEquals("Droits insuffisants.", e.getMessage());
    }

    @Test
    void supprimerSeance_avecPresences_refuseAvecMessageClair() throws SQLException {
        Seance s = service.planifierSeance(admin, 1, LocalDate.of(2026, 12, 28));
        presenceDAO.counts.put(s.getId(), 5);

        IllegalStateException e = assertThrows(
                IllegalStateException.class,
                () -> service.supprimerSeance(admin, s.getId())
        );
        assertEquals("Impossible de supprimer : des présences ont été saisies pour cette séance.", e.getMessage());
        assertEquals(1, seanceDAO.data.size());
    }

    @Test
    void modifierSeance_avecPresences_refuseSiDateOuCreneauChange() throws SQLException {
        Seance s = service.planifierSeance(admin, 1, LocalDate.of(2026, 12, 28));
        presenceDAO.counts.put(s.getId(), 3);

        Seance modifieeDate = new Seance(s.getId(), 1, LocalDate.of(2027, 1, 4));
        IllegalStateException e1 = assertThrows(
                IllegalStateException.class,
                () -> service.modifierSeance(admin, modifieeDate)
        );
        assertTrue(e1.getMessage().contains("Impossible de modifier"));

        Seance modifieeCreneau = new Seance(s.getId(), 2, LocalDate.of(2026, 12, 28));
        IllegalStateException e2 = assertThrows(
                IllegalStateException.class,
                () -> service.modifierSeance(admin, modifieeCreneau)
        );
        assertTrue(e2.getMessage().contains("Impossible de modifier"));
    }

    @Test
    void modifierEtSupprimerSeance_sansPresences_autorise() throws SQLException {
        Seance s = service.planifierSeance(admin, 1, LocalDate.of(2026, 12, 28));

        Seance modifiee = new Seance(s.getId(), 2, LocalDate.of(2026, 12, 30)); // Mercredi
        assertTrue(service.modifierSeance(admin, modifiee));
        assertEquals(2, seanceDAO.findById(s.getId()).getCreneauId());

        assertTrue(service.supprimerSeance(admin, s.getId()));
        assertTrue(seanceDAO.data.isEmpty());
    }

    private static class FakeSeanceDAO extends SeanceDAO {
        final List<Seance> data = new ArrayList<>();
        final Map<Integer, Integer> joursParCreneau = new HashMap<>();
        int nextId = 1;

        @Override
        public Seance create(Seance seance) {
            seance.setId(nextId++);
            data.add(new Seance(seance.getId(), seance.getCreneauId(), seance.getDateSeance()));
            return seance;
        }

        @Override
        public Seance findById(int id) {
            return data.stream().filter(s -> s.getId() == id).findFirst().orElse(null);
        }

        @Override
        public Integer findJourSemaine(int creneauId) {
            return joursParCreneau.get(creneauId);
        }

        @Override
        public boolean existsConflict(int creneauId, LocalDate dateSeance, Integer excludeSeanceId) {
            return data.stream().anyMatch(s ->
                    (excludeSeanceId == null || s.getId() != excludeSeanceId)
                            && s.getCreneauId() == creneauId
                            && s.getDateSeance().equals(dateSeance)
            );
        }

        @Override
        public boolean update(Seance seance) {
            for (int i = 0; i < data.size(); i++) {
                if (data.get(i).getId() == seance.getId()) {
                    data.set(i, new Seance(seance.getId(), seance.getCreneauId(), seance.getDateSeance()));
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean deleteById(int id) {
            return data.removeIf(s -> s.getId() == id);
        }
    }

    private static class FakePresenceDAO extends PresenceDAO {
        final Map<Integer, Integer> counts = new HashMap<>();

        @Override
        public int countBySeance(int seanceId) {
            return counts.getOrDefault(seanceId, 0);
        }
    }
}
