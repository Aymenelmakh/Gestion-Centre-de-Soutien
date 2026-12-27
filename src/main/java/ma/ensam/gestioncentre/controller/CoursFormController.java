package ma.ensam.gestioncentre.controller;

import ma.ensam.gestioncentre.ui.UiJob;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import ma.ensam.gestioncentre.model.Cours;
import ma.ensam.gestioncentre.model.Enseignant;
import ma.ensam.gestioncentre.model.Matiere;
import ma.ensam.gestioncentre.model.User;
import ma.ensam.gestioncentre.service.CoursService;
import ma.ensam.gestioncentre.service.EnseignantService;
import ma.ensam.gestioncentre.service.MatiereService;

import java.math.BigDecimal;

public class CoursFormController {

    @FXML private Label eyebrowLabel;
    @FXML private Label titleLabel;
    @FXML private Label descriptionLabel;

    @FXML private TextField intituleField;
    @FXML private ComboBox<Matiere> matiereCombo;
    @FXML private ComboBox<Enseignant> enseignantCombo;
    @FXML private TextField capaciteField;
    @FXML private TextField tarifField;

    @FXML private Label messageLabel;

    @FXML private Button cancelButton;
    @FXML private Button saveButton;

    private final CoursService coursService = new CoursService();
    private final MatiereService matiereService = new MatiereService();
    private final EnseignantService enseignantService = new EnseignantService();

    private User currentUser;

    // null : ajout d'un nouveau cours ; sinon : modification de ce cours
    private Cours cours;

    @FXML
    public void initialize() {

        new UiJob().read(matiereCombo, matiereService::findAll, rows -> {
            matiereCombo.getItems().setAll(rows);
            if (cours != null) rows.stream().filter(m -> m.getId() == cours.getMatiereId())
                    .findFirst().ifPresent(matiereCombo::setValue);
        }, error -> messageLabel.setText("Impossible de charger les matières."));

        // Seuls les enseignants qui enseignent la matière choisie sont proposés
        matiereCombo.valueProperty().addListener(
                (observable, oldValue, newValue) -> loadEnseignants(newValue)
        );
    }

    private final UiJob choices = new UiJob();

    private void loadEnseignants(Matiere matiere) {

        enseignantCombo.setValue(null);
        enseignantCombo.setItems(FXCollections.observableArrayList());
        messageLabel.setText("");

        if (matiere == null) {
            return;
        }

        choices.read(enseignantCombo, () -> enseignantService.findByMatiere(matiere.getId()), enseignants -> {
            if (matiere != matiereCombo.getValue()) return;
            enseignantCombo.getItems().setAll(enseignants);
            if (cours != null && matiere.getId() == cours.getMatiereId()) {
                enseignants.stream().filter(e -> e.getId() == cours.getEnseignantId())
                        .findFirst().ifPresent(enseignantCombo::setValue);
            }
            if (enseignants.isEmpty()) {
                messageLabel.setText(
                        "Aucun enseignant n'enseigne cette matière. "
                                + "Attribuez-la d'abord à un enseignant (bouton « Matières »)."
                );
            }

        }, error -> messageLabel.setText("Impossible de charger les enseignants."));
    }

    /** Appelé par CoursController juste après le chargement du formulaire. */
    public void setContext(User currentUser, Cours cours) {
        this.currentUser = currentUser;
        this.cours = cours;

        if (cours != null) {
            eyebrowLabel.setText("MODIFICATION");
            titleLabel.setText("Modifier un cours");
            descriptionLabel.setText("Mettez à jour les informations du cours.");
            saveButton.setText("Enregistrer");

            intituleField.setText(cours.getIntitule());

            capaciteField.setText(String.valueOf(cours.getCapaciteMax()));
            tarifField.setText(cours.getTarif().toPlainString());
        }
    }

    @FXML
    private void handleCancel() {
        Stage stage = (Stage) cancelButton.getScene().getWindow();
        ma.ensam.gestioncentre.ui.AtelierMotion.closeForm(stage);
    }

    @FXML
    private void handleSave() {

        Matiere matiere = matiereCombo.getValue();
        Enseignant enseignant = enseignantCombo.getValue();

        if (matiere == null) {
            messageLabel.setText("Veuillez choisir une matière.");
            return;
        }

        if (enseignant == null) {
            messageLabel.setText("Veuillez choisir un enseignant.");
            return;
        }

        int capacite;
        try {
            capacite = Integer.parseInt(capaciteField.getText().trim());
        } catch (NumberFormatException e) {
            messageLabel.setText("La capacité doit être un nombre entier.");
            return;
        }

        BigDecimal tarif;
        try {
            tarif = new BigDecimal(tarifField.getText().trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            messageLabel.setText("Le tarif doit être un nombre (ex. 250 ou 250.50).");
            return;
        }

        var intituleFieldValue = intituleField.getText();
        ma.ensam.gestioncentre.ui.UiJob.save(messageLabel.getScene().getRoot(), messageLabel, () -> {

            if (cours == null) {
                coursService.createCours(
                        currentUser,
                        intituleFieldValue,
                        matiere.getId(),
                        enseignant.getId(),
                        capacite,
                        tarif
                );
            } else {
                coursService.updateCours(
                        currentUser,
                        cours.getId(),
                        intituleFieldValue,
                        matiere.getId(),
                        enseignant.getId(),
                        capacite,
                        tarif
                );
            }
        }, this::handleCancel);
    }
}
