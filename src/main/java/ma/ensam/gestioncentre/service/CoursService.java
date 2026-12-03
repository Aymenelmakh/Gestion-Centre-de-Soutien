package ma.ensam.gestioncentre.service;

import ma.ensam.gestioncentre.dao.CoursDAO;
import ma.ensam.gestioncentre.dao.EnseignantDAO;
import ma.ensam.gestioncentre.dao.MatiereDAO;
import ma.ensam.gestioncentre.model.Cours;
import ma.ensam.gestioncentre.model.User;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class CoursService {

    private final CoursDAO coursDAO;
    private final EnseignantDAO enseignantDAO;
    private final MatiereDAO matiereDAO;

    public CoursService() {
        this(new CoursDAO(), new EnseignantDAO(), new MatiereDAO());
    }

    // Constructeur utilisé par les tests (faux DAO)
    public CoursService(CoursDAO coursDAO, EnseignantDAO enseignantDAO,
                        MatiereDAO matiereDAO) {
        this.coursDAO = coursDAO;
        this.enseignantDAO = enseignantDAO;
        this.matiereDAO = matiereDAO;
    }

    // ------------------------------------------------------------------
    // Lecture (tous les rôles)
    // ------------------------------------------------------------------

    public List<Cours> findAll() throws SQLException {
        return coursDAO.findAll();
    }

    public List<Cours> search(String keyword, int matiereId, int enseignantId)
            throws SQLException {
        return coursDAO.search(keyword, matiereId, enseignantId);
    }

    public Optional<Cours> findById(int id) throws SQLException {
        return coursDAO.findById(id);
    }

    // ------------------------------------------------------------------
    // Écriture (ADMIN et SECRETAIRE uniquement)
    // ------------------------------------------------------------------

    public int createCours(User currentUser, String intitule, int matiereId,
                           int enseignantId, int capaciteMax, BigDecimal tarif)
            throws SQLException {

        requireWriteAccess(currentUser);

        // 1. Champs obligatoires
        checkRequiredFields(intitule, tarif);

        // 2. Normalisation
        intitule = intitule.trim();
        tarif = tarif.setScale(2, RoundingMode.HALF_UP);

        // 3. Format et valeurs
        validateFormat(intitule, capaciteMax, tarif);

        // 4. Références et cohérence enseignant / matière
        checkReferences(matiereId, enseignantId);

        // 5. Doublon
        if (coursDAO.existsByIntituleAndEnseignant(intitule, enseignantId)) {
            throw new IllegalArgumentException(
                    "Ce cours existe déjà pour cet enseignant (même intitulé)."
            );
        }

        // 6. Enregistrement
        return coursDAO.insert(
                new Cours(intitule, matiereId, enseignantId, capaciteMax, tarif)
        );
    }

    public void updateCours(User currentUser, int coursId, String intitule,
                            int matiereId, int enseignantId, int capaciteMax,
                            BigDecimal tarif) throws SQLException {

        requireWriteAccess(currentUser);

        checkRequiredFields(intitule, tarif);

        intitule = intitule.trim();
        tarif = tarif.setScale(2, RoundingMode.HALF_UP);

        validateFormat(intitule, capaciteMax, tarif);

        if (coursDAO.findById(coursId).isEmpty()) {
            throw new IllegalArgumentException("Cours introuvable.");
        }

        checkReferences(matiereId, enseignantId);

        if (coursDAO.existsByIntituleAndEnseignantExcluding(intitule, enseignantId, coursId)) {
            throw new IllegalArgumentException(
                    "Un autre cours existe déjà pour cet enseignant avec le même intitulé."
            );
        }

        coursDAO.update(
                new Cours(coursId, intitule, matiereId, enseignantId, capaciteMax, tarif)
        );
    }

    public void deleteCours(User currentUser, int coursId) throws SQLException {

        requireWriteAccess(currentUser);

        if (coursDAO.findById(coursId).isEmpty()) {
            throw new IllegalArgumentException("Cours introuvable.");
        }

        if (coursDAO.hasDependencies(coursId)) {
            throw new IllegalArgumentException(
                    "Impossible de supprimer ce cours : il a des créneaux, "
                            + "des inscriptions ou des lignes de facture."
            );
        }

        coursDAO.delete(coursId);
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

    private void checkRequiredFields(String intitule, BigDecimal tarif) {
        if (intitule == null || intitule.isBlank() || tarif == null) {
            throw new IllegalArgumentException("Veuillez remplir tous les champs.");
        }
    }

    private void validateFormat(String intitule, int capaciteMax, BigDecimal tarif) {

        if (intitule.length() > 150) {
            throw new IllegalArgumentException(
                    "L'intitulé ne doit pas dépasser 150 caractères."
            );
        }

        if (capaciteMax <= 0) {
            throw new IllegalArgumentException(
                    "La capacité maximale doit être supérieure à 0."
            );
        }

        if (tarif.signum() < 0) {
            throw new IllegalArgumentException("Le tarif ne peut pas être négatif.");
        }
    }

    private void checkReferences(int matiereId, int enseignantId) throws SQLException {

        if (matiereDAO.findById(matiereId).isEmpty()) {
            throw new IllegalArgumentException("Matière introuvable.");
        }

        if (enseignantDAO.findById(enseignantId).isEmpty()) {
            throw new IllegalArgumentException("Enseignant introuvable.");
        }

        if (!enseignantDAO.teachesMatiere(enseignantId, matiereId)) {
            throw new IllegalArgumentException(
                    "Cet enseignant n'enseigne pas la matière choisie."
            );
        }
    }
}