package ma.ensam.gestioncentre.service;

import ma.ensam.gestioncentre.dao.FactureDAO;
import ma.ensam.gestioncentre.dao.PaiementDAO;
import ma.ensam.gestioncentre.model.Eleve;
import ma.ensam.gestioncentre.model.Facture;
import ma.ensam.gestioncentre.model.FactureLigne;
import ma.ensam.gestioncentre.model.ModePaiement;
import ma.ensam.gestioncentre.model.Paiement;
import ma.ensam.gestioncentre.model.Parent;
import ma.ensam.gestioncentre.model.ParentLien;
import ma.ensam.gestioncentre.model.StatutFacture;
import ma.ensam.gestioncentre.model.TypeRemise;
import ma.ensam.gestioncentre.model.User;
import ma.ensam.gestioncentre.model.Cours;
import ma.ensam.gestioncentre.util.CalendrierScolaire;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public class FacturationService {

    private static final BigDecimal MAX_MONTANT = new BigDecimal("99999999.99");
    private static final BigDecimal CENT = new BigDecimal("100");
    /** Au-delà de ce pourcentage, la remise manuelle est réservée à l'ADMIN. */
    private static final BigDecimal MAX_REMISE_SECRETAIRE = new BigDecimal("20");

    private final FactureDAO factureDAO;
    private final PaiementDAO paiementDAO;
    private final EleveService eleveService;
    private final ParentService parentService;
    private final CoursService coursService;
    
    public FacturationService() {
        this(new FactureDAO(), new PaiementDAO(),
                new EleveService(), new ParentService(), new CoursService());
    }

    // Constructeur conservé pour les tests existants
    public FacturationService(FactureDAO factureDAO, PaiementDAO paiementDAO,
                              EleveService eleveService, ParentService parentService) {
        this(factureDAO, paiementDAO, eleveService, parentService, new CoursService());
    }

    public FacturationService(FactureDAO factureDAO, PaiementDAO paiementDAO,
                              EleveService eleveService, ParentService parentService,
                              CoursService coursService) {
        this.factureDAO = factureDAO;
        this.paiementDAO = paiementDAO;
        this.eleveService = eleveService;
        this.parentService = parentService;
        this.coursService = coursService;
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
     /** Cours proposés pour la facturation (catalogue de la Partie 3). */
    public List<Cours> findCours(User currentUser) throws SQLException {
        requireAccess(currentUser);
        return coursService.findAll();
    }


    // ------------------------------------------------------------------
    // Calendrier et calcul des mensualités
    // ------------------------------------------------------------------

    /** Résultat d'un calcul, affichable avant l'enregistrement. */
    public record Devis(BigDecimal brut, BigDecimal remise, BigDecimal remiseManuelle,
                        BigDecimal total, String motif, List<FactureLigne> lignes) {}

    public static String libelleMois(YearMonth mois) {
        return mois.getMonth().getDisplayName(TextStyle.FULL, Locale.FRENCH)
                + " " + mois.getYear();
    }

    /** Dernier mois facturable pour ce niveau (juin, ou mai pour la 2ème Bac). */
    public static YearMonth finAnneePourNiveau(YearMonth ref, String niveau) {
        return CalendrierScolaire.finAnnee(ref, niveau);
    }

    /** Année complète = 10 % ; au moins 5 mois (semestre) = 5 %. */
    private static BigDecimal pourcentageDuree(long nbMois, long moisAnneeComplete) {
        if (nbMois >= moisAnneeComplete) return new BigDecimal("10");
        if (nbMois >= 5) return new BigDecimal("5");
        return BigDecimal.ZERO;
    }

    /** Calcule les mensualités et les remises sans rien enregistrer (aperçu). */
    public Devis calculerDevis(String prestation, BigDecimal tarifMensuel,
                               YearMonth debut, YearMonth fin,
                               TypeRemise type, BigDecimal valeur, String motif,
                               String niveau) {

        String libelle = prestation == null ? "" : prestation.trim();
        if (libelle.isEmpty()) {
            throw new IllegalArgumentException("Saisissez la prestation ou le cours.");
        }
        if (libelle.length() > 100) {
            throw new IllegalArgumentException("La prestation ne doit pas dépasser 100 caractères.");
        }
        if (tarifMensuel == null || tarifMensuel.signum() <= 0) {
            throw new IllegalArgumentException("Le tarif mensuel doit être supérieur à 0.");
        }
        if (CalendrierScolaire.Niveau.depuis(niveau) == null) {
            throw new IllegalArgumentException(
                    "Niveau « " + niveau + " » non pris en charge : le centre accueille "
                            + "le collège (1re à 3e année), le tronc commun et le Bac (1re et 2e année).");
        }
        if (debut == null || fin == null || fin.isBefore(debut)) {
            throw new IllegalArgumentException("Le mois de fin doit être après le mois de début.");
        }
        if (!CalendrierScolaire.estMoisScolaire(debut) || !CalendrierScolaire.estMoisScolaire(fin)) {
            throw new IllegalArgumentException(
                    "Juillet et août ne sont pas facturés (année scolaire : septembre à juin).");
        }
        YearMonth debutAnnee = CalendrierScolaire.debutAnneeScolaire(debut);
        if (!debutAnnee.equals(CalendrierScolaire.debutAnneeScolaire(fin))) {
            throw new IllegalArgumentException(
                    "Une facture ne peut pas couvrir deux années scolaires.");
        }
        YearMonth finAutorisee = CalendrierScolaire.finAnnee(debut, niveau);
        if (fin.isAfter(finAutorisee)) {
            throw new IllegalArgumentException(
                    "Pour ce niveau, les cours se terminent en " + libelleMois(finAutorisee) + ".");
        }

        long nbMois = debut.until(fin, ChronoUnit.MONTHS) + 1;
        long moisAnnee = debutAnnee.until(finAutorisee, ChronoUnit.MONTHS) + 1;  // 10, ou 9 pour la 2ème Bac

        BigDecimal tarif = tarifMensuel.setScale(2, RoundingMode.HALF_UP);
        List<FactureLigne> lignes = new ArrayList<>();
        for (int i = 0; i < nbMois; i++) {
            YearMonth mois = debut.plusMonths(i);
            lignes.add(new FactureLigne(0, 0, null,
                    libelle + " - " + libelleMois(mois), tarif, mois.atDay(1)));
        }

        BigDecimal brut = tarif.multiply(BigDecimal.valueOf(nbMois));
        BigDecimal remise = BigDecimal.ZERO;
        List<String> motifs = new ArrayList<>();

        // 1) remise de durée
        BigDecimal pct = pourcentageDuree(nbMois, moisAnnee);
        if (pct.signum() > 0) {
            remise = brut.multiply(pct).divide(CENT, 2, RoundingMode.HALF_UP);
            motifs.add("Remise " + nbMois + " mois (" + pct.stripTrailingZeros().toPlainString() + "%)");
        }

        // 2) remise manuelle / promotion, calculée sur le reste
        BigDecimal manuelle = BigDecimal.ZERO;
        TypeRemise t = type == null ? TypeRemise.AUCUNE : type;
        if (t != TypeRemise.AUCUNE) {
            if (valeur == null || valeur.signum() <= 0) {
                throw new IllegalArgumentException("La valeur de la remise doit être supérieure à 0.");
            }
            String motifNettoye = motif == null ? "" : motif.trim();
            if (motifNettoye.isEmpty()) {
                throw new IllegalArgumentException("Précisez le motif de la remise (ex. Promotion rentrée).");
            }
            BigDecimal reste = brut.subtract(remise);
            if (t == TypeRemise.POURCENTAGE) {
                if (valeur.compareTo(CENT) > 0) {
                    throw new IllegalArgumentException("Le pourcentage ne peut pas dépasser 100.");
                }
                manuelle = reste.multiply(valeur).divide(CENT, 2, RoundingMode.HALF_UP);
            } else {
                manuelle = valeur.setScale(2, RoundingMode.HALF_UP);
            }
            remise = remise.add(manuelle);
            motifs.add(motifNettoye);
        }

        if (remise.compareTo(brut) >= 0) {
            throw new IllegalArgumentException("La remise ne peut pas couvrir tout le montant.");
        }

        return new Devis(brut, remise, manuelle, brut.subtract(remise),
                String.join(" + ", motifs), lignes);
    }

    // ------------------------------------------------------------------
    // Écriture
    // ------------------------------------------------------------------

    /** Facture avec lignes libres (ex. frais d'inscription). */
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
        List<FactureLigne> propres = new ArrayList<>();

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
        facture.setMontantBrut(total);
        facture.setStatut(StatutFacture.IMPAYEE);
        facture.setDateEmission(aujourdHui);
        facture.setLignes(propres);

        return factureDAO.insert(facture);
    }

        /** Saisie libre (sans cours du catalogue) : cours_id reste nul. */
    public int creerFactureMensuelle(User currentUser, int eleveId, String prestation,
                                     BigDecimal tarifMensuel, YearMonth debut, YearMonth fin,
                                     TypeRemise type, BigDecimal valeur, String motif)
            throws SQLException {
        return creerFactureMensuelle(currentUser, eleveId, null, prestation,
                tarifMensuel, debut, fin, type, valeur, motif);
    }

    /** Facture les mensualités d'un cours du catalogue : intitulé et tarif repris du cours. */
    public int creerFactureCours(User currentUser, int eleveId, int coursId,
                                 YearMonth debut, YearMonth fin,
                                 TypeRemise type, BigDecimal valeur, String motif)
            throws SQLException {

        requireAccess(currentUser);

        Cours cours = coursService.findById(coursId)
                .orElseThrow(() -> new IllegalArgumentException("Cours introuvable."));

        return creerFactureMensuelle(currentUser, eleveId, cours.getId(),
                cours.getIntitule(), cours.getTarif(), debut, fin, type, valeur, motif);
    }

    /** Cœur commun : calcule, vérifie les droits, rattache chaque ligne au cours, enregistre. */
    public int creerFactureMensuelle(User currentUser, int eleveId, Integer coursId,
                                     String prestation, BigDecimal tarifMensuel,
                                     YearMonth debut, YearMonth fin,
                                     TypeRemise type, BigDecimal valeur, String motif)
            throws SQLException {

        requireAccess(currentUser);

        Eleve eleve = eleveService.findById(eleveId)
                .orElseThrow(() -> new IllegalArgumentException("Élève introuvable."));

        Devis devis = calculerDevis(prestation, tarifMensuel, debut, fin,
                type, valeur, motif, eleve.getNiveau());

        // Une grosse remise manuelle demande l'accord de l'administrateur
        BigDecimal plafond = devis.brut().multiply(MAX_REMISE_SECRETAIRE)
                .divide(CENT, 2, RoundingMode.HALF_UP);
        if (devis.remiseManuelle().compareTo(plafond) > 0
                && !"ADMIN".equals(currentUser.getRole())) {
            throw new IllegalArgumentException(
                    "Une remise supérieure à " + MAX_REMISE_SECRETAIRE
                            + "% doit être accordée par un administrateur.");
        }

        // Un mois ne se facture qu'une fois
        for (FactureLigne ligne : devis.lignes()) {
            if (factureDAO.libelleDejaFacture(eleveId, ligne.getLibelle())) {
                throw new IllegalArgumentException("Déjà facturé : " + ligne.getLibelle() + ".");
            }
            ligne.setCoursId(coursId);     // rattachement au cours (nul pour une saisie libre)
        }

        LocalDate aujourdHui = LocalDate.now();

        Facture facture = new Facture();
        facture.setNumero(factureDAO.nextNumero(aujourdHui.getYear()));
        facture.setEleveId(eleveId);
        facture.setMontantBrut(devis.brut());
        facture.setRemise(devis.remise());
        facture.setMotifRemise(devis.motif().isEmpty() ? null : devis.motif());
        facture.setMontantTotal(devis.total());
        facture.setStatut(StatutFacture.IMPAYEE);
        facture.setDateEmission(aujourdHui);
        facture.setLignes(devis.lignes());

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


        /** Modifie la remise d'une facture impayée n'ayant reçu aucun paiement. */
    public void modifierRemise(User currentUser, int factureId,
                               BigDecimal remise, String motif) throws SQLException {

        requireAccess(currentUser);

        Facture facture = factureDAO.findById(factureId)
                .orElseThrow(() -> new IllegalArgumentException("Facture introuvable."));

        if (facture.getStatut() != StatutFacture.IMPAYEE
                || facture.getMontantPaye().signum() > 0) {
            throw new IllegalArgumentException(
                    "Seule une facture impayée, sans paiement, peut être modifiée.");
        }

        BigDecimal nouvelle = remise == null
                ? BigDecimal.ZERO : remise.setScale(2, RoundingMode.HALF_UP);
        String motifNettoye = motif == null ? "" : motif.trim();

        if (nouvelle.signum() < 0) {
            throw new IllegalArgumentException("La remise ne peut pas être négative.");
        }
        if (nouvelle.signum() > 0 && motifNettoye.isEmpty()) {
            throw new IllegalArgumentException("Précisez le motif de la remise.");
        }
        if (motifNettoye.length() > 255) {
            throw new IllegalArgumentException("Le motif ne doit pas dépasser 255 caractères.");
        }

        BigDecimal brut = facture.getMontantBrut();
        if (nouvelle.compareTo(brut) >= 0) {
            throw new IllegalArgumentException("La remise ne peut pas couvrir tout le montant.");
        }

        BigDecimal plafond = brut.multiply(MAX_REMISE_SECRETAIRE)
                .divide(CENT, 2, RoundingMode.HALF_UP);
        if (nouvelle.compareTo(plafond) > 0 && !"ADMIN".equals(currentUser.getRole())) {
            throw new IllegalArgumentException(
                    "Une remise supérieure à " + MAX_REMISE_SECRETAIRE
                            + "% doit être accordée par un administrateur.");
        }

        factureDAO.updateRemise(factureId, nouvelle,
                nouvelle.signum() == 0 ? null : motifNettoye, brut.subtract(nouvelle));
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