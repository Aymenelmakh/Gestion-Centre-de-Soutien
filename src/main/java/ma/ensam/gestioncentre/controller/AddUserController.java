package ma.ensam.gestioncentre.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import ma.ensam.gestioncentre.service.UserManagementService;

import java.sql.SQLException;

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
        stage.close();
    }

    @FXML
    private void handleCreate() {

        try {
            userManagementService.createUser(
                    nameField.getText(),
                    loginField.getText(),
                    emailField.getText(),
                    passwordField.getText(),
                    confirmPasswordField.getText(),
                    roleComboBox.getValue()
            );

            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Création du compte");
            alert.setHeaderText(null);
            alert.setContentText(
                    "Le compte utilisateur a été créé avec succès."
            );
            alert.showAndWait();

            Stage stage = (Stage) createButton.getScene().getWindow();
            stage.close();

        } catch (IllegalArgumentException e) {

            messageLabel.setText(e.getMessage());

        } catch (SQLException e) {

            e.printStackTrace();

            messageLabel.setText(
                    "Une erreur est survenue lors de la création du compte."
            );
        }
    }
}
