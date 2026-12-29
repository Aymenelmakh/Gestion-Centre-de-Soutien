package ma.ensam.gestioncentre.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import ma.ensam.gestioncentre.model.Matiere;
import ma.ensam.gestioncentre.model.User;
import ma.ensam.gestioncentre.service.MatiereService;


public class MatiereFormController {

    @FXML private Label eyebrowLabel;
    @FXML private Label titleLabel;
    @FXML private Label descriptionLabel;

    @FXML private TextField nomField;

    @FXML private Label messageLabel;

    @FXML private Button cancelButton;
    @FXML private Button saveButton;

    private final MatiereService matiereService = new MatiereService();

    private User currentUser;

    // null : ajout d'une nouvelle matière ; sinon : modification de cette matière
    private Matiere matiere;

    /** Appelé par MatiereController juste après le chargement du formulaire. */
    public void setContext(User currentUser, Matiere matiere) {
        this.currentUser = currentUser;
        this.matiere = matiere;

        if (matiere != null) {
            eyebrowLabel.setText("MODIFICATION");
            titleLabel.setText("Modifier une matière");
            descriptionLabel.setText("Mettez à jour le nom de la matière.");
            saveButton.setText("Enregistrer");

            nomField.setText(matiere.getNom());
        }
    }

    @FXML
    private void handleCancel() {
        Stage stage = (Stage) cancelButton.getScene().getWindow();
        ma.ensam.gestioncentre.ui.AtelierMotion.closeForm(stage);
    }

    @FXML
    private void handleSave() {
        String nomFieldValue = nomField.getText();
        ma.ensam.gestioncentre.ui.UiJob.save(saveButton.getScene().getRoot(), messageLabel, () -> {
            if (matiere == null) {
                matiereService.createMatiere(currentUser, nomFieldValue);
            } else {
                matiereService.updateMatiere(currentUser, matiere.getId(), nomFieldValue);
            }
        }, this::handleCancel);
    }
}
