package ma.ensam.gestioncentre.service;


import ma.ensam.gestioncentre.dao.EleveDAO;
import ma.ensam.gestioncentre.dao.FactureDAO;
import ma.ensam.gestioncentre.dao.PaiementDAO;
import ma.ensam.gestioncentre.model.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class FacturationServiceTest {

    private final User admin = new User(1, "A", "a", "a@a.ma", "x", "ADMIN", null, "ACTIF");
    private final User prof = new User(2, "P", "p", "p@a.ma", "x", "ENSEIGNANT", null, "ACTIF");

    private FakeFactureDAO factureDAO;
    private FakePaiementDAO paiementDAO;
    private FacturationService service;

    @BeforeEach
    void setUp() {
        paiementDAO = new FakePaiementDAO();
        factureDAO = new FakeFactureDAO(paiementDAO);

        EleveService eleveService = new EleveService(new EleveDAO() {
            @Override
            public Optional<Eleve> findById(int id) {
                return id == 10 ? Optional.of(new Eleve(10, "Alaoui", "Sara", "3AC"))
                                : Optional.empty();
            }
        });

        service = new FacturationService(factureDAO, paiementDAO,
                eleveService, new ParentService());
    }

    private int factureDe500() throws Exception {
        return service.creerFacture(admin, 10,
                List.of(new FactureLigne("Maths", new BigDecimal("300")),
                        new FactureLigne("Physique", new BigDecimal("200"))));
    }

    @Test
    void creerFacture_calculeLeTotal() throws Exception {
        int id = factureDe500();
        assertEquals(0, new BigDecimal("500.00")
                .compareTo(factureDAO.findById(id).get().getMontantTotal()));
    }

    @Test
    void creerFacture_sansLigneRefusee() {
        assertThrows(IllegalArgumentException.class,
                () -> service.creerFacture(admin, 10, List.of()));
    }

    @Test
    void paiementPartielPuisTotal() throws Exception {
        int id = factureDe500();

        service.enregistrerPaiement(admin, id, new BigDecimal("200"), ModePaiement.ESPECES);
        assertEquals(StatutFacture.PARTIELLE, factureDAO.findById(id).get().getStatut());

        service.enregistrerPaiement(admin, id, new BigDecimal("300"), ModePaiement.CHEQUE);
        assertEquals(StatutFacture.PAYEE, factureDAO.findById(id).get().getStatut());
    }

    @Test
    void paiementSuperieurAuSoldeRefuse() throws Exception {
        int id = factureDe500();
        assertThrows(IllegalArgumentException.class, () ->
                service.enregistrerPaiement(admin, id, new BigDecimal("501"), ModePaiement.ESPECES));
    }

    @Test
    void paiementNulOuNegatifRefuse() throws Exception {
        int id = factureDe500();
        assertThrows(IllegalArgumentException.class, () ->
                service.enregistrerPaiement(admin, id, BigDecimal.ZERO, ModePaiement.ESPECES));
        assertThrows(IllegalArgumentException.class, () ->
                service.enregistrerPaiement(admin, id, new BigDecimal("-5"), ModePaiement.ESPECES));
    }

    @Test
    void enseignantRefuse() {
        assertThrows(IllegalArgumentException.class,
                () -> service.creerFacture(prof, 10,
                        List.of(new FactureLigne("Maths", new BigDecimal("100")))));
    }

    @Test
    void annulationRefuseeSiPaiementExistant() throws Exception {
        int id = factureDe500();
        service.enregistrerPaiement(admin, id, new BigDecimal("100"), ModePaiement.ESPECES);
        assertThrows(IllegalArgumentException.class, () -> service.annulerFacture(admin, id));
    }
        @Test
    void modifierRemise_recalculeLeTotal() throws Exception {
        int id = factureDe500();
        service.modifierRemise(admin, id, new BigDecimal("50"), "Fratrie");

        Facture f = factureDAO.findById(id).get();
        assertEquals(0, new BigDecimal("450.00").compareTo(f.getMontantTotal()));
        assertEquals("Fratrie", f.getMotifRemise());
    }

    @Test
    void modifierRemise_refuseeSiPaiementExistant() throws Exception {
        int id = factureDe500();
        service.enregistrerPaiement(admin, id, new BigDecimal("100"), ModePaiement.ESPECES);
        assertThrows(IllegalArgumentException.class,
                () -> service.modifierRemise(admin, id, new BigDecimal("50"), "Fratrie"));
    }

    @Test
    void modifierRemise_sansMotifRefusee() throws Exception {
        int id = factureDe500();
        assertThrows(IllegalArgumentException.class,
                () -> service.modifierRemise(admin, id, new BigDecimal("50"), " "));
    }

    @Test
    void modifierRemise_grosseRemiseReserveeALAdmin() throws Exception {
        User secretaire = new User(3, "S", "s", "s@a.ma", "x", "SECRETAIRE", null, "ACTIF");
        int id = factureDe500();
        assertThrows(IllegalArgumentException.class,
                () -> service.modifierRemise(secretaire, id, new BigDecimal("150"), "Geste"));
        assertDoesNotThrow(() -> service.modifierRemise(admin, id, new BigDecimal("150"), "Geste"));
    }

    // ------------------ faux DAO en mémoire ------------------

    static class FakePaiementDAO extends PaiementDAO {
        final List<Paiement> items = new ArrayList<>();

        @Override
        public int insert(Paiement p) {
            items.add(p);
            return items.size();
        }

        @Override
        public List<Paiement> findByFactureId(int factureId) {
            return items.stream().filter(p -> p.getFactureId() == factureId).toList();
        }

        BigDecimal total(int factureId) {
            return findByFactureId(factureId).stream()
                    .map(Paiement::getMontant).reduce(BigDecimal.ZERO, BigDecimal::add);
        }
    }

    static class FakeFactureDAO extends FactureDAO {
        final Map<Integer, Facture> items = new HashMap<>();
        final FakePaiementDAO paiements;

        FakeFactureDAO(FakePaiementDAO paiements) { this.paiements = paiements; }

        @Override
        public String nextNumero(int annee) { return "F-" + annee + "-" + (items.size() + 1); }

        @Override
        public int insert(Facture f) {
            int id = items.size() + 1;
            f.setId(id);
            items.put(id, f);
            return id;
        }

        @Override
        public Optional<Facture> findById(int id) {
            Facture f = items.get(id);
            if (f != null) f.setMontantPaye(paiements.total(id));
            return Optional.ofNullable(f);
        }

        @Override
        public void updateStatut(int id, StatutFacture statut) {
            items.get(id).setStatut(statut);
        }
                @Override
        public void updateRemise(int id, BigDecimal remise, String motif, BigDecimal total) {
            Facture f = items.get(id);
            f.setRemise(remise);
            f.setMotifRemise(motif);
            f.setMontantTotal(total);
        }
    }
}
