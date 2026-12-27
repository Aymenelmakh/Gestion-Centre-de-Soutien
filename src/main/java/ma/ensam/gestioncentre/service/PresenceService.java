package ma.ensam.gestioncentre.service;

import ma.ensam.gestioncentre.dao.InscriptionDAO;
import ma.ensam.gestioncentre.dao.PresenceDAO;
import ma.ensam.gestioncentre.dao.SeanceDAO;
import ma.ensam.gestioncentre.model.AlerteAbsence;
import ma.ensam.gestioncentre.model.Eleve;
import ma.ensam.gestioncentre.model.Inscription;
import ma.ensam.gestioncentre.model.LignePresence;
import ma.ensam.gestioncentre.model.Seance;
import ma.ensam.gestioncentre.model.StatutPresence;
import ma.ensam.gestioncentre.model.User;
import ma.ensam.gestioncentre.model.Cours;
import ma.ensam.gestioncentre.model.Creneau;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.Set;

public class PresenceService {

    /** À déplacer dans application.properties / AppConfig si l'équipe le souhaite. */
    public static final int SEUIL_ABSENCES_DEFAUT = 3;

    private final SeanceDAO seanceDAO = new SeanceDAO();
    private final PresenceDAO presenceDAO = new PresenceDAO();
    private final InscriptionDAO inscriptionDAO = new InscriptionDAO();
    private final EleveService eleveService = new EleveService();
    private final CoursService coursService = new CoursService();
    private final CreneauService creneauService = new CreneauService();

    /** Génère les séances d'un créneau sur une période. Retourne le nombre de séances créées. */
    public int genererSeances(User user, int creneauId, LocalDate debut, LocalDate fin) throws SQLException {
        verifierAdminOuSecretaire(user);
        if (debut == null || fin == null || fin.isBefore(debut)) {
            throw new IllegalArgumentException("Période invalide.");
        }
        if (debut.plusDays(366).isBefore(fin)) {
            throw new IllegalArgumentException("La période ne peut pas dépasser un an.");
        }
        int jour = creneauService.trouverCreneauParId(creneauId)
            .orElseThrow(() -> new IllegalArgumentException("Créneau introuvable."))
            .getJourSemaine();
        int crees = 0;
        for (LocalDate d = debut; !d.isAfter(fin); d = d.plusDays(1)) {
            if (d.getDayOfWeek().getValue() == jour && seanceDAO.creerSiAbsente(creneauId, d)) {
                crees++;
            }
        }
        return crees;
    }

    /** Génère les séances de tous les créneaux d'un cours sur une période. */
    public int genererSeancesCours(User user, int coursId, LocalDate debut, LocalDate fin) throws SQLException {
        verifierAdminOuSecretaire(user);
        List<Integer> creneaux = new ArrayList<>();
        for (Creneau c : creneauService.listerCreneaux()) {
            if (c.getCoursId() == coursId) {
                creneaux.add(c.getId());
            }
        }
        if (creneaux.isEmpty()) {
            throw new IllegalArgumentException(
                    "Ce cours n'a aucun créneau : planifiez-le d'abord (salles et planning).");
        }
        int total = 0;
        for (int creneauId : creneaux) {
            total += genererSeances(user, creneauId, debut, fin);
        }
        return total;
    }

    public List<Seance> listerSeances(User user, int coursId) throws SQLException {
        verifierAccesCours(user, coursId);
        return seanceDAO.findByCours(coursId);
    }

    /** Feuille de présence : un élève inscrit par ligne, statut null s'il n'est pas encore saisi. */
    public List<LignePresence> listerFeuille(User user, int seanceId) throws SQLException {
        int coursId = verifierAccesSeance(user, seanceId);
        Map<Integer, StatutPresence> saisies = presenceDAO.findBySeance(seanceId);
        List<LignePresence> lignes = new ArrayList<>();
        for (Inscription i : inscriptionDAO.findByCours(coursId, true)) {
            lignes.add(new LignePresence(chargerEleve(i.getEleveId()), saisies.get(i.getEleveId())));
        }
        return lignes;
    }

