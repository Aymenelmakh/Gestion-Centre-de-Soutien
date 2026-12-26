package ma.ensam.gestioncentre.service;

import ma.ensam.gestioncentre.dao.SalleDAO;
import ma.ensam.gestioncentre.model.Salle;
import ma.ensam.gestioncentre.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SalleServiceTest {

    private FakeSalleDAO dao;
    private SalleService service;

    private final User admin = user("ADMIN");
    private final User secretaire = user("SECRETAIRE");
    private final User enseignant = user("ENSEIGNANT");

    @BeforeEach
    void setUp() {
        dao = new FakeSalleDAO();
        service = new SalleService(dao);
    }

    private static User user(String role) {
        return new User(1, "Test", "test", "test@mail.com", "hash", role, null, "ACTIF");
    }

    @Test
    void ajouterSalle_adminEtSecretaireAutorises() throws SQLException {
        Salle s1 = service.ajouterSalle(admin, " Salle A1 ", 30);
        Salle s2 = service.ajouterSalle(secretaire, "Salle B2", 25);

        assertEquals(1, s1.getId());
        assertEquals("Salle A1", s1.getNom());
        assertEquals(2, s2.getId());
        assertEquals(2, dao.data.size());
    }

    @Test
    void ecriture_enseignantOuNull_refuse() throws SQLException {
        Salle s = service.ajouterSalle(admin, "Salle A1", 30);

        IllegalArgumentException e1 = assertThrows(
                IllegalArgumentException.class,
                () -> service.ajouterSalle(enseignant, "Salle B1", 20)
        );
        assertEquals("Droits insuffisants.", e1.getMessage());

        IllegalArgumentException e2 = assertThrows(
                IllegalArgumentException.class,
                () -> service.modifierSalle(null, s)
        );
        assertEquals("Droits insuffisants.", e2.getMessage());

        IllegalArgumentException e3 = assertThrows(
                IllegalArgumentException.class,
                () -> service.supprimerSalle(enseignant, s.getId())
        );
        assertEquals("Droits insuffisants.", e3.getMessage());
    }

    @Test
    void modifierEtSupprimerSalle_valide() throws SQLException {
        Salle s = service.ajouterSalle(admin, "Salle A1", 30);
        s.setNom(" Salle A1 Bis ");
        s.setCapacite(40);

        assertTrue(service.modifierSalle(secretaire, s));
        assertEquals("Salle A1 Bis", dao.data.get(0).getNom());
        assertEquals(40, dao.data.get(0).getCapacite());

        assertTrue(service.supprimerSalle(admin, s.getId()));
        assertTrue(dao.data.isEmpty());
    }

    private static class FakeSalleDAO extends SalleDAO {
        final List<Salle> data = new ArrayList<>();
        int nextId = 1;

        @Override
        public Salle create(Salle salle) {
            salle.setId(nextId++);
            data.add(salle);
            return salle;
        }

        @Override
        public List<Salle> findAll() {
            return new ArrayList<>(data);
        }

        @Override
        public Optional<Salle> findById(int id) {
            return data.stream().filter(s -> s.getId() == id).findFirst();
        }

        @Override
        public boolean update(Salle salle) {
            for (int i = 0; i < data.size(); i++) {
                if (data.get(i).getId() == salle.getId()) {
                    data.set(i, salle);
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
}
