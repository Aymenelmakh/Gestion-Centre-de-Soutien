package ma.ensam.gestioncentre.service;

import ma.ensam.gestioncentre.dao.UserDAO;
import ma.ensam.gestioncentre.model.User;
import org.mindrot.jbcrypt.BCrypt;

import java.sql.SQLException;
import java.util.Optional;

public class AuthService {

    private final UserDAO userDAO;

    public AuthService() {
        this.userDAO = new UserDAO();
    }

    public Optional<User> authenticate(String identifier, String rawPassword)
            throws SQLException {

        if (identifier == null || identifier.isBlank()
                || rawPassword == null || rawPassword.isBlank()) {
            return Optional.empty();
        }

        Optional<User> userOptional = userDAO.findByIdentifier(identifier);

        if (userOptional.isEmpty()) {
            return Optional.empty();
        }

        User user = userOptional.get();

        // Reject inactive accounts
        if (!"ACTIF".equals(user.getStatut())) {
            return Optional.empty();
        }

        if (BCrypt.checkpw(rawPassword, user.getPassword())) {
            return Optional.of(user);
        }

        return Optional.empty();
    }
}