package ma.ensam.gestioncentre.service;

import ma.ensam.gestioncentre.dao.InscriptionDAO;
import ma.ensam.gestioncentre.model.CoursOption;
import ma.ensam.gestioncentre.model.Eleve;
import ma.ensam.gestioncentre.model.Inscription;
import ma.ensam.gestioncentre.model.LigneInscription;
import ma.ensam.gestioncentre.model.StatutInscription;
import ma.ensam.gestioncentre.model.User;
import ma.ensam.gestioncentre.model.Cours;
import java.util.Comparator;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class InscriptionService {

    private final InscriptionDAO inscriptionDAO = new InscriptionDAO();
    private final EleveService eleveService = new EleveService();
    private final CoursService coursService = new CoursService();

    /** ADMIN et SECRETAIRE : écriture ; ENSEIGNANT : consultation (vérifié ici, pas seulement dans l'UI). */
    public void inscrire(User user, int eleveId, int coursId) throws SQLException {
        verifierEcriture(user);
        if (eleveService.findById(eleveId).isEmpty()) {
            throw new IllegalArgumentException("Élève introuvable.");
        }
        switch (inscriptionDAO.inscrireSiPlaceDisponible(eleveId, coursId)) {
            case COURS_INTROUVABLE -> throw new IllegalArgumentException("Cours introuvable.");
            case DEJA_INSCRIT -> throw new IllegalArgumentException("Cet élève est déjà inscrit à ce cours.");
            case COMPLET -> throw new IllegalArgumentException("Ce cours est complet.");
            case CREEE, REACTIVEE -> { /* succès */ }
        }
    }

    public void annuler(User user, int inscriptionId) throws SQLException {
        verifierEcriture(user);
        Inscription inscription = inscriptionDAO.findById(inscriptionId);
        if (inscription == null) {
            throw new IllegalArgumentException("Inscription introuvable.");
        }
        if (inscription.getStatut() == StatutInscription.ANNULEE) {
            throw new IllegalArgumentException("Cette inscription est déjà annulée.");
        }
        inscriptionDAO.annuler(inscriptionId);
    }

    public List<Inscription> listerParCours(int coursId) throws SQLException {
        return inscriptionDAO.findByCours(coursId, true);
    }

    public List<Inscription> listerParEleve(int eleveId) throws SQLException {
        return inscriptionDAO.findByEleve(eleveId, true);
    }

    /** Places restantes (jamais négatif). Utilisable par les parties 6 et 7. */
    public int placesRestantes(int coursId) throws SQLException {
        return Math.max(0, capaciteMax(coursId) - inscriptionDAO.countActives(coursId));
    }

    /** Cours visibles : tous pour ADMIN/SECRETAIRE, uniquement les siens pour un ENSEIGNANT. */
    public List<CoursOption> listerCoursAccessibles(User user) throws SQLException {
        if (user == null) {
             return List.of();
        }
        boolean toutVoir = "ADMIN".equals(user.getRole()) || "SECRETAIRE".equals(user.getRole());
        boolean enseignant = "ENSEIGNANT".equals(user.getRole());
        Integer enseignantId = user.getEnseignantId();

        List<CoursOption> options = new ArrayList<>();
        for (Cours c : coursService.findAll()) {
            boolean sien = enseignant && enseignantId != null && enseignantId.equals(c.getEnseignantId());
            if (toutVoir || sien) {
                options.add(new CoursOption(c.getId(), c.getIntitule()));
            }
        }
        options.sort(Comparator.comparing(CoursOption::intitule, String.CASE_INSENSITIVE_ORDER));
        return options;
    }

    public int capaciteMax(int coursId) throws SQLException {
        return coursService.findById(coursId)
                .orElseThrow(() -> new IllegalArgumentException("Cours introuvable."))
                .getCapaciteMax();
    }

    public List<LigneInscription> listerLignesParCours(int coursId) throws SQLException {
        List<LigneInscription> lignes = new ArrayList<>();
        for (Inscription i : inscriptionDAO.findByCours(coursId, true)) {
            Eleve eleve = eleveService.findById(i.getEleveId())
                 .orElseThrow(() -> new IllegalArgumentException("Élève introuvable : " + i.getEleveId()));
            lignes.add(new LigneInscription(i, eleve));
        }
        return lignes;
    }

    private void verifierEcriture(User user) {
        if (user == null || !("ADMIN".equals(user.getRole()) || "SECRETAIRE".equals(user.getRole()))) {
            throw new IllegalArgumentException("Droits insuffisants pour gérer les inscriptions.");
        }
    }
}
