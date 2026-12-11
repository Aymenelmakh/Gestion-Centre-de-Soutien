package ma.ensam.gestioncentre.service;

import ma.ensam.gestioncentre.dao.SeanceDAO;
import ma.ensam.gestioncentre.model.Seance;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class SeanceService {

    private final SeanceDAO seanceDAO;

    public SeanceService() {
        this.seanceDAO = new SeanceDAO();
    }

    public SeanceService(SeanceDAO seanceDAO) {
        this.seanceDAO = seanceDAO;
    }

    public Seance planifierSeance(int creneauId, LocalDate dateSeance) throws SQLException {
        validerSeance(creneauId, dateSeance);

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

    public boolean modifierSeance(Seance seance) throws SQLException {
        if (seance == null || seance.getId() <= 0) {
            throw new IllegalArgumentException("La séance à modifier est invalide.");
        }
        validerSeance(seance.getCreneauId(), seance.getDateSeance());

        if (seanceDAO.existsConflict(seance.getCreneauId(), seance.getDateSeance(), seance.getId())) {
            throw new IllegalStateException("Conflit : une séance existe déjà pour ce créneau à cette date.");
        }

        return seanceDAO.update(seance);
    }

    public boolean supprimerSeance(int id) throws SQLException {
        if (id <= 0) {
            throw new IllegalArgumentException("L'identifiant de la séance doit être positif.");
        }
        return seanceDAO.deleteById(id);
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