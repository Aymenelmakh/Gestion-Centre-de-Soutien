
package ma.ensam.gestioncentre.service;

import ma.ensam.gestioncentre.dao.UserDAO;
import org.mindrot.jbcrypt.BCrypt;

import java.sql.SQLException;
import java.util.Set;

public class UserManagementService {

    private final UserDAO userDAO = new UserDAO();

    private static final Set<String> ALLOWED_ROLES = Set.of(
            "ADMIN",
            "SECRETAIRE",
            "ENSEIGNANT"
    );

    public void createUser(String nom, String login, String email,
                           String password, String confirmPassword,
                           String role) throws SQLException {

        // 1. Check required fields
        if (nom == null || nom.isBlank()
                || login == null || login.isBlank()
                || email == null || email.isBlank()
                || password == null || password.isBlank()
                || confirmPassword == null || confirmPassword.isBlank()
                || role == null || role.isBlank()) {

            throw new IllegalArgumentException(
                    "Veuillez remplir tous les champs."
            );
        }

        // 2. Normalize input
        nom = nom.trim();
        login = login.trim();
        email = email.trim().toLowerCase();
        role = role.trim().toUpperCase();

        // 3. Validate email
        if (!email.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {
            throw new IllegalArgumentException(
                    "Adresse email invalide."
            );
        }

        // 4. Validate password
        if (password.length() < 8) {
            throw new IllegalArgumentException(
                    "Le mot de passe doit contenir au moins 8 caractères."
            );
        }

        // 5. Check password confirmation
        if (!password.equals(confirmPassword)) {
            throw new IllegalArgumentException(
                    "Les mots de passe ne correspondent pas."
            );
        }

        // 6. Validate role
        if (!ALLOWED_ROLES.contains(role)) {
            throw new IllegalArgumentException(
                    "Rôle invalide."
            );
        }

        // 7. Check duplicate login or email
        if (userDAO.existsByLoginOrEmail(login, email)) {
            throw new IllegalArgumentException(
                    "Ce nom d'utilisateur ou cette adresse email existe déjà."
            );
        }

        // 8. Hash password
        String hashedPassword = BCrypt.hashpw(
                password,
                BCrypt.gensalt(12)
        );

        // 9. Save user
        userDAO.createUser(
                nom,
                login,
                email,
                hashedPassword,
                role
        );
    }

    public void changeUserStatus(int userId, int currentAdminId,
                                 String newStatus) throws SQLException {

        // Prevent changing your own account
        if (userId == currentAdminId) {
            throw new IllegalArgumentException(
                    "Vous ne pouvez pas modifier le statut de votre propre compte."
            );
        }

        // Validate status
        if (!"ACTIF".equals(newStatus) && !"INACTIF".equals(newStatus)) {
            throw new IllegalArgumentException(
                    "Statut invalide."
            );
        }

        // Prevent deactivating the last active administrator
        if ("INACTIF".equals(newStatus)
                && userDAO.isActiveAdmin(userId)
                && userDAO.countActiveAdmins() <= 1) {

            throw new IllegalArgumentException(
                    "Impossible de désactiver le dernier administrateur actif."
            );
        }

        // Update database
        userDAO.updateStatus(userId, newStatus);
    }

    public void updateUser(int userId, int currentAdminId,
                           String nom, String login,
                           String email, String role) throws SQLException {

        // 1. Check required fields
        if (nom == null || nom.isBlank()
                || login == null || login.isBlank()
                || email == null || email.isBlank()
                || role == null || role.isBlank()) {

            throw new IllegalArgumentException(
                    "Veuillez remplir tous les champs."
            );
        }

        // 2. Normalize input
        nom = nom.trim();
        login = login.trim();
        email = email.trim().toLowerCase();
        role = role.trim().toUpperCase();

        // 3. Validate email
        if (!email.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {
            throw new IllegalArgumentException(
                    "Adresse email invalide."
            );
        }

        // 4. Validate role
        if (!ALLOWED_ROLES.contains(role)) {
            throw new IllegalArgumentException(
                    "Rôle invalide."
            );
        }

        // Prevent an administrator from removing their own ADMIN role
        if (userId == currentAdminId && !"ADMIN".equals(role)) {
            throw new IllegalArgumentException(
                    "Vous ne pouvez pas modifier votre propre rôle d'administrateur."
            );
        }

        // Prevent demoting the last active administrator
        if (!"ADMIN".equals(role)
                && userDAO.isActiveAdmin(userId)
                && userDAO.countActiveAdmins() <= 1) {
            throw new IllegalArgumentException(
                    "Impossible de retirer le rôle ADMIN au dernier administrateur actif."
            );
        }

        // 5. Check duplicates, excluding the current user
        if (userDAO.existsByLoginOrEmailExcludingUser(
                login, email, userId)) {

            throw new IllegalArgumentException(
                    "Ce nom d'utilisateur ou cette adresse email existe déjà."
            );
        }

        // 6. Update user
        userDAO.updateUser(userId, nom, login, email, role);
    }

    public void resetPassword(int userId, String password,
                              String confirmPassword) throws SQLException {

        // 1. Validate required fields
        if (password == null || password.isBlank()
                || confirmPassword == null || confirmPassword.isBlank()) {

            throw new IllegalArgumentException(
                    "Veuillez remplir tous les champs."
            );
        }

        // 2. Validate password length
        if (password.length() < 8) {
            throw new IllegalArgumentException(
                    "Le mot de passe doit contenir au moins 8 caractères."
            );
        }

        // 3. Check confirmation
        if (!password.equals(confirmPassword)) {
            throw new IllegalArgumentException(
                    "Les mots de passe ne correspondent pas."
            );
        }

        // 4. Hash password
        String hashedPassword = BCrypt.hashpw(
                password,
                BCrypt.gensalt(12)
        );

        // 5. Update database
        userDAO.updatePassword(userId, hashedPassword);
    }
}
