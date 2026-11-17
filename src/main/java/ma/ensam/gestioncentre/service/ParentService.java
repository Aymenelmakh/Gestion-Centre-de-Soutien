package ma.ensam.gestioncentre.service;

import ma.ensam.gestioncentre.dao.ParentDAO;
import ma.ensam.gestioncentre.model.Parent;
import ma.ensam.gestioncentre.model.ParentLien;
import ma.ensam.gestioncentre.model.User;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class ParentService {

    private static final String NAME_PATTERN = "^[\\p{L}][\\p{L} '\\-]*$";

    // Numéro marocain : 0612345678 ou +212612345678
    private static final String PHONE_PATTERN = "^(\\+212|0)[5-7]\\d{8}$";

    private final ParentDAO parentDAO;

    public ParentService() {
        this(new ParentDAO());
    }

    // Constructeur utilisé par les tests (faux DAO)
    public ParentService(ParentDAO parentDAO) {
        this.parentDAO = parentDAO;
    }

    // ------------------------------------------------------------------
    // Lecture (tous les rôles)
    // ------------------------------------------------------------------

    public List<Parent> findAll() throws SQLException {
        return parentDAO.findAll();
    }

    public List<Parent> search(String keyword) throws SQLException {
        return parentDAO.search(keyword);
    }

    public Optional<Parent> findById(int id) throws SQLException {
        return parentDAO.findById(id);
    }

    public List<ParentLien> findByEleve(int eleveId) throws SQLException {
        return parentDAO.findByEleveId(eleveId);
    }

    // ------------------------------------------------------------------
    // Écriture (ADMIN et SECRETAIRE uniquement)
    // ------------------------------------------------------------------

    public int createParent(User currentUser, String nom,
                            String telephone) throws SQLException {

        requireWriteAccess(currentUser);

        checkRequiredFields(nom, telephone);

        nom = nom.trim();
        telephone = normalizePhone(telephone);

        validateFormat(nom, telephone);

        if (parentDAO.existsByTelephone(telephone)) {
            throw new IllegalArgumentException(
                    "Un parent avec ce numéro de téléphone existe déjà."
            );
        }

        return parentDAO.insert(new Parent(nom, telephone));
    }

    public void updateParent(User currentUser, int parentId, String nom,
                             String telephone) throws SQLException {

        requireWriteAccess(currentUser);

        checkRequiredFields(nom, telephone);

        nom = nom.trim();
        telephone = normalizePhone(telephone);

        validateFormat(nom, telephone);

        if (parentDAO.findById(parentId).isEmpty()) {
            throw new IllegalArgumentException("Parent introuvable.");
        }

        if (parentDAO.existsByTelephoneExcluding(telephone, parentId)) {
            throw new IllegalArgumentException(
                    "Un autre parent utilise déjà ce numéro de téléphone."
            );
        }

        parentDAO.update(new Parent(parentId, nom, telephone));
    }

    public void deleteParent(User currentUser, int parentId) throws SQLException {

        requireWriteAccess(currentUser);

        if (parentDAO.findById(parentId).isEmpty()) {
            throw new IllegalArgumentException("Parent introuvable.");
        }

        // Les liens avec les élèves sont supprimés en cascade par la base.
        parentDAO.delete(parentId);
    }

    // ------------------------------------------------------------------
    // Liaison élève - parent
    // ------------------------------------------------------------------

    public void linkParent(User currentUser, int eleveId, int parentId,
                           boolean payeur) throws SQLException {

        requireWriteAccess(currentUser);

        if (parentDAO.isLinked(eleveId, parentId)) {
            throw new IllegalArgumentException(
                    "Ce parent est déjà lié à cet élève."
            );
        }

        // Un seul payeur par élève
        if (payeur) {
            parentDAO.clearPayeurs(eleveId);
        }

        parentDAO.linkToEleve(eleveId, parentId, payeur);
    }

    public void unlinkParent(User currentUser, int eleveId,
                             int parentId) throws SQLException {

        requireWriteAccess(currentUser);

        if (!parentDAO.isLinked(eleveId, parentId)) {
            throw new IllegalArgumentException(
                    "Ce parent n'est pas lié à cet élève."
            );
        }

        parentDAO.unlink(eleveId, parentId);
    }

    /** Désigne ce parent comme payeur de l'élève (les autres perdent ce statut). */
    public void definePayeur(User currentUser, int eleveId,
                             int parentId) throws SQLException {

        requireWriteAccess(currentUser);

        if (!parentDAO.isLinked(eleveId, parentId)) {
            throw new IllegalArgumentException(
                    "Ce parent n'est pas lié à cet élève."
            );
        }

        parentDAO.clearPayeurs(eleveId);
        parentDAO.setPayeur(eleveId, parentId, true);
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

    private void checkRequiredFields(String nom, String telephone) {
        if (nom == null || nom.isBlank()
                || telephone == null || telephone.isBlank()) {

            throw new IllegalArgumentException(
                    "Veuillez remplir tous les champs."
            );
        }
    }

    private String normalizePhone(String telephone) {
        return telephone.trim().replaceAll("[\\s.\\-]", "");
    }

    private void validateFormat(String nom, String telephone) {

        if (nom.length() > 100) {
            throw new IllegalArgumentException(
                    "Le nom ne doit pas dépasser 100 caractères."
            );
        }

        if (!nom.matches(NAME_PATTERN)) {
            throw new IllegalArgumentException(
                    "Le nom ne doit contenir que des lettres, espaces, "
                            + "apostrophes ou tirets."
            );
        }

        if (!telephone.matches(PHONE_PATTERN)) {
            throw new IllegalArgumentException(
                    "Numéro de téléphone invalide (ex : 0612345678 ou +212612345678)."
            );
        }
    }
}
