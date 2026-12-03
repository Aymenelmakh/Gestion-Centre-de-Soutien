package ma.ensam.gestioncentre.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import ma.ensam.gestioncentre.model.Enseignant;
import ma.ensam.gestioncentre.model.User;
import ma.ensam.gestioncentre.service.EnseignantService;

import java.sql.SQLException;

public class EnseignantFormController {

    @FXML private Label eyebrowLabel;
    @FXML private Label titleLabel;
    @FXML private Label descriptionLabel;

    @FXML private TextField nomField;
    @FXML private TextField emailField;

    @FXML private Label messageLabel;

    @FXML private Button cancelButton;
    @FXML private Button saveButton;

    private final EnseignantService enseignantService = new EnseignantService();

    private User currentUser;

    // null : ajout d'un nouvel enseignant ; sinon : modification de cet enseignant
    private Enseignant enseignant;

    /** Appelé par EnseignantController juste après le chargement du formulaire. */
    public void setContext(User currentUser, Enseignant enseignant) {
        this.currentUser = currentUser;
        this.enseignant = enseignant;

        if (enseignant != null) {
            eyebrowLabel.setText("MODIFICATION");
            titleLabel.setText("Modifier un enseignant");
            descriptionLabel.setText("Mettez à jour les informations de l'enseignant.");
            saveButton.setText("Enregistrer");

            nomField.setText(enseignant.getNom());
            emailField.setText(enseignant.getEmail());
        }
    }

    @FXML
    private void handleCancel() {
        Stage stage = (Stage) cancelButton.getScene().getWindow();
        stage.close();
    }

    @FXML
    private void handleSave() {

        try {
            if (enseignant == null) {
                enseignantService.createEnseignant(
                        currentUser,
                        nomField.getText(),
                        emailField.getText()
                );
            } else {
                enseignantService.updateEnseignant(
                        currentUser,
                        enseignant.getId(),
                        nomField.getText(),
                        emailField.getText()
                );
            }

            Stage stage = (Stage) saveButton.getScene().getWindow();
            stage.close();

        } catch (IllegalArgumentException e) {

            messageLabel.setText(e.getMessage());

        } catch (SQLException e) {

            e.printStackTrace();

            messageLabel.setText(
                    "Une erreur est survenue lors de l'enregistrement."
            );
        }
    }
}