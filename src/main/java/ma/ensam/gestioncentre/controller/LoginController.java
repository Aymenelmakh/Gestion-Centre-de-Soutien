
package ma.ensam.gestioncentre.controller;

import javafx.fxml.FXML;
import ma.ensam.gestioncentre.util.CustomDialog;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.HBox;
import javafx.scene.text.Font;
import javafx.css.PseudoClass;
import javafx.scene.control.Label;
import ma.ensam.gestioncentre.model.User;
import ma.ensam.gestioncentre.service.AuthService;

import java.sql.SQLException;
import java.util.Optional;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import java.io.IOException;

import java.util.prefs.Preferences;
import java.util.prefs.BackingStoreException;

public class LoginController {

    static {
        for (String file : new String[]{
                "WorkSans-Regular.ttf", "WorkSans-Bold.ttf",
                "Fraunces-Regular.ttf", "Fraunces-Bold.ttf",
                "FrauncesDisplay-Regular.ttf"}) {

            Font.loadFont(
                    LoginController.class.getResourceAsStream("/fonts/" + file),
                    12
            );
        }
    }

    @FXML
    private TextField identifierField;

    @FXML
    private HBox passwordBox;

    @FXML
    private PasswordField passwordField;

    @FXML
    private TextField passwordVisibleField;

    @FXML
    private ToggleButton togglePasswordButton;

    @FXML
    private CheckBox rememberCheckBox;

    @FXML
    private Button loginButton;

    private static final PseudoClass ERROR =
            PseudoClass.getPseudoClass("error");

    private final AuthService authService = new AuthService();

    @FXML
    private Label identifierError;

    @FXML
    private Label passwordError;

    private static final Preferences preferences =
            Preferences.userNodeForPackage(LoginController.class);

    private static final String REMEMBERED_LOGIN_KEY = "rememberedLogin";

    @FXML
    public void initialize() {
        passwordVisibleField.textProperty()
                .bindBidirectional(passwordField.textProperty());

        passwordVisibleField.setVisible(false);
        passwordVisibleField.setManaged(false);

        passwordField.setOnAction(event -> handleLogin());
        passwordVisibleField.setOnAction(event -> handleLogin());

        // Clear validation errors when the user starts correcting input
        identifierField.textProperty().addListener(
                (observable, oldValue, newValue) -> clearIdentifierError()
        );

        passwordField.textProperty().addListener(
                (observable, oldValue, newValue) -> clearPasswordError()
        );

        // Restore remembered login
        String rememberedLogin = preferences.get(
                REMEMBERED_LOGIN_KEY, ""
        );

        if (!rememberedLogin.isBlank()) {
            identifierField.setText(rememberedLogin);
            rememberCheckBox.setSelected(true);
        }
    }

    @FXML
    private void handleTogglePassword() {

        boolean show = togglePasswordButton.isSelected();

        passwordVisibleField.setVisible(show);
        passwordVisibleField.setManaged(show);

        passwordField.setVisible(!show);
        passwordField.setManaged(!show);

        TextField active = show ? passwordVisibleField : passwordField;

        active.requestFocus();
        active.end();
    }

    @FXML
    private void handleLogin() {
        if (!validateInputs()) {
            return;
        }

        String login = identifierField.getText().trim();
        String password = passwordField.getText();

        try {

            Optional<User> result = authService.authenticate(login, password);

            if (result.isPresent()) {

                User user = result.get();
                saveRememberedLogin(login);

                try {
                    FXMLLoader loader = new FXMLLoader(
                            getClass().getResource("/fxml/MainView.fxml")
                    );

                    Parent root = loader.load();

                    MainViewController controller = loader.getController();

                    controller.setUser(user);

                    Stage stage = (Stage) loginButton.getScene().getWindow();

                    Scene scene = new Scene(root);

                    stage.setScene(scene);
                    stage.setTitle("Gestion Centre de Soutien");
                    stage.setMaximized(true);

                } catch (IOException e) {
                    e.printStackTrace();

                    CustomDialog.showInfo(
                            loginButton.getScene().getWindow(),
                            "Navigation Error",
                            "Unable to open the main application."
                    );
                }
            }

            else {

                showPasswordError("Invalid identifier or password.");
            }

        } catch (SQLException e) {

            e.printStackTrace();

            CustomDialog.showInfo(
                    loginButton.getScene().getWindow(),
                    "Database Error",
                    "Unable to connect to the database. Please try again later."
            );
        }
    }

    @FXML
    private void handleForgotPassword() {

        CustomDialog.showInfo(
                identifierField.getScene().getWindow(),
                "Mot de passe oublié",
                "Veuillez contacter l'administrateur du centre pour réinitialiser votre mot de passe."
        );
    }

    @FXML
    private void handleGoogleLogin() {

        CustomDialog.showInfo(
                loginButton.getScene().getWindow(),
                "Connexion Google",
                "L'authentification Google n'est pas encore configurée."
        );
    }


    private boolean validateInputs() {

        boolean valid = true;

        String identifier = identifierField.getText().trim();
        String password = passwordField.getText();

        // Identifier validation
        if (identifier.isBlank()) {

            showIdentifierError("Please enter your identifier or email.");
            valid = false;

        } else if (identifier.contains("@") && !isValidEmail(identifier)) {

            showIdentifierError("Please enter a valid email address.");
            valid = false;
        }

        // Password validation
        if (password.isBlank()) {

            showPasswordError("Please enter your password.");
            valid = false;
        }

        return valid;
    }

    private boolean isValidEmail(String email) {

        return email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    }

    private void showIdentifierError(String message) {

        identifierError.setText(message);
        identifierError.setVisible(true);
        identifierError.setManaged(true);

        identifierField.pseudoClassStateChanged(ERROR, true);
    }

    private void showPasswordError(String message) {

        passwordError.setText(message);
        passwordError.setVisible(true);
        passwordError.setManaged(true);

        passwordBox.pseudoClassStateChanged(ERROR, true);
    }

    private void clearIdentifierError() {

        identifierError.setVisible(false);
        identifierError.setManaged(false);

        identifierField.pseudoClassStateChanged(ERROR, false);
    }

    private void clearPasswordError() {

        passwordError.setVisible(false);
        passwordError.setManaged(false);

        passwordBox.pseudoClassStateChanged(ERROR, false);
    }

    private void saveRememberedLogin(String login) {

        try {
            if (rememberCheckBox.isSelected()) {

                preferences.put(REMEMBERED_LOGIN_KEY, login);

            } else {

                preferences.remove(REMEMBERED_LOGIN_KEY);
            }

            preferences.flush();

        } catch (BackingStoreException e) {
            e.printStackTrace();
        }
    }
}
