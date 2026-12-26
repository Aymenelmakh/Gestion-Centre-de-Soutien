package ma.ensam.gestioncentre.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import ma.ensam.gestioncentre.model.Salle;
import ma.ensam.gestioncentre.model.User;
import ma.ensam.gestioncentre.service.SalleService;

import java.sql.SQLException;

public class SalleFormController {

    @FXML private Label eyebrowLabel;
    @FXML private Label titleLabel;
    @FXML private Label descriptionLabel;

    @FXML private TextField nomField;
    @FXML private TextField capaciteField;

    @FXML private Label messageLabel;

    @FXML private Button cancelButton;
    @FXML private Button saveButton;

    private final SalleService salleService = new SalleService();

    private User currentUser;
    private Salle salle;

    /** Appelé par SallesEmploiController juste après le chargement du formulaire. */
    public void setContext(User currentUser, Salle salle) {
        this.currentUser = currentUser;
        this.salle = salle;

        if (salle != null) {
            eyebrowLabel.setText("MODIFICATION");
            titleLabel.setText("Modifier une salle");
            descriptionLabel.setText("Mettez à jour les informations de la salle.");
            saveButton.setText("Enregistrer");

            nomField.setText(salle.getNom());
            capaciteField.setText(String.valueOf(salle.getCapacite()));
        }
    }

    @FXML
    private void handleCancel() {
        Stage stage = (Stage) cancelButton.getScene().getWindow();
        stage.close();
    }

    @FXML
    private void handleSave() {
        messageLabel.setText("");

        String nom = nomField.getText();
        String capaciteText = capaciteField.getText() == null ? "" : capaciteField.getText().trim();

        int capacite;
        try {
            capacite = Integer.parseInt(capaciteText);
        } catch (NumberFormatException e) {
            messageLabel.setText("La capacité doit être un nombre entier valide.");
            return;
        }

        try {
            if (salle == null) {
                salleService.ajouterSalle(currentUser, nom, capacite);
            } else {
                Salle modifiee = new Salle(salle.getId(), nom, capacite);
                salleService.modifierSalle(currentUser, modifiee);
            }

            Stage stage = (Stage) saveButton.getScene().getWindow();
            stage.close();

        } catch (IllegalArgumentException | IllegalStateException e) {
            messageLabel.setText(e.getMessage());
        } catch (SQLException e) {
            e.printStackTrace();
            messageLabel.setText("Une erreur est survenue lors de l'enregistrement.");
        }
    }
}
