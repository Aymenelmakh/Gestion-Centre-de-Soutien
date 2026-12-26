package ma.ensam.gestioncentre.service;

import ma.ensam.gestioncentre.dao.CoursDAO;
import ma.ensam.gestioncentre.dao.CreneauDAO;
import ma.ensam.gestioncentre.dao.SalleDAO;
import ma.ensam.gestioncentre.model.Cours;
import ma.ensam.gestioncentre.model.Creneau;
import ma.ensam.gestioncentre.model.User;

import java.sql.SQLException;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public class CreneauService {

    private final CreneauDAO creneauDAO;
    private final CoursDAO coursDAO;
    private final SalleDAO salleDAO;

    public CreneauService() {
        this(new CreneauDAO(), new CoursDAO(), new SalleDAO());
    }

    public CreneauService(CreneauDAO creneauDAO, CoursDAO coursDAO, SalleDAO salleDAO) {
        this.creneauDAO = creneauDAO;
        this.coursDAO = coursDAO;
        this.salleDAO = salleDAO;
    }

    public List<Creneau> listerCreneaux() throws SQLException {
        return creneauDAO.findAll();
    }

    public Optional<Creneau> trouverCreneauParId(int id) throws SQLException {
        if (id <= 0) {
            throw new IllegalArgumentException("L'identifiant du créneau doit être positif.");
        }
        return creneauDAO.findById(id);
    }

    public Creneau ajouterCreneau(User currentUser, int coursId, int salleId, int jourSemaine,
                                  LocalTime heureDebut, LocalTime heureFin) throws SQLException {
        requireWriteAccess(currentUser);
        validerDonneesCreneau(coursId, salleId, jourSemaine, heureDebut, heureFin);

        Cours cours = verifierReferences(coursId, salleId);
        verifierConflits(salleId, cours.getEnseignantId(), jourSemaine, heureDebut, heureFin, null);

        Creneau creneau = new Creneau(coursId, salleId, jourSemaine, heureDebut, heureFin);
        return creneauDAO.create(creneau);
    }

    public boolean modifierCreneau(User currentUser, Creneau creneau) throws SQLException {
        requireWriteAccess(currentUser);
        if (creneau == null || creneau.getId() <= 0) {
            throw new IllegalArgumentException("Le créneau à modifier est invalide.");
        }
        validerDonneesCreneau(
                creneau.getCoursId(),
                creneau.getSalleId(),
                creneau.getJourSemaine(),
                creneau.getHeureDebut(),
                creneau.getHeureFin()
        );

        Creneau existant = creneauDAO.findById(creneau.getId())
                .orElseThrow(() -> new IllegalArgumentException("Créneau introuvable."));

        if (existant.getJourSemaine() != creneau.getJourSemaine()
                && creneauDAO.hasSeances(creneau.getId())) {
            throw new IllegalStateException(
                    "Impossible de modifier le jour : des séances existent déjà pour ce créneau."
            );
        }

        Cours cours = verifierReferences(creneau.getCoursId(), creneau.getSalleId());
        verifierConflits(
                creneau.getSalleId(),
                cours.getEnseignantId(),
                creneau.getJourSemaine(),
                creneau.getHeureDebut(),
                creneau.getHeureFin(),
                creneau.getId()
        );

        return creneauDAO.update(creneau);
    }

    public boolean supprimerCreneau(User currentUser, int id) throws SQLException {
        requireWriteAccess(currentUser);
        if (id <= 0) {
            throw new IllegalArgumentException("L'identifiant du créneau doit être positif.");
        }
        if (creneauDAO.findById(id).isEmpty()) {
            throw new IllegalArgumentException("Créneau introuvable.");
        }
        if (creneauDAO.hasSeances(id)) {
            throw new IllegalStateException(
                    "Impossible de supprimer : des séances existent déjà pour ce créneau."
            );
        }
        return creneauDAO.deleteById(id);
    }

    private void requireWriteAccess(User currentUser) {
        if (currentUser == null
                || (!"ADMIN".equals(currentUser.getRole())
                && !"SECRETAIRE".equals(currentUser.getRole()))) {
            throw new IllegalArgumentException("Droits insuffisants.");
        }
    }

    private void validerDonneesCreneau(int coursId, int salleId, int jourSemaine,
                                       LocalTime heureDebut, LocalTime heureFin) {
        if (coursId <= 0) {
            throw new IllegalArgumentException("Veuillez sélectionner un cours valide.");
        }
        if (salleId <= 0) {
            throw new IllegalArgumentException("Veuillez sélectionner une salle valide.");
        }
        if (jourSemaine < 1 || jourSemaine > 7) {
            throw new IllegalArgumentException("Le jour de la semaine doit être compris entre 1 (lundi) et 7 (dimanche).");
        }
        if (heureDebut == null || heureFin == null) {
            throw new IllegalArgumentException("Les heures de début et de fin sont obligatoires.");
        }
        if (!heureFin.isAfter(heureDebut)) {
            throw new IllegalArgumentException("L'heure de fin doit être postérieure à l'heure de début.");
        }
    }

    private Cours verifierReferences(int coursId, int salleId) throws SQLException {
        Cours cours = coursDAO.findById(coursId)
                .orElseThrow(() -> new IllegalArgumentException("Cours introuvable."));
        if (salleDAO.findById(salleId).isEmpty()) {
            throw new IllegalArgumentException("Salle introuvable.");
        }
        return cours;
    }

    private void verifierConflits(int salleId, int enseignantId, int jourSemaine,
                                  LocalTime heureDebut, LocalTime heureFin,
                                  Integer excludeCreneauId) throws SQLException {
        if (creneauDAO.existsSalleConflict(salleId, jourSemaine, heureDebut, heureFin, excludeCreneauId)) {
            throw new IllegalStateException(
                    "Conflit : cette salle est déjà réservée sur des horaires qui se chevauchent."
            );
        }
        if (creneauDAO.existsEnseignantConflict(enseignantId, jourSemaine, heureDebut, heureFin, excludeCreneauId)) {
            throw new IllegalStateException(
                    "Conflit : cet enseignant a déjà un cours sur des horaires qui se chevauchent."
            );
        }
    }
}