    public void saisirPresences(User user, int seanceId, Map<Integer, StatutPresence> presences) throws SQLException {
        int coursId = verifierAccesSeance(user, seanceId);
        Seance seance = seanceDAO.findById(seanceId);
        if (seance.getDate().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Impossible de saisir les présences d'une séance à venir.");
        }
        if (presences == null || presences.isEmpty()) {
            throw new IllegalArgumentException("Aucune présence à enregistrer.");
        }
        Set<Integer> inscrits = new HashSet<>();
        for (Inscription i : inscriptionDAO.findByCours(coursId, true)) {
            inscrits.add(i.getEleveId());
        }
        for (Map.Entry<Integer, StatutPresence> e : presences.entrySet()) {
            if (e.getValue() == null) {
                throw new IllegalArgumentException("Statut manquant pour l'élève " + e.getKey() + ".");
            }
            if (!inscrits.contains(e.getKey())) {
                throw new IllegalArgumentException("L'élève " + e.getKey() + " n'est pas inscrit à ce cours.");
            }
        }
        presenceDAO.saveAll(seanceId, presences);
    }

    /**
     * Taux d'assiduité en % : (présents + retards) / séances saisies, hors absences excusées.
     * Vide s'il n'y a encore aucune séance saisie. Utilisable par la partie 7.
     */
    public OptionalDouble tauxAssiduite(int eleveId, int coursId) throws SQLException {
        Map<StatutPresence, Integer> m = presenceDAO.compterParStatut(eleveId, coursId);
        int total = m.values().stream().mapToInt(Integer::intValue).sum()
                - m.getOrDefault(StatutPresence.EXCUSE, 0);
        if (total == 0) {
            return OptionalDouble.empty();
        }
        int presents = m.getOrDefault(StatutPresence.PRESENT, 0) + m.getOrDefault(StatutPresence.RETARD, 0);
        return OptionalDouble.of(100.0 * presents / total);
    }

    public List<AlerteAbsence> alertes() throws SQLException {
        return alertes(SEUIL_ABSENCES_DEFAUT);
    }

    public List<AlerteAbsence> alertes(int seuil) throws SQLException {
        if (seuil < 1) {
            throw new IllegalArgumentException("Le seuil doit être d'au moins 1.");
        }
        return presenceDAO.findAlertes(seuil);
    }

    // ---------- droits ----------

    private void verifierAdminOuSecretaire(User user) {
        if (!estAdminOuSecretaire(user)) {
            throw new IllegalArgumentException("Droits insuffisants.");
        }
    }

    private boolean estAdminOuSecretaire(User user) {
        return user != null && ("ADMIN".equals(user.getRole()) || "SECRETAIRE".equals(user.getRole()));
    }

    /** ADMIN/SECRETAIRE : tous les cours ; ENSEIGNANT : uniquement les siens. */
    private void verifierAccesCours(User user, int coursId) throws SQLException {
        if (estAdminOuSecretaire(user)) {
            return;
        }
        if (user != null && "ENSEIGNANT".equals(user.getRole())) {
            Integer monId = user.getEnseignantId();
            Integer enseignantDuCours = coursService.findById(coursId)
                .map(Cours::getEnseignantId).orElse(null);
            if (monId != null && monId.equals(enseignantDuCours)) {
                return;
            }
        }
        throw new IllegalArgumentException("Vous n'avez pas accès à ce cours.");
    }

    private int verifierAccesSeance(User user, int seanceId) throws SQLException {
        Integer coursId = seanceDAO.findCoursIdBySeance(seanceId);
        if (coursId == null) {
            throw new IllegalArgumentException("Séance introuvable.");
        }
        verifierAccesCours(user, coursId);
        return coursId;
    }

    /** Seul point de contact avec la partie 2 : à adapter si EleveService.findById change de signature. */
    private Eleve chargerEleve(int eleveId) throws SQLException {
        return eleveService.findById(eleveId)
            .orElseThrow(() -> new IllegalArgumentException("Élève introuvable : " + eleveId));
    }
}
