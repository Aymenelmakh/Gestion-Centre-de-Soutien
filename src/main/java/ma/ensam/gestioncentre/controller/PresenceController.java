package ma.ensam.gestioncentre.controller;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.stage.Window;
import javafx.util.StringConverter;
import javafx.scene.control.Button;

import ma.ensam.gestioncentre.model.AlerteAbsence;
import ma.ensam.gestioncentre.model.CoursOption;
import ma.ensam.gestioncentre.model.LignePresence;
import ma.ensam.gestioncentre.model.Seance;
import ma.ensam.gestioncentre.model.StatutPresence;
import ma.ensam.gestioncentre.model.User;
import ma.ensam.gestioncentre.service.InscriptionService;
import ma.ensam.gestioncentre.service.PresenceService;
import ma.ensam.gestioncentre.util.CustomDialog;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class PresenceController {

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("EEEE dd/MM/yyyy", Locale.FRENCH);

    @FXML private ComboBox<CoursOption> coursFilter;
    @FXML private ComboBox<Seance> seanceFilter;

    @FXML private HBox generationBar;
    @FXML private DatePicker debutPicker;
    @FXML private DatePicker finPicker;

    @FXML private Label countLabel;

    @FXML private TableView<LignePresence> presenceTable;
    @FXML private TableColumn<LignePresence, String> nomColumn;
    @FXML private TableColumn<LignePresence, String> prenomColumn;
    @FXML private TableColumn<LignePresence, Void> statutColumn;
    @FXML private TableColumn<LignePresence, Void> alerteColumn;
    @FXML private Button toutPresentButton;
    @FXML private Button enregistrerButton;

    private boolean seanceAVenir = false;

    private final InscriptionService inscriptionService = new InscriptionService();
    private final PresenceService presenceService = new PresenceService();

    // Statuts choisis à l'écran (eleveId -> statut), envoyés au service par « Enregistrer »
    private final Map<Integer, StatutPresence> saisies = new HashMap<>();
    // eleveId -> nombre d'absences non excusées, pour les élèves en alerte dans le cours choisi
    private final Map<Integer, Integer> alertes = new HashMap<>();

    private User currentUser;

    @FXML
    public void initialize() {
        nomColumn.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().eleve().getNom()));
        prenomColumn.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().eleve().getPrenom()));

        configureStatutColumn();
        configureAlerteColumn();

        seanceFilter.setConverter(new StringConverter<>() {
            @Override
            public String toString(Seance seance) {
                return seance == null ? "" : seance.getDate().format(DATE_FORMAT);
            }

            @Override
            public Seance fromString(String string) {
                return null;
            }
        });

        coursFilter.valueProperty().addListener((observable, oldValue, newValue) -> loadSeances());
        seanceFilter.valueProperty().addListener((observable, oldValue, newValue) -> loadFeuille());
    }

    /** Appelé par MainViewController après le chargement de la page. */
    public void setCurrentUser(User currentUser) {
        this.currentUser = currentUser;

        // La génération des séances est réservée à ADMIN et SECRETAIRE
        boolean canGenerate = currentUser != null
                && ("ADMIN".equals(currentUser.getRole())
                || "SECRETAIRE".equals(currentUser.getRole()));
        generationBar.setVisible(canGenerate);
        generationBar.setManaged(canGenerate);

        loadCours();
    }

    private void configureStatutColumn() {
        statutColumn.setCellFactory(column -> new TableCell<>() {

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);

                if (empty || getIndex() >= getTableView().getItems().size()) {
                    setGraphic(null);
                    return;
                }

                int eleveId = getTableView().getItems().get(getIndex()).eleve().getId();

                ToggleGroup group = new ToggleGroup();
                HBox box = new HBox(5);
                box.setAlignment(Pos.CENTER_LEFT);

                for (StatutPresence statut : StatutPresence.values()) {
                    ToggleButton button = new ToggleButton(statut.getLibelle());
                    button.getStyleClass().addAll("statut-toggle", statut.name().toLowerCase());
                    button.setToggleGroup(group);
                    button.setSelected(saisies.get(eleveId) == statut);
                    button.setDisable(seanceAVenir);

                    button.setOnAction(event -> {
                        if (button.isSelected()) {
                            saisies.put(eleveId, statut);
                        } else {
                            saisies.remove(eleveId);
                        }
                    });

                    box.getChildren().add(button);
                }

                setGraphic(box);
            }
        });
    }

    private void configureAlerteColumn() {
        alerteColumn.setCellFactory(column -> new TableCell<>() {

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);

                if (empty || getIndex() >= getTableView().getItems().size()) {
                    setGraphic(null);
                    return;
                }

                Integer absences = alertes.get(getTableView().getItems().get(getIndex()).eleve().getId());

                if (absences == null) {
                    setGraphic(null);
                } else {
                    Label label = new Label(absences + " absences");
                    label.getStyleClass().add("alerte-label");
                    setGraphic(label);
                }
            }
        });
    }

    private void loadCours() {
        try {
            List<CoursOption> cours = inscriptionService.listerCoursAccessibles(currentUser);
            coursFilter.setItems(FXCollections.observableArrayList(cours));

            if (cours.isEmpty()) {
                loadSeances();
            } else {
                coursFilter.setValue(cours.get(0));
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showError("Impossible de charger les cours.");
        }
    }

    private void loadSeances() {

        CoursOption cours = coursFilter.getValue();

        // Vide la séance choisie (déclenche loadFeuille, qui vide le tableau)
        seanceFilter.setValue(null);

        if (cours == null) {
            seanceFilter.setItems(FXCollections.observableArrayList());
            return;
        }

        try {
            List<Seance> seances = presenceService.listerSeances(currentUser, cours.id());
            seanceFilter.setItems(FXCollections.observableArrayList(seances));

            loadAlertes(cours.id());

            if (seances.isEmpty()) {
                loadFeuille();
            } else {
                seanceFilter.setValue(seanceParDefaut(seances));
            }

        } catch (IllegalArgumentException e) {
            CustomDialog.showInfo(owner(), "Action impossible", e.getMessage());
        } catch (SQLException e) {
            e.printStackTrace();
            showError("Impossible de charger les séances.");
        }
    }

    // Dernière séance déjà passée (ou aujourd'hui) ; sinon la première à venir
    private Seance seanceParDefaut(List<Seance> seances) {
        Seance choisie = seances.get(0);
        for (Seance seance : seances) {
            if (!seance.getDate().isAfter(LocalDate.now())) {
                choisie = seance;
            }
        }
        return choisie;
    }

    private void loadAlertes(int coursId) throws SQLException {
        alertes.clear();
        for (AlerteAbsence alerte : presenceService.alertes()) {
            if (alerte.coursId() == coursId) {
                alertes.put(alerte.eleveId(), alerte.nbAbsences());
            }
        }
    }

    private void loadFeuille() {

        Seance seance = seanceFilter.getValue();
        saisies.clear();
        seanceAVenir = seance != null && seance.getDate().isAfter(LocalDate.now());
        boolean saisieImpossible = seance == null || seanceAVenir;
        toutPresentButton.setDisable(saisieImpossible);
        enregistrerButton.setDisable(saisieImpossible);

        if (seance == null) {
            presenceTable.setItems(FXCollections.observableArrayList());
            countLabel.setText("0 élève");
            return;
        }

        try {
            List<LignePresence> lignes = presenceService.listerFeuille(currentUser, seance.getId());

            for (LignePresence ligne : lignes) {
                if (ligne.statut() != null) {
                    saisies.put(ligne.eleve().getId(), ligne.statut());
                }
            }

            presenceTable.setItems(FXCollections.observableArrayList(lignes));

            int count = lignes.size();
            countLabel.setText(count + (count <= 1 ? " élève" : " élèves")
                      + (seanceAVenir ? " · séance à venir : pointage impossible" : ""));

        } catch (IllegalArgumentException e) {
            CustomDialog.showInfo(owner(), "Action impossible", e.getMessage());
        } catch (SQLException e) {
            e.printStackTrace();
            countLabel.setText("Erreur lors du chargement de la feuille");
        }
    }

    @FXML
    private void handleGenerer() {

        CoursOption cours = coursFilter.getValue();
        LocalDate debut = debutPicker.getValue();
        LocalDate fin = finPicker.getValue();

        if (cours == null || debut == null || fin == null) {
            CustomDialog.showInfo(owner(), "Séances", "Choisissez un cours et une période (du / au).");
            return;
        }

        try {
            int crees = presenceService.genererSeancesCours(currentUser, cours.id(), debut, fin);

            loadSeances();

            CustomDialog.showInfo(owner(), "Séances",
                    crees + (crees <= 1 ? " séance créée." : " séances créées."));

        } catch (IllegalArgumentException e) {

            CustomDialog.showInfo(owner(), "Action impossible", e.getMessage());

        } catch (SQLException e) {
            e.printStackTrace();
            showError("Impossible de générer les séances.");
        }
    }

    @FXML
    private void handleToutPresent() {
        if (seanceAVenir) {
            return;
        }
        for (LignePresence ligne : presenceTable.getItems()) {
            saisies.put(ligne.eleve().getId(), StatutPresence.PRESENT);
        }
        presenceTable.refresh();
    }

    @FXML
    private void handleEnregistrer() {

        Seance seance = seanceFilter.getValue();
        CoursOption cours = coursFilter.getValue();

        if (seance == null || cours == null) {
            CustomDialog.showInfo(owner(), "Présences", "Choisissez un cours et une séance.");
            return;
        }

        try {
            presenceService.saisirPresences(currentUser, seance.getId(), new HashMap<>(saisies));

            loadAlertes(cours.id());
            loadFeuille();

            CustomDialog.showInfo(owner(), "Présences", "Présences enregistrées.");

        } catch (IllegalArgumentException e) {

            CustomDialog.showInfo(owner(), "Action impossible", e.getMessage());

        } catch (SQLException e) {
            e.printStackTrace();
            showError("Impossible d'enregistrer les présences.");
        }
    }

    private Window owner() {
        return presenceTable.getScene().getWindow();
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Présences");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
