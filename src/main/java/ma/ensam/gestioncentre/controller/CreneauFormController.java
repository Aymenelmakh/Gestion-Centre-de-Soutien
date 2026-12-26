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
import ma.ensam.gestioncentre.model.Cours;
import ma.ensam.gestioncentre.model.Creneau;
import ma.ensam.gestioncentre.model.Salle;
import ma.ensam.gestioncentre.model.User;
import ma.ensam.gestioncentre.service.CoursService;
import ma.ensam.gestioncentre.service.CreneauService;
import ma.ensam.gestioncentre.service.SalleService;

import java.sql.SQLException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

public class CreneauFormController {

    private static final DateTimeFormatter HEURE_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    @FXML private Label eyebrowLabel;
    @FXML private Label titleLabel;
    @FXML private Label descriptionLabel;

    @FXML private ComboBox<Cours> coursCombo;
    @FXML private ComboBox<Salle> salleCombo;
    @FXML private ComboBox<Integer> jourCombo;
    @FXML private TextField heureDebutField;
    @FXML private TextField heureFinField;

    @FXML private Label messageLabel;

    @FXML private Button cancelButton;
    @FXML private Button saveButton;

    private final CreneauService creneauService = new CreneauService();
    private final CoursService coursService = new CoursService();
    private final SalleService salleService = new SalleService();

    private User currentUser;
    private Creneau creneau;

    @FXML
    public void initialize() {
        configurerCombos();
        chargerDonnees();
    }

    /** Appelé par SallesEmploiController juste après le chargement du formulaire. */
    public void setContext(User currentUser, Creneau creneau) {
        this.currentUser = currentUser;
        this.creneau = creneau;

        if (creneau != null) {
            eyebrowLabel.setText("MODIFICATION");
            titleLabel.setText("Modifier un créneau");
            descriptionLabel.setText("Mettez à jour les informations du créneau.");
            saveButton.setText("Enregistrer");

            coursCombo.getItems().stream()
                    .filter(c -> c.getId() == creneau.getCoursId())
                    .findFirst()
                    .ifPresent(coursCombo.getSelectionModel()::select);

            salleCombo.getItems().stream()
                    .filter(s -> s.getId() == creneau.getSalleId())
                    .findFirst()
                    .ifPresent(salleCombo.getSelectionModel()::select);

            jourCombo.getSelectionModel().select(Integer.valueOf(creneau.getJourSemaine()));
            heureDebutField.setText(creneau.getHeureDebut().format(HEURE_FORMAT));
            heureFinField.setText(creneau.getHeureFin().format(HEURE_FORMAT));
        }
    }

    private void configurerCombos() {
        jourCombo.setItems(FXCollections.observableArrayList(1, 2, 3, 4, 5, 6, 7));
        jourCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(Integer jour) {
                return jour == null ? "" : Creneau.nomJour(jour);
            }

            @Override
            public Integer fromString(String string) {
                return null;
            }
        });
        jourCombo.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Integer item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : Creneau.nomJour(item));
            }
        });

        coursCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(Cours cours) {
                if (cours == null) return "";
                String ens = cours.getEnseignantNom();
                return (ens != null && !ens.isBlank())
                        ? cours.getIntitule() + " — " + ens
                        : cours.getIntitule();
            }

            @Override
            public Cours fromString(String string) {
                return null;
            }
        });
        coursCombo.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Cours item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : coursCombo.getConverter().toString(item));
            }
        });

        salleCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(Salle salle) {
                return salle == null ? "" : salle.toString();
            }

            @Override
            public Salle fromString(String string) {
                return null;
            }
        });
        salleCombo.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Salle item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.toString());
            }
        });
    }

    private void chargerDonnees() {
        try {
            List<Cours> cours = coursService.findAll();
            coursCombo.setItems(FXCollections.observableArrayList(cours));

            List<Salle> salles = salleService.listerSalles();
            salleCombo.setItems(FXCollections.observableArrayList(salles));
        } catch (SQLException e) {
            e.printStackTrace();
            messageLabel.setText("Impossible de charger les cours ou les salles.");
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

        Cours selectedCours = coursCombo.getSelectionModel().getSelectedItem();
        Salle selectedSalle = salleCombo.getSelectionModel().getSelectedItem();
        Integer selectedJour = jourCombo.getSelectionModel().getSelectedItem();

        if (selectedCours == null) {
            messageLabel.setText("Veuillez sélectionner un cours.");
            return;
        }
        if (selectedSalle == null) {
            messageLabel.setText("Veuillez sélectionner une salle.");
            return;
        }
        if (selectedJour == null) {
            messageLabel.setText("Veuillez sélectionner un jour de la semaine.");
            return;
        }

        LocalTime heureDebut;
        LocalTime heureFin;
        try {
            String debutText = heureDebutField.getText() == null ? "" : heureDebutField.getText().trim();
            String finText = heureFinField.getText() == null ? "" : heureFinField.getText().trim();
            heureDebut = LocalTime.parse(debutText, HEURE_FORMAT);
            heureFin = LocalTime.parse(finText, HEURE_FORMAT);
        } catch (DateTimeParseException e) {
            messageLabel.setText("Format d'heure invalide (utilisez HH:mm, ex. 09:00).");
            return;
        }

        try {
            if (creneau == null) {
                creneauService.ajouterCreneau(
                        currentUser,
                        selectedCours.getId(),
                        selectedSalle.getId(),
                        selectedJour,
                        heureDebut,
                        heureFin
                );
            } else {
                Creneau modifie = new Creneau(
                        creneau.getId(),
                        selectedCours.getId(),
                        selectedSalle.getId(),
                        selectedJour,
                        heureDebut,
                        heureFin
                );
                creneauService.modifierCreneau(currentUser, modifie);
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
