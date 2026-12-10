package ma.ensam.gestioncentre.service;

import ma.ensam.gestioncentre.dao.MatiereDAO;
import ma.ensam.gestioncentre.model.Matiere;
import ma.ensam.gestioncentre.model.User;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class MatiereService {

    private final MatiereDAO matiereDAO;

    public MatiereService() {
        this(new MatiereDAO());
    }

    // Constructeur utilisé par les tests (faux DAO)
    public MatiereService(MatiereDAO matiereDAO) {
        this.matiereDAO = matiereDAO;
    }

    // ------------------------------------------------------------------
    // Lecture (tous les rôles)
    // ------------------------------------------------------------------

    public List<Matiere> findAll() throws SQLException {
        return matiereDAO.findAll();
    }

    public List<Matiere> search(String keyword) throws SQLException {
        return matiereDAO.search(keyword);
    }

    public Optional<Matiere> findById(int id) throws SQLException {
        return matiereDAO.findById(id);
    }

    // ------------------------------------------------------------------
    // Écriture (ADMIN et SECRETAIRE uniquement)
    // ------------------------------------------------------------------

    public int createMatiere(User currentUser, String nom) throws SQLException {

        requireWriteAccess(currentUser);

        checkRequiredFields(nom);
        nom = nom.trim();
        validateFormat(nom);

        if (matiereDAO.existsByNom(nom)) {
            throw new IllegalArgumentException("Cette matière existe déjà.");
        }

        return matiereDAO.insert(new Matiere(nom));
    }

    public void updateMatiere(User currentUser, int matiereId, String nom)
            throws SQLException {

        requireWriteAccess(currentUser);

        checkRequiredFields(nom);
        nom = nom.trim();
        validateFormat(nom);

        if (matiereDAO.findById(matiereId).isEmpty()) {
            throw new IllegalArgumentException("Matière introuvable.");
        }

        if (matiereDAO.existsByNomExcluding(nom, matiereId)) {
            throw new IllegalArgumentException("Une autre matière porte déjà ce nom.");
        }

        matiereDAO.update(new Matiere(matiereId, nom));
    }

    public void deleteMatiere(User currentUser, int matiereId) throws SQLException {

        requireWriteAccess(currentUser);

        if (matiereDAO.findById(matiereId).isEmpty()) {
            throw new IllegalArgumentException("Matière introuvable.");
        }

        if (matiereDAO.hasDependencies(matiereId)) {
            throw new IllegalArgumentException(
                    "Impossible de supprimer cette matière : elle est utilisée par au moins un cours."
            );
        }

        matiereDAO.delete(matiereId);
    }

    // ------------------------------------------------------------------
    // Méthodes privées
    // ------------------------------------------------------------------

    private void requireWriteAccess(User currentUser) {
        if (currentUser == null
                || (!"ADMIN".equals(currentUser.getRole())
                && !"SECRETAIRE".equals(currentUser.getRole()))) {

            throw new IllegalArgumentException(
                    "Vous n'avez pas les droits pour effectuer cette action."
            );
        }
    }

    private void checkRequiredFields(String nom) {
        if (nom == null || nom.isBlank()) {
            throw new IllegalArgumentException("Veuillez saisir le nom de la matière.");
        }
    }

    private void validateFormat(String nom) {
        if (nom.length() > 100) {
            throw new IllegalArgumentException(
                    "Le nom de la matière ne doit pas dépasser 100 caractères."
            );
        }
    }
}