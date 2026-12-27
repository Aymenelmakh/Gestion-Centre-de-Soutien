
package ma.ensam.gestioncentre.controller;

import javafx.fxml.FXML;
import javafx.concurrent.Task;
import javafx.scene.layout.VBox;
import ma.ensam.gestioncentre.util.CustomDialog;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.HBox;
import ma.ensam.gestioncentre.ui.AtelierFonts;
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

    static { AtelierFonts.load(); }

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

    @FXML private VBox loginForm;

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
        ma.ensam.gestioncentre.ui.AtelierMotion.install(loginForm);
        loginForm.sceneProperty().addListener((o, old, scene) -> {
            if (scene != null) ma.ensam.gestioncentre.ui.AtelierMotion.reveal(loginForm);
        });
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
        togglePasswordButton.setAccessibleText(show ? "Masquer le mot de passe" : "Afficher le mot de passe");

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
        if (loginForm.isDisabled() || !validateInputs()) {
            return;
        }

        String login = identifierField.getText().trim();
        String password = passwordField.getText();

        Task<Optional<User>> request = new Task<>() {
            @Override protected Optional<User> call() throws SQLException {
                return authService.authenticate(login, password);
            }
        };
        loginForm.setDisable(true);
        loginButton.setText("Connexion en cours…");
        request.setOnSucceeded(e -> {
            finishLoginRequest();
            if (request.getValue().isEmpty()) {
                showPasswordError("Identifiant ou mot de passe incorrect.");
                return;
            }
            saveRememberedLogin(login);
            openCentre(request.getValue().get());
        });
        request.setOnFailed(e -> {
            finishLoginRequest();
            CustomDialog.showInfo(loginForm.getScene().getWindow(), "Connexion indisponible",
                    "Impossible de joindre la base de données. Réessayez dans un instant.");
        });
        Thread.ofVirtual().name("centre-login").start(request);
    }

    private void finishLoginRequest() {
        loginForm.setDisable(false);
        loginButton.setText("Se connecter");
    }

    private void openCentre(User user) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/MainView.fxml"));
            Parent root = loader.load();
            MainViewController controller = loader.getController();
            controller.setUser(user);
            Stage stage = (Stage) loginButton.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.setTitle("Gestion Centre de Soutien");
            stage.setMaximized(true);
        } catch (IOException e) {
            e.printStackTrace();
            CustomDialog.showInfo(loginButton.getScene().getWindow(), "Ouverture impossible",
                    "Impossible d’ouvrir votre espace de gestion.");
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

    private boolean validateInputs() {

        boolean valid = true;

        String identifier = identifierField.getText().trim();
        String password = passwordField.getText();

        // Identifier validation
        if (identifier.isBlank()) {

            showIdentifierError("Saisissez votre identifiant ou votre e-mail.");
            valid = false;

        } else if (identifier.contains("@") && !isValidEmail(identifier)) {

            showIdentifierError("Saisissez une adresse e-mail valide.");
            valid = false;
        }

        // Password validation
        if (password.isBlank()) {

            showPasswordError("Saisissez votre mot de passe.");
            valid = false;
        }

        return valid;
    }

    private boolean isValidEmail(String email) {

        return email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    }

    private void showIdentifierError(String message) {

        ma.ensam.gestioncentre.ui.AtelierMotion.reveal(identifierError);
        identifierError.setText(message);
        identifierError.setVisible(true);
        identifierError.setManaged(true);

        identifierField.pseudoClassStateChanged(ERROR, true);
    }

    private void showPasswordError(String message) {

        ma.ensam.gestioncentre.ui.AtelierMotion.reveal(passwordError);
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
