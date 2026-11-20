package ma.ensam.gestioncentre.service;

import ma.ensam.gestioncentre.dao.FactureDAO;
import ma.ensam.gestioncentre.dao.PaiementDAO;
import ma.ensam.gestioncentre.model.Facture;
import ma.ensam.gestioncentre.model.FactureLigne;
import ma.ensam.gestioncentre.model.ModePaiement;
import ma.ensam.gestioncentre.model.Paiement;
import ma.ensam.gestioncentre.model.Parent;
import ma.ensam.gestioncentre.model.ParentLien;
import ma.ensam.gestioncentre.model.StatutFacture;
import ma.ensam.gestioncentre.model.User;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class FacturationService {

    private static final BigDecimal MAX_MONTANT = new BigDecimal("99999999.99");

    private final FactureDAO factureDAO;
    private final PaiementDAO paiementDAO;
    private final EleveService eleveService;
    private final ParentService parentService;

    public FacturationService() {
        this(new FactureDAO(), new PaiementDAO(),
                new EleveService(), new ParentService());
    }

    // Constructeur utilisé par les tests (faux DAO)
    public FacturationService(FactureDAO factureDAO, PaiementDAO paiementDAO,
                              EleveService eleveService, ParentService parentService) {
        this.factureDAO = factureDAO;
        this.paiementDAO = paiementDAO;
        this.eleveService = eleveService;
        this.parentService = parentService;
    }

    // ------------------------------------------------------------------
    // Lecture (ADMIN et SECRETAIRE : les finances ne sont pas pour l'enseignant)
    // ------------------------------------------------------------------

    public List<Facture> search(User currentUser, String keyword,
                                StatutFacture statut) throws SQLException {
        requireAccess(currentUser);
        return factureDAO.search(keyword, statut);
    }

    public List<Facture> findImpayes(User currentUser) throws SQLException {
        requireAccess(currentUser);
        return factureDAO.search("", null).stream()
                .filter(f -> f.getStatut() == StatutFacture.IMPAYEE
                        || f.getStatut() == StatutFacture.PARTIELLE)
                .toList();
    }

    public Optional<Facture> findById(User currentUser, int factureId) throws SQLException {
        requireAccess(currentUser);
        return factureDAO.findById(factureId);
    }

    public List<Paiement> findPaiements(User currentUser, int factureId) throws SQLException {
        requireAccess(currentUser);
        return paiementDAO.findByFactureId(factureId);
    }

    /** Parent payeur de l'élève (pour l'en-tête de la facture et du reçu). */
    public Optional<Parent> findPayeur(int eleveId) throws SQLException {
        return parentService.findByEleve(eleveId).stream()
                .filter(ParentLien::isPayeur)
                .map(ParentLien::getParent)
                .findFirst();
    }

    // ------------------------------------------------------------------
    // Écriture
    // ------------------------------------------------------------------

    public int creerFacture(User currentUser, int eleveId,
                            List<FactureLigne> lignes) throws SQLException {

        requireAccess(currentUser);

        if (eleveService.findById(eleveId).isEmpty()) {
            throw new IllegalArgumentException("Élève introuvable.");
        }

        if (lignes == null || lignes.isEmpty()) {
            throw new IllegalArgumentException(
                    "Ajoutez au moins une ligne à la facture.");
        }

        BigDecimal total = BigDecimal.ZERO;
        List<FactureLigne> propres = new java.util.ArrayList<>();

        for (FactureLigne ligne : lignes) {
            String libelle = ligne.getLibelle() == null ? "" : ligne.getLibelle().trim();
            BigDecimal prix = ligne.getPrixUnitaire();

            if (libelle.isEmpty()) {
                throw new IllegalArgumentException("Chaque ligne doit avoir un libellé.");
            }
            if (libelle.length() > 150) {
                throw new IllegalArgumentException(
                        "Le libellé ne doit pas dépasser 150 caractères.");
            }
            if (prix == null || prix.signum() <= 0) {
                throw new IllegalArgumentException(
                        "Le prix de chaque ligne doit être supérieur à 0.");
            }

            prix = prix.setScale(2, RoundingMode.HALF_UP);
            total = total.add(prix);
            propres.add(new FactureLigne(0, 0, ligne.getCoursId(), libelle, prix));
        }

        if (total.compareTo(MAX_MONTANT) > 0) {
            throw new IllegalArgumentException("Montant total trop élevé.");
        }

        LocalDate aujourdHui = LocalDate.now();

        Facture facture = new Facture();
        facture.setNumero(factureDAO.nextNumero(aujourdHui.getYear()));
        facture.setEleveId(eleveId);
        facture.setMontantTotal(total);
        facture.setStatut(StatutFacture.IMPAYEE);
        facture.setDateEmission(aujourdHui);
        facture.setLignes(propres);

        return factureDAO.insert(facture);
    }

    public int enregistrerPaiement(User currentUser, int factureId,
                                   BigDecimal montant, ModePaiement mode)
            throws SQLException {

        requireAccess(currentUser);

        if (mode == null) {
            throw new IllegalArgumentException("Choisissez un mode de paiement.");
        }
        if (montant == null || montant.signum() <= 0) {
            throw new IllegalArgumentException("Le montant doit être supérieur à 0.");
        }

        montant = montant.setScale(2, RoundingMode.HALF_UP);

        Facture facture = factureDAO.findById(factureId)
                .orElseThrow(() -> new IllegalArgumentException("Facture introuvable."));

        if (facture.getStatut() == StatutFacture.ANNULEE) {
            throw new IllegalArgumentException("Cette facture est annulée.");
        }
        if (facture.getStatut() == StatutFacture.PAYEE) {
            throw new IllegalArgumentException("Cette facture est déjà payée.");
        }

        BigDecimal solde = facture.getSolde();

        if (montant.compareTo(solde) > 0) {
            throw new IllegalArgumentException(
                    "Le paiement dépasse le solde restant (" + solde + ").");
        }

        int paiementId = paiementDAO.insert(new Paiement(factureId, montant, mode));

        StatutFacture nouveau = solde.subtract(montant).signum() == 0
                ? StatutFacture.PAYEE
                : StatutFacture.PARTIELLE;

        factureDAO.updateStatut(factureId, nouveau);

        return paiementId;
    }

    /** Une facture ne peut être annulée que si aucun paiement n'a été encaissé. */
    public void annulerFacture(User currentUser, int factureId) throws SQLException {

        requireAccess(currentUser);

        Facture facture = factureDAO.findById(factureId)
                .orElseThrow(() -> new IllegalArgumentException("Facture introuvable."));

        if (facture.getStatut() == StatutFacture.ANNULEE) {
            throw new IllegalArgumentException("Cette facture est déjà annulée.");
        }
        if (facture.getMontantPaye().signum() > 0) {
            throw new IllegalArgumentException(
                    "Impossible d'annuler une facture qui a déjà des paiements.");
        }

        factureDAO.updateStatut(factureId, StatutFacture.ANNULEE);
    }

    // ------------------------------------------------------------------
    // Méthodes privées
    // ------------------------------------------------------------------

    private void requireAccess(User currentUser) {
        if (currentUser == null
                || (!"ADMIN".equals(currentUser.getRole())
                && !"SECRETAIRE".equals(currentUser.getRole()))) {

            throw new IllegalArgumentException(
                    "Vous n'avez pas les droits pour effectuer cette action."
            );
        }
    }
}
