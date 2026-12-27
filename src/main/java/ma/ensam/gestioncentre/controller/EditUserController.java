
package ma.ensam.gestioncentre.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import ma.ensam.gestioncentre.model.User;
import ma.ensam.gestioncentre.service.UserManagementService;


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

        var nameFieldValue = nameField.getText();
        var loginFieldValue = loginField.getText();
        var emailFieldValue = emailField.getText();
        var roleComboBoxValue = roleComboBox.getValue();
        ma.ensam.gestioncentre.ui.UiJob.save(messageLabel.getScene().getRoot(), messageLabel, () -> {


            userManagementService.updateUser(
                    user.getId(),
                    currentAdminId,
                    nameFieldValue,
                    loginFieldValue,
                    emailFieldValue,
                    roleComboBoxValue
            );
        }, this::handleCancel);
    }

    private void closeDialog() {
        Stage stage = (Stage) saveButton.getScene().getWindow();
        ma.ensam.gestioncentre.ui.AtelierMotion.closeForm(stage);
    }

    public void setCurrentAdminId(int currentAdminId) {
        this.currentAdminId = currentAdminId;
    }
}
