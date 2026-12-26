package ma.ensam.gestioncentre.service;

import ma.ensam.gestioncentre.dao.PresenceDAO;
import ma.ensam.gestioncentre.dao.SeanceDAO;
import ma.ensam.gestioncentre.model.Creneau;
import ma.ensam.gestioncentre.model.Seance;
import ma.ensam.gestioncentre.model.User;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class SeanceService {

    private final SeanceDAO seanceDAO;
    private final PresenceDAO presenceDAO;

    public SeanceService() {
        this(new SeanceDAO(), new PresenceDAO());
    }

    public SeanceService(SeanceDAO seanceDAO) {
        this(seanceDAO, new PresenceDAO());
    }

    public SeanceService(SeanceDAO seanceDAO, PresenceDAO presenceDAO) {
        this.seanceDAO = seanceDAO;
        this.presenceDAO = presenceDAO;
    }

    public Seance planifierSeance(User currentUser, int creneauId, LocalDate dateSeance) throws SQLException {
        requireWriteAccess(currentUser);
        validerSeance(creneauId, dateSeance);
        verifierJourDuCreneau(creneauId, dateSeance);

        if (seanceDAO.existsConflict(creneauId, dateSeance, null)) {
            throw new IllegalStateException("Conflit : une séance existe déjà pour ce créneau à cette date.");
        }

        Seance seance = new Seance(creneauId, dateSeance);
        return seanceDAO.create(seance);
    }

    public List<Seance> listerSeances() throws SQLException {
        return seanceDAO.findAll();
    }

    public Optional<Seance> trouverSeanceParId(int id) throws SQLException {
        if (id <= 0) {
            throw new IllegalArgumentException("L'identifiant de la séance doit être positif.");
        }
        return Optional.ofNullable(seanceDAO.findById(id));
    }

    public boolean modifierSeance(User currentUser, Seance seance) throws SQLException {
        requireWriteAccess(currentUser);
        if (seance == null || seance.getId() <= 0) {
            throw new IllegalArgumentException("La séance à modifier est invalide.");
        }
        validerSeance(seance.getCreneauId(), seance.getDateSeance());

        Seance existante = seanceDAO.findById(seance.getId());
        if (existante == null) {
            throw new IllegalArgumentException("Séance introuvable.");
        }

        boolean creneauModifie = existante.getCreneauId() != seance.getCreneauId();
        boolean dateModifiee = !Objects.equals(existante.getDateSeance(), seance.getDateSeance());
        if ((creneauModifie || dateModifiee) && presenceDAO.countBySeance(seance.getId()) > 0) {
            throw new IllegalStateException(
                    "Impossible de modifier : des présences ont été saisies pour cette séance."
            );
        }

        verifierJourDuCreneau(seance.getCreneauId(), seance.getDateSeance());

        if (seanceDAO.existsConflict(seance.getCreneauId(), seance.getDateSeance(), seance.getId())) {
            throw new IllegalStateException("Conflit : une séance existe déjà pour ce créneau à cette date.");
        }

        return seanceDAO.update(seance);
    }

    public boolean supprimerSeance(User currentUser, int id) throws SQLException {
        requireWriteAccess(currentUser);
        if (id <= 0) {
            throw new IllegalArgumentException("L'identifiant de la séance doit être positif.");
        }
        if (presenceDAO.countBySeance(id) > 0) {
            throw new IllegalStateException(
                    "Impossible de supprimer : des présences ont été saisies pour cette séance."
            );
        }
        return seanceDAO.deleteById(id);
    }

    private void requireWriteAccess(User currentUser) {
        if (currentUser == null
                || (!"ADMIN".equals(currentUser.getRole())
                && !"SECRETAIRE".equals(currentUser.getRole()))) {
            throw new IllegalArgumentException("Droits insuffisants.");
        }
    }

    private void verifierJourDuCreneau(int creneauId, LocalDate dateSeance) throws SQLException {
        Integer jourCreneau = seanceDAO.findJourSemaine(creneauId);
        if (jourCreneau == null) {
            throw new IllegalArgumentException("Créneau introuvable.");
        }
        int jourDate = dateSeance.getDayOfWeek().getValue();
        if (jourDate != jourCreneau) {
            throw new IllegalArgumentException(
                    "La date choisie (" + Creneau.nomJour(jourDate)
                            + ") ne correspond pas au jour du créneau ("
                            + Creneau.nomJour(jourCreneau) + ")."
            );
        }
    }

    private void validerSeance(int creneauId, LocalDate dateSeance) {
        if (creneauId <= 0) {
            throw new IllegalArgumentException("L'identifiant du créneau est invalide.");
        }
        if (dateSeance == null) {
            throw new IllegalArgumentException("La date de la séance est obligatoire.");
        }
    }
}
