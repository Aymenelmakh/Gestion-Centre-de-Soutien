package ma.ensam.gestioncentre.security;

import org.mindrot.jbcrypt.BCrypt;

public class PasswordHashTest {

    public static void main(String[] args) {

        String password = "Test123456";

        String hashedPassword = BCrypt.hashpw(
                password,
                BCrypt.gensalt(12)
        );

        System.out.println(hashedPassword);
    }
}