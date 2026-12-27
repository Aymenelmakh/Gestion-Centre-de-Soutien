
package ma.ensam.gestioncentre.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.stage.Stage;

import ma.ensam.gestioncentre.service.UserManagementService;


public class ResetPasswordController {

    @FXML private PasswordField passwordField;
    @FXML private PasswordField confirmPasswordField;

    @FXML private Label messageLabel;

    @FXML private Button resetButton;

    private boolean resetSuccessful = false;


    private final UserManagementService userManagementService =
            new UserManagementService();

    private int userId;

    public void setUserId(int userId) {
        this.userId = userId;
    }

    @FXML
    private void handleCancel() {
        closeDialog();
    }

    @FXML
    private void handleReset() {

        var passwordFieldValue = passwordField.getText();
        var confirmPasswordFieldValue = confirmPasswordField.getText();
        ma.ensam.gestioncentre.ui.UiJob.save(messageLabel.getScene().getRoot(), messageLabel, () -> {


            userManagementService.resetPassword(
                    userId,
                    passwordFieldValue,
                    confirmPasswordFieldValue
            );
        }, () -> {
            resetSuccessful = true;
            closeDialog();
        });
    }

    private void closeDialog() {
        Stage stage = (Stage) resetButton.getScene().getWindow();
        ma.ensam.gestioncentre.ui.AtelierMotion.closeForm(stage);
    }

    public boolean isResetSuccessful() {
        return resetSuccessful;
    }
}
