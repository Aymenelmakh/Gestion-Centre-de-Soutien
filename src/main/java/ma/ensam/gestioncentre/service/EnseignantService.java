package ma.ensam.gestioncentre.service;

import ma.ensam.gestioncentre.dao.CoursDAO;
import ma.ensam.gestioncentre.dao.EnseignantDAO;
import ma.ensam.gestioncentre.dao.MatiereDAO;
import ma.ensam.gestioncentre.model.Enseignant;
import ma.ensam.gestioncentre.model.Matiere;
import ma.ensam.gestioncentre.model.User;

import java.sql.SQLException;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public class EnseignantService {

    private static final String NAME_PATTERN = "^[\\p{L}][\\p{L} '.\\-]*$";
    private static final String EMAIL_PATTERN = "^[\\w.+\\-]+@[\\w\\-]+(\\.[\\w\\-]+)+$";

    private final EnseignantDAO enseignantDAO;
    private final MatiereDAO matiereDAO;
    private final CoursDAO coursDAO;

    public EnseignantService() {
        this(new EnseignantDAO(), new MatiereDAO(), new CoursDAO());
    }

    // Constructeur utilisé par les tests (faux DAO)
    public EnseignantService(EnseignantDAO enseignantDAO, MatiereDAO matiereDAO,
                             CoursDAO coursDAO) {
        this.enseignantDAO = enseignantDAO;
        this.matiereDAO = matiereDAO;
        this.coursDAO = coursDAO;
    }

    // ------------------------------------------------------------------
    // Lecture (tous les rôles)
    // ------------------------------------------------------------------

    public List<Enseignant> findAll() throws SQLException {
        return enseignantDAO.findAll();
    }

    public List<Enseignant> search(String keyword) throws SQLException {
        return enseignantDAO.search(keyword);
    }

    public Optional<Enseignant> findById(int id) throws SQLException {
        return enseignantDAO.findById(id);
    }

    public List<Enseignant> findByMatiere(int matiereId) throws SQLException {
        return enseignantDAO.findByMatiereId(matiereId);
    }

    public List<Matiere> findMatieres(int enseignantId) throws SQLException {
        return enseignantDAO.findMatieresByEnseignantId(enseignantId);
    }

    // ------------------------------------------------------------------
    // Écriture (ADMIN et SECRETAIRE uniquement)
    // ------------------------------------------------------------------

    public int createEnseignant(User currentUser, String nom, String email)
            throws SQLException {

        requireWriteAccess(currentUser);

        checkRequiredFields(nom);

        nom = nom.trim();
        email = normalizeEmail(email);

        validateFormat(nom, email);

        if (email != null && enseignantDAO.existsByEmail(email)) {
            throw new IllegalArgumentException(
                    "Un enseignant avec cet email existe déjà."
            );
        }

        return enseignantDAO.insert(new Enseignant(nom, email));
    }

    public void updateEnseignant(User currentUser, int enseignantId, String nom,
                                 String email) throws SQLException {

        requireWriteAccess(currentUser);

        checkRequiredFields(nom);

        nom = nom.trim();
        email = normalizeEmail(email);

        validateFormat(nom, email);

        if (enseignantDAO.findById(enseignantId).isEmpty()) {
            throw new IllegalArgumentException("Enseignant introuvable.");
        }

        if (email != null && enseignantDAO.existsByEmailExcluding(email, enseignantId)) {
            throw new IllegalArgumentException(
                    "Un autre enseignant utilise déjà cet email."
            );
        }

        enseignantDAO.update(new Enseignant(enseignantId, nom, email));
    }

    public void deleteEnseignant(User currentUser, int enseignantId)
            throws SQLException {

        requireWriteAccess(currentUser);

        if (enseignantDAO.findById(enseignantId).isEmpty()) {
            throw new IllegalArgumentException("Enseignant introuvable.");
        }

        if (enseignantDAO.hasDependencies(enseignantId)) {
            throw new IllegalArgumentException(
                    "Impossible de supprimer cet enseignant : il est affecté à au moins un cours."
            );
        }

        enseignantDAO.delete(enseignantId);
    }

    /**
     * Remplace les matières d'un enseignant.
     * On ne peut pas retirer une matière dans laquelle il a encore un cours.
     */
    public void setMatieres(User currentUser, int enseignantId,
                            List<Integer> matiereIds) throws SQLException {

        requireWriteAccess(currentUser);

        if (enseignantDAO.findById(enseignantId).isEmpty()) {
            throw new IllegalArgumentException("Enseignant introuvable.");
        }

        Set<Integer> wanted = matiereIds == null
                ? new LinkedHashSet<>()
                : new LinkedHashSet<>(matiereIds);

        for (int matiereId : wanted) {
            if (matiereDAO.findById(matiereId).isEmpty()) {
                throw new IllegalArgumentException("Matière introuvable.");
            }
        }

        Set<Integer> kept = new HashSet<>(wanted);

        for (Matiere current : enseignantDAO.findMatieresByEnseignantId(enseignantId)) {
            if (!kept.contains(current.getId())
                    && coursDAO.existsByEnseignantAndMatiere(enseignantId, current.getId())) {

                throw new IllegalArgumentException(
                        "Impossible de retirer la matière « " + current.getNom()
                                + " » : cet enseignant a encore un cours dans cette matière."
                );
            }
        }

        enseignantDAO.replaceMatieres(enseignantId, List.copyOf(wanted));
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
            throw new IllegalArgumentException("Veuillez saisir le nom de l'enseignant.");
        }
    }

    // L'email est facultatif : vide = null
    private String normalizeEmail(String email) {
        return (email == null || email.isBlank()) ? null : email.trim();
    }

    private void validateFormat(String nom, String email) {

        if (nom.length() > 100) {
            throw new IllegalArgumentException(
                    "Le nom ne doit pas dépasser 100 caractères."
            );
        }

        if (!nom.matches(NAME_PATTERN)) {
            throw new IllegalArgumentException(
                    "Le nom ne doit contenir que des lettres, espaces, points, "
                            + "apostrophes ou tirets."
            );
        }

        if (email != null) {
            if (email.length() > 150) {
                throw new IllegalArgumentException(
                        "L'email ne doit pas dépasser 150 caractères."
                );
            }
            if (!email.matches(EMAIL_PATTERN)) {
                throw new IllegalArgumentException("L'adresse email n'est pas valide.");
            }
        }
    }
}