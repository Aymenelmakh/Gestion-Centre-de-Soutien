
package ma.ensam.gestioncentre.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.stage.Stage;

import ma.ensam.gestioncentre.service.UserManagementService;

import java.sql.SQLException;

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

        try {

            userManagementService.resetPassword(
                    userId,
                    passwordField.getText(),
                    confirmPasswordField.getText()
            );
            resetSuccessful = true;
            closeDialog();

        } catch (IllegalArgumentException e) {

            messageLabel.setText(e.getMessage());

        } catch (SQLException e) {

            e.printStackTrace();

            messageLabel.setText(
                    "Une erreur est survenue lors de la réinitialisation."
            );
        }
    }

    private void closeDialog() {
        Stage stage = (Stage) resetButton.getScene().getWindow();
        stage.close();
    }

    public boolean isResetSuccessful() {
        return resetSuccessful;
    }
}
