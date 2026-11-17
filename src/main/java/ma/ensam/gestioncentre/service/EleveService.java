package ma.ensam.gestioncentre.service;

import ma.ensam.gestioncentre.dao.EleveDAO;
import ma.ensam.gestioncentre.model.Eleve;
import ma.ensam.gestioncentre.model.User;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class EleveService {

    private static final String NAME_PATTERN = "^[\\p{L}][\\p{L} '\\-]*$";

    private final EleveDAO eleveDAO;

    public EleveService() {
        this(new EleveDAO());
    }

    // Constructeur utilisé par les tests (faux DAO)
    public EleveService(EleveDAO eleveDAO) {
        this.eleveDAO = eleveDAO;
    }

    // ------------------------------------------------------------------
    // Lecture (tous les rôles)
    // ------------------------------------------------------------------

    public List<Eleve> findAll() throws SQLException {
        return eleveDAO.findAll();
    }

    public List<Eleve> search(String keyword, String niveau) throws SQLException {
        return eleveDAO.search(keyword, niveau);
    }

    public Optional<Eleve> findById(int id) throws SQLException {
        return eleveDAO.findById(id);
    }

    public List<String> findNiveaux() throws SQLException {
        return eleveDAO.findDistinctNiveaux();
    }

    public List<Eleve> findByParent(int parentId) throws SQLException {
        return eleveDAO.findByParentId(parentId);
    }

    // ------------------------------------------------------------------
    // Écriture (ADMIN et SECRETAIRE uniquement)
    // ------------------------------------------------------------------

    public int createEleve(User currentUser, String nom, String prenom,
                           String niveau) throws SQLException {

        requireWriteAccess(currentUser);

        // 1. Champs obligatoires
        checkRequiredFields(nom, prenom, niveau);

        // 2. Normalisation
        nom = nom.trim();
        prenom = prenom.trim();
        niveau = niveau.trim();

        // 3. Format et longueur
        validateFormat(nom, prenom, niveau);

        // 4. Doublon
        if (eleveDAO.existsByNomPrenomNiveau(nom, prenom, niveau)) {
            throw new IllegalArgumentException(
                    "Cet élève existe déjà (même nom, prénom et niveau)."
            );
        }

        // 5. Enregistrement
        return eleveDAO.insert(new Eleve(nom, prenom, niveau));
    }

    public void updateEleve(User currentUser, int eleveId, String nom,
                            String prenom, String niveau) throws SQLException {

        requireWriteAccess(currentUser);

        checkRequiredFields(nom, prenom, niveau);

        nom = nom.trim();
        prenom = prenom.trim();
        niveau = niveau.trim();

        validateFormat(nom, prenom, niveau);

        if (eleveDAO.findById(eleveId).isEmpty()) {
            throw new IllegalArgumentException("Élève introuvable.");
        }

        if (eleveDAO.existsByNomPrenomNiveauExcluding(nom, prenom, niveau, eleveId)) {
            throw new IllegalArgumentException(
                    "Un autre élève existe déjà avec le même nom, prénom et niveau."
            );
        }

        eleveDAO.update(new Eleve(eleveId, nom, prenom, niveau));
    }

    public void deleteEleve(User currentUser, int eleveId) throws SQLException {

        requireWriteAccess(currentUser);

        if (eleveDAO.findById(eleveId).isEmpty()) {
            throw new IllegalArgumentException("Élève introuvable.");
        }

        // La base refuse la suppression (clés étrangères) : on prévient proprement.
        if (eleveDAO.hasDependencies(eleveId)) {
            throw new IllegalArgumentException(
                    "Impossible de supprimer cet élève : il a des inscriptions, "
                            + "des présences ou des factures."
            );
        }

        eleveDAO.delete(eleveId);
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

    private void checkRequiredFields(String nom, String prenom, String niveau) {
        if (nom == null || nom.isBlank()
                || prenom == null || prenom.isBlank()
                || niveau == null || niveau.isBlank()) {

            throw new IllegalArgumentException(
                    "Veuillez remplir tous les champs."
            );
        }
    }

    private void validateFormat(String nom, String prenom, String niveau) {

        if (nom.length() > 100 || prenom.length() > 100) {
            throw new IllegalArgumentException(
                    "Le nom et le prénom ne doivent pas dépasser 100 caractères."
            );
        }

        if (niveau.length() > 50) {
            throw new IllegalArgumentException(
                    "Le niveau ne doit pas dépasser 50 caractères."
            );
        }

        if (!nom.matches(NAME_PATTERN) || !prenom.matches(NAME_PATTERN)) {
            throw new IllegalArgumentException(
                    "Le nom et le prénom ne doivent contenir que des lettres, "
                            + "espaces, apostrophes ou tirets."
            );
        }
    }
}
