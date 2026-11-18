package ma.ensam.gestioncentre.service;

import ma.ensam.gestioncentre.dao.UserDAO;
import org.mindrot.jbcrypt.BCrypt;

import java.sql.SQLException;

public class AdminSetupService {

    private final UserDAO userDAO = new UserDAO();

    public void createFirstAdmin(
            String nom,
            String login,
            String email,
            String password,
            String confirmPassword
    ) throws SQLException {

        // 1. Validate empty fields
        if (nom == null || nom.isBlank()
                || login == null || login.isBlank()
                || email == null || email.isBlank()
                || password == null || password.isBlank()
                || confirmPassword == null || confirmPassword.isBlank()) {

            throw new IllegalArgumentException(
                    "All fields are required."
            );
        }

        nom = nom.trim();
        login = login.trim();
        email = email.trim().toLowerCase();

        // 2. Validate email
        if (!email.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
            throw new IllegalArgumentException(
                    "Invalid email address."
            );
        }

        // 3. Validate password
        if (password.length() < 8) {
            throw new IllegalArgumentException(
                    "Password must contain at least 8 characters."
            );
        }

        if (!password.equals(confirmPassword)) {
            throw new IllegalArgumentException(
                    "Passwords do not match."
            );
        }

        // 4. Check whether an administrator already exists
        if (userDAO.adminExists()) {
            throw new IllegalStateException(
                    "An administrator account already exists."
            );
        }

        // 5. Hash the password
        String hashedPassword = BCrypt.hashpw(
                password,
                BCrypt.gensalt(12)
        );

        // 6. Create the administrator
        userDAO.createAdmin(
                nom,
                login,
                email,
                hashedPassword
        );
    }
}