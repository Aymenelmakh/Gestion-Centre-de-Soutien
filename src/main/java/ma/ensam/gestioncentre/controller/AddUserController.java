package ma.ensam.gestioncentre.controller;

import ma.ensam.gestioncentre.ui.AtelierAlert;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import ma.ensam.gestioncentre.service.UserManagementService;


public class AddUserController {

    @FXML private TextField nameField;
    @FXML private TextField loginField;
    @FXML private TextField emailField;

    @FXML private PasswordField passwordField;
    @FXML private PasswordField confirmPasswordField;

    @FXML private ComboBox<String> roleComboBox;

    @FXML private Label messageLabel;

    @FXML private Button cancelButton;
    @FXML private Button createButton;

    private final UserManagementService userManagementService =
            new UserManagementService();

    @FXML
    public void initialize() {
        roleComboBox.getItems().addAll(
                "ADMIN",
                "SECRETAIRE",
                "ENSEIGNANT"
        );
    }

    @FXML
    private void handleCancel() {
        Stage stage = (Stage) cancelButton.getScene().getWindow();
        ma.ensam.gestioncentre.ui.AtelierMotion.closeForm(stage);
    }

    @FXML
    private void handleCreate() {

        var nameFieldValue = nameField.getText();
        var loginFieldValue = loginField.getText();
        var emailFieldValue = emailField.getText();
        var passwordFieldValue = passwordField.getText();
        var confirmPasswordFieldValue = confirmPasswordField.getText();
        var roleComboBoxValue = roleComboBox.getValue();
        ma.ensam.gestioncentre.ui.UiJob.save(messageLabel.getScene().getRoot(), messageLabel, () -> {

            userManagementService.createUser(
                    nameFieldValue,
                    loginFieldValue,
                    emailFieldValue,
                    passwordFieldValue,
                    confirmPasswordFieldValue,
                    roleComboBoxValue
            );

        }, () -> {
            Alert alert = new AtelierAlert(Alert.AlertType.INFORMATION);
            alert.setTitle("Création du compte");
            alert.setHeaderText(null);
            alert.setContentText(
                    "Le compte utilisateur a été créé avec succès."
            );
            alert.showAndWait();
            handleCancel();
        });
    }
}
