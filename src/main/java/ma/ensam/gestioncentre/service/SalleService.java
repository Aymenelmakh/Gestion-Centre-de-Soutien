package ma.ensam.gestioncentre.service;

import ma.ensam.gestioncentre.dao.SalleDAO;
import ma.ensam.gestioncentre.model.Salle;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class SalleService {

    private final SalleDAO salleDAO;

    public SalleService() {
        this.salleDAO = new SalleDAO();
    }

    public SalleService(SalleDAO salleDAO) {
        this.salleDAO = salleDAO;
    }

    public Salle ajouterSalle(String nom, int capacite) throws SQLException {
        validerDonneesSalle(nom, capacite);
        Salle salle = new Salle(nom.trim(), capacite);
        return salleDAO.create(salle);
    }

    public List<Salle> listerSalles() throws SQLException {
        return salleDAO.findAll();
    }

    public Optional<Salle> trouverSalleParId(int id) throws SQLException {
        if (id <= 0) {
            throw new IllegalArgumentException("L'identifiant de la salle doit être positif.");
        }
        return salleDAO.findById(id);
    }

    public boolean modifierSalle(Salle salle) throws SQLException {
        if (salle == null || salle.getId() <= 0) {
            throw new IllegalArgumentException("La salle à modifier est invalide.");
        }
        validerDonneesSalle(salle.getNom(), salle.getCapacite());
        salle.setNom(salle.getNom().trim());
        return salleDAO.update(salle);
    }

    public boolean supprimerSalle(int id) throws SQLException {
        if (id <= 0) {
            throw new IllegalArgumentException("L'identifiant de la salle doit être positif.");
        }
        return salleDAO.deleteById(id);
    }

    private void validerDonneesSalle(String nom, int capacite) {
        if (nom == null || nom.trim().isEmpty()) {
            throw new IllegalArgumentException("Le nom de la salle est obligatoire.");
        }
        if (nom.trim().length() > 100) {
            throw new IllegalArgumentException("Le nom de la salle ne doit pas dépasser 100 caractères.");
        }
        if (capacite <= 0) {
            throw new IllegalArgumentException("La capacité de la salle doit être supérieure à 0.");
        }
    }
}
