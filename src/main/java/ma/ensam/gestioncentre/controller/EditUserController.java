
package ma.ensam.gestioncentre.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import ma.ensam.gestioncentre.model.User;
import ma.ensam.gestioncentre.service.UserManagementService;

import java.sql.SQLException;

public class EditUserController {

    @FXML private TextField nameField;
    @FXML private TextField loginField;
    @FXML private TextField emailField;

    @FXML private ComboBox<String> roleComboBox;

    @FXML private Label messageLabel;

    @FXML private Button cancelButton;
    @FXML private Button saveButton;

    private final UserManagementService userManagementService =
            new UserManagementService();

    private User user;

    private int currentAdminId;

    @FXML
    public void initialize() {

        roleComboBox.getItems().addAll(
                "ADMIN",
                "SECRETAIRE",
                "ENSEIGNANT"
        );
    }

    public void setUser(User user) {

        this.user = user;

        nameField.setText(user.getNom());
        loginField.setText(user.getLogin());
        emailField.setText(user.getEmail());

        roleComboBox.setValue(user.getRole());
    }

    @FXML
    private void handleCancel() {
        closeDialog();
    }

    @FXML
    private void handleSave() {

        try {

            userManagementService.updateUser(
                    user.getId(),
                    currentAdminId,
                    nameField.getText(),
                    loginField.getText(),
                    emailField.getText(),
                    roleComboBox.getValue()
            );

            closeDialog();

        } catch (IllegalArgumentException e) {

            messageLabel.setText(e.getMessage());

        } catch (SQLException e) {

            e.printStackTrace();

            messageLabel.setText(
                    "Une erreur est survenue lors de la modification."
            );
        }
    }

    private void closeDialog() {
        Stage stage = (Stage) saveButton.getScene().getWindow();
        stage.close();
    }

    public void setCurrentAdminId(int currentAdminId) {
        this.currentAdminId = currentAdminId;
    }
}
