package ma.ensam.gestioncentre.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

import ma.ensam.gestioncentre.service.AdminSetupService;

import java.sql.SQLException;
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

        errorLabel.setText("");
        createAdminButton.setDisable(true);

        try {

            adminSetupService.createFirstAdmin(
                    nameField.getText(),
                    loginField.getText(),
                    emailField.getText(),
                    passwordField.getText(),
                    confirmPasswordField.getText()
            );

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/login.fxml")
            );

            Parent root = loader.load();

            Stage stage = (Stage) createAdminButton.getScene().getWindow();

            stage.setScene(new Scene(root));
            stage.setTitle("Gestion Centre de Soutien");
            stage.centerOnScreen();

        } catch (IllegalArgumentException | IllegalStateException e) {

            errorLabel.setStyle("-fx-text-fill: #B54747;");
            errorLabel.setText(e.getMessage());

        } catch (SQLException e) {

            errorLabel.setStyle("-fx-text-fill: #B54747;");
            errorLabel.setText(
                    "Erreur lors de la création du compte. Vérifiez la base de données."
            );

            e.printStackTrace();

        }catch (IOException e) {
            errorLabel.setText(
                    "Impossible d'ouvrir la page de connexion."
            );
            e.printStackTrace();
        } finally {
            createAdminButton.setDisable(false);
        }
    }
}