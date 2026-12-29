package ma.ensam.gestioncentre.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import ma.ensam.gestioncentre.model.Eleve;
import ma.ensam.gestioncentre.model.User;
import ma.ensam.gestioncentre.service.EleveService;


public class EleveFormController {

    @FXML private Label eyebrowLabel;
    @FXML private Label titleLabel;
    @FXML private Label descriptionLabel;

    @FXML private TextField nomField;
    @FXML private TextField prenomField;
    @FXML private TextField niveauField;

    @FXML private Label messageLabel;

    @FXML private Button cancelButton;
    @FXML private Button saveButton;

    private final EleveService eleveService = new EleveService();

    private User currentUser;

    // null : ajout d'un nouvel élève ; sinon : modification de cet élève
    private Eleve eleve;

    /** Appelé par EleveController juste après le chargement du formulaire. */
    public void setContext(User currentUser, Eleve eleve) {
        this.currentUser = currentUser;
        this.eleve = eleve;

        if (eleve != null) {
            eyebrowLabel.setText("MODIFICATION");
            titleLabel.setText("Modifier un élève");
            descriptionLabel.setText("Mettez à jour les informations de l'élève.");
            saveButton.setText("Enregistrer");

            nomField.setText(eleve.getNom());
            prenomField.setText(eleve.getPrenom());
            niveauField.setText(eleve.getNiveau());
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
        String prenomFieldValue = prenomField.getText();
        String niveauFieldValue = niveauField.getText();
        ma.ensam.gestioncentre.ui.UiJob.save(saveButton.getScene().getRoot(), messageLabel, () -> {
            if (eleve == null) {
                eleveService.createEleve(
                        currentUser,
                        nomFieldValue,
                        prenomFieldValue,
                        niveauFieldValue
                );
            } else {
                eleveService.updateEleve(
                        currentUser,
                        eleve.getId(),
                        nomFieldValue,
                        prenomFieldValue,
                        niveauFieldValue
                );
            }
        }, this::handleCancel);
    }
}
