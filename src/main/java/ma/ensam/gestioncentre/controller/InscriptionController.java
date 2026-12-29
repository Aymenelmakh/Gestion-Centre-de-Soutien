package ma.ensam.gestioncentre.controller;

import ma.ensam.gestioncentre.ui.UiJob;
import ma.ensam.gestioncentre.ui.AtelierAlert;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.stage.Window;
import javafx.util.StringConverter;

import ma.ensam.gestioncentre.model.CoursOption;
import ma.ensam.gestioncentre.model.Eleve;
import ma.ensam.gestioncentre.model.LigneInscription;
import ma.ensam.gestioncentre.model.User;
import ma.ensam.gestioncentre.service.EleveService;
import ma.ensam.gestioncentre.service.InscriptionService;
import ma.ensam.gestioncentre.util.CustomDialog;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

public class InscriptionController {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @FXML private ComboBox<CoursOption> coursFilter;
    @FXML private ComboBox<Eleve> eleveCombo;
    @FXML private HBox inscriptionBar;

    @FXML private Label countLabel;
    @FXML private Label placesLabel;

    @FXML private TableView<LigneInscription> inscriptionsTable;
    @FXML private TableColumn<LigneInscription, String> nomColumn;
    @FXML private TableColumn<LigneInscription, String> prenomColumn;
    @FXML private TableColumn<LigneInscription, String> niveauColumn;
    @FXML private TableColumn<LigneInscription, String> dateColumn;
    @FXML private TableColumn<LigneInscription, Void> actionsColumn;

    private final InscriptionService inscriptionService = new InscriptionService();
    private final EleveService eleveService = new EleveService();

    private User currentUser;

    @FXML
    public void initialize() {
        // Les lignes sont des records : on utilise des lambdas plutôt que PropertyValueFactory
        nomColumn.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().eleve().getNom()));
        prenomColumn.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().eleve().getPrenom()));
        niveauColumn.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().eleve().getNiveau()));
        dateColumn.setCellValueFactory(cd -> new SimpleStringProperty(
                cd.getValue().inscription().getDateInscription() == null ? "Non renseignée"
                        : cd.getValue().inscription().getDateInscription().format(DATE_FORMAT)));

        configureActionsColumn();

        eleveCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(Eleve eleve) {
                return eleve == null ? "" : eleve.getNomComplet();
            }

            @Override
            public Eleve fromString(String string) {
                return null;
            }
        });

        coursFilter.valueProperty().addListener((observable, oldValue, newValue) -> loadInscriptions());
    }

    /** Appelé par MainViewController après le chargement de la page. */
    public void setCurrentUser(User currentUser) {
        this.currentUser = currentUser;

        boolean canWrite = canWrite();
        inscriptionBar.setVisible(canWrite);
        inscriptionBar.setManaged(canWrite);

        loadCours();
        if (canWrite) {
            loadEleves();
        }
        inscriptionsTable.refresh();
    }

    // Seuls ADMIN et SECRETAIRE peuvent inscrire / annuler (ENSEIGNANT = lecture seule)
    private boolean canWrite() {
        return currentUser != null
                && ("ADMIN".equals(currentUser.getRole())
                || "SECRETAIRE".equals(currentUser.getRole()));
    }

    private void configureActionsColumn() {
        actionsColumn.setCellFactory(column -> new TableCell<>() {

            private final Button cancelButton = new Button("Annuler");

            {
                cancelButton.getStyleClass().add("deactivate-button");
                cancelButton.setOnAction(event -> {
                    LigneInscription selected = getTableView().getItems().get(getIndex());
                    handleCancel(selected);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);

                if (empty || !canWrite() || getIndex() >= getTableView().getItems().size()) {
                    setGraphic(null);
                } else {
                    HBox buttons = new HBox(5, cancelButton);
                    buttons.setAlignment(Pos.CENTER);
                    setGraphic(buttons);
                }
            }
        });
    }

    private void loadCours() {
        new UiJob().read(coursFilter, () -> inscriptionService.listerCoursAccessibles(currentUser), cours -> {
            coursFilter.setItems(FXCollections.observableArrayList(cours));

            if (cours.isEmpty()) {
                loadInscriptions();
            } else {
                coursFilter.setValue(cours.get(0));
            }
        }, error -> showError("Impossible de charger les cours."));
    }

    private void loadEleves() {
        new UiJob().read(eleveCombo, () -> eleveService.search("", ""),
                rows -> eleveCombo.getItems().setAll(rows), error -> showError("Impossible de charger les élèves."));
    }

    private final UiJob roster = new UiJob();
    private record Roster(List<LigneInscription> rows, int capacity) {}

    private void loadInscriptions() {

        CoursOption cours = coursFilter.getValue();

        if (cours == null) {
            inscriptionsTable.setItems(FXCollections.observableArrayList());
            countLabel.setText("0 inscrit");
            placesLabel.setText("");
            return;
        }

        countLabel.setText("Chargement…");
        placesLabel.setText("");
        inscriptionsTable.getItems().clear();
        roster.read(inscriptionsTable, () -> new Roster(inscriptionService.listerLignesParCours(cours.id()),
                inscriptionService.capaciteMax(cours.id())), result -> {
            if (cours != coursFilter.getValue()) return;
            var lignes = result.rows();
            inscriptionsTable.setItems(FXCollections.observableArrayList(lignes));

            int count = lignes.size();
            countLabel.setText(count + (count <= 1 ? " inscrit" : " inscrits"));

            int capacite = result.capacity();
            boolean complet = count >= capacite;

            placesLabel.setText(count + " / " + capacite + " places occupées"
                    + (complet ? " (cours complet)" : ""));
            placesLabel.getStyleClass().remove("complet");
            if (complet) {
                placesLabel.getStyleClass().add("complet");
            }

        }, error -> countLabel.setText("Erreur lors du chargement des inscriptions"));
    }

    @FXML
    private void handleInscrire() {

        Window owner = inscriptionsTable.getScene().getWindow();

        CoursOption cours = coursFilter.getValue();
        Eleve eleve = eleveCombo.getValue();

        if (cours == null || eleve == null) {
            CustomDialog.showInfo(owner, "Inscription", "Choisissez un cours et un élève.");
            return;
        }

        UiJob.change(inscriptionsTable.getParent(), () -> inscriptionService.inscrire(currentUser, eleve.getId(), cours.id()), () -> {
            eleveCombo.setValue(null);
            loadInscriptions();
        });
    }

    private void handleCancel(LigneInscription ligne) {

        Window owner = inscriptionsTable.getScene().getWindow();

        Alert confirm = new AtelierAlert(Alert.AlertType.CONFIRMATION);
        confirm.initOwner(owner);
        confirm.setTitle("Annuler une inscription");
        confirm.setHeaderText(null);
        confirm.setContentText(
                "Voulez-vous vraiment annuler l'inscription de " + ligne.eleve().getNomComplet() + " ?"
        );

        Optional<ButtonType> result = confirm.showAndWait();

        if (result.isEmpty() || result.get() != ButtonType.OK) {
            return;
        }

        UiJob.change(inscriptionsTable.getParent(), () -> inscriptionService.annuler(currentUser, ligne.inscription().getId()), () -> {
            loadInscriptions();
        });
    }

    private void showError(String message) {
        Alert alert = new AtelierAlert(Alert.AlertType.ERROR);
        alert.setTitle("Inscriptions");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
