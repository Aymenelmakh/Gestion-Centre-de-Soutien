package ma.ensam.gestioncentre.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

import ma.ensam.gestioncentre.service.AdminSetupService;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import java.io.IOException;

public class AdminSetupController {

    @FXML private TextField nameField;
    @FXML private TextField emailField;
    @FXML private TextField loginField;

    @FXML private PasswordField passwordField;
    @FXML private PasswordField confirmPasswordField;

    @FXML private Label errorLabel;
    @FXML private Button createAdminButton;

    private final AdminSetupService adminSetupService =
            new AdminSetupService();

    @FXML
    public void initialize() {
        errorLabel.setText("");
    }

    @FXML
    private void handleCreateAdmin() {

        String name = nameField.getText();
        String login = loginField.getText();
        String email = emailField.getText();
        String password = passwordField.getText();
        String confirmation = confirmPasswordField.getText();
        ma.ensam.gestioncentre.ui.UiJob.save(errorLabel.getScene().getRoot(), errorLabel,
                () -> adminSetupService.createFirstAdmin(name, login, email, password, confirmation), () -> {
            try {
                Stage stage = (Stage) createAdminButton.getScene().getWindow();
                Parent root = FXMLLoader.load(getClass().getResource("/fxml/login.fxml"));
                stage.setScene(new Scene(root));
                stage.centerOnScreen();
            } catch (IOException ex) {
                errorLabel.setText("Impossible d’ouvrir la page de connexion.");
            }
        });
    }
}
