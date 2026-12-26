package ma.ensam.gestioncentre.controller;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import javafx.util.StringConverter;
import ma.ensam.gestioncentre.model.Creneau;
import ma.ensam.gestioncentre.model.Seance;
import ma.ensam.gestioncentre.model.User;
import ma.ensam.gestioncentre.service.CreneauService;
import ma.ensam.gestioncentre.service.SeanceService;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

public class SeanceFormController {

    @FXML private Label eyebrowLabel;
    @FXML private Label titleLabel;
    @FXML private Label descriptionLabel;

    @FXML private ComboBox<Creneau> creneauCombo;
    @FXML private TextField dateSeanceField;

    @FXML private Label messageLabel;

    @FXML private Button cancelButton;
    @FXML private Button saveButton;

    private final SeanceService seanceService = new SeanceService();
    private final CreneauService creneauService = new CreneauService();

    private User currentUser;
    private Seance seance;

    @FXML
    public void initialize() {
        configurerCombo();
        chargerCreneaux();
    }

    /** Appelé par SallesEmploiController juste après le chargement du formulaire. */
    public void setContext(User currentUser, Seance seance) {
        this.currentUser = currentUser;
        this.seance = seance;

        if (seance != null) {
            eyebrowLabel.setText("MODIFICATION");
            titleLabel.setText("Modifier une séance");
            descriptionLabel.setText("Mettez à jour le créneau ou la date de la séance.");
            saveButton.setText("Enregistrer");

            creneauCombo.getItems().stream()
                    .filter(cr -> cr.getId() == seance.getCreneauId())
                    .findFirst()
                    .ifPresent(creneauCombo.getSelectionModel()::select);

            dateSeanceField.setText(seance.getDateSeance().toString());
        }
    }

    private void configurerCombo() {
        creneauCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(Creneau creneau) {
                return creneau == null ? "" : creneau.libelle();
            }

            @Override
            public Creneau fromString(String string) {
                return null;
            }
        });
        creneauCombo.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Creneau item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.libelle());
            }
        });
    }

    private void chargerCreneaux() {
        try {
            List<Creneau> creneaux = creneauService.listerCreneaux();
            creneauCombo.setItems(FXCollections.observableArrayList(creneaux));
        } catch (SQLException e) {
            e.printStackTrace();
            messageLabel.setText("Impossible de charger les créneaux.");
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

        Creneau selectedCreneau = creneauCombo.getSelectionModel().getSelectedItem();
        if (selectedCreneau == null) {
            messageLabel.setText("Veuillez sélectionner un créneau.");
            return;
        }

        LocalDate dateSeance;
        try {
            String dateText = dateSeanceField.getText() == null ? "" : dateSeanceField.getText().trim();
            dateSeance = LocalDate.parse(dateText);
        } catch (DateTimeParseException e) {
            messageLabel.setText("Format de date invalide (utilisez YYYY-MM-DD, ex. 2026-12-28).");
            return;
        }

        try {
            if (seance == null) {
                seanceService.planifierSeance(currentUser, selectedCreneau.getId(), dateSeance);
            } else {
                Seance modifiee = new Seance(seance.getId(), selectedCreneau.getId(), dateSeance);
                seanceService.modifierSeance(currentUser, modifiee);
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
