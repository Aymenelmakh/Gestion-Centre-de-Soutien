package ma.ensam.gestioncentre.controller;

import ma.ensam.gestioncentre.ui.UiJob;
import ma.ensam.gestioncentre.ui.AtelierMotion;
import ma.ensam.gestioncentre.ui.AtelierIcon;
import ma.ensam.gestioncentre.ui.AtelierAlert;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

import ma.ensam.gestioncentre.model.Cours;
import ma.ensam.gestioncentre.model.Enseignant;
import ma.ensam.gestioncentre.model.Matiere;
import ma.ensam.gestioncentre.model.User;
import ma.ensam.gestioncentre.service.CoursService;
import ma.ensam.gestioncentre.service.EnseignantService;
import ma.ensam.gestioncentre.service.MatiereService;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.Optional;

public class CoursController {

    // Entrées « tout » des filtres (id 0 = pas de filtre)
    private static final Matiere ALL_MATIERES = new Matiere(0, "Toutes les matières");
    private static final Enseignant ALL_ENSEIGNANTS =
            new Enseignant(0, "Tous les enseignants", null);

    @FXML private VBox pageRoot;

    @FXML private TextField searchField;
    @FXML private ComboBox<Matiere> matiereFilter;
    @FXML private ComboBox<Enseignant> enseignantFilter;
    @FXML private Button addCoursButton;

    @FXML private Label coursCountLabel;

    @FXML private TableView<Cours> coursTable;

    @FXML private TableColumn<Cours, String> intituleColumn;
    @FXML private TableColumn<Cours, String> matiereColumn;
    @FXML private TableColumn<Cours, String> enseignantColumn;
    @FXML private TableColumn<Cours, Integer> capaciteColumn;
    @FXML private TableColumn<Cours, BigDecimal> tarifColumn;
    @FXML private TableColumn<Cours, Void> actionsColumn;

    private final CoursService coursService = new CoursService();
    private final MatiereService matiereService = new MatiereService();
    private final EnseignantService enseignantService = new EnseignantService();

    private User currentUser;

    @FXML
    public void initialize() {
        configureTable();

        searchField.textProperty().addListener(
                (observable, oldValue, newValue) -> loadCours()
        );

        refreshFilters();
        matiereFilter.setOnAction(event -> loadCours());
        enseignantFilter.setOnAction(event -> loadCours());

        loadCours();
    }

    /** Appelé par une autre page du module après le chargement. */
    public void setCurrentUser(User currentUser) {
        this.currentUser = currentUser;

        boolean canWrite = canWrite();
        addCoursButton.setVisible(canWrite);
        addCoursButton.setManaged(canWrite);

        coursTable.refresh();
    }

    // Seuls ADMIN et SECRETAIRE peuvent modifier (ENSEIGNANT = lecture seule)
    private boolean canWrite() {
        return currentUser != null
                && ("ADMIN".equals(currentUser.getRole())
                || "SECRETAIRE".equals(currentUser.getRole()));
    }

    private void configureTable() {

        intituleColumn.setCellValueFactory(new PropertyValueFactory<>("intitule"));
        matiereColumn.setCellValueFactory(new PropertyValueFactory<>("matiereNom"));
        enseignantColumn.setCellValueFactory(new PropertyValueFactory<>("enseignantNom"));
        capaciteColumn.setCellValueFactory(new PropertyValueFactory<>("capaciteMax"));
        tarifColumn.setCellValueFactory(new PropertyValueFactory<>("tarif"));

        actionsColumn.setCellFactory(column -> new TableCell<>() {

            private final Button editButton = AtelierIcon.action("edit", "Modifier");
            private final Button deleteButton = AtelierIcon.action("trash", "Supprimer");

            {
                editButton.getStyleClass().add("edit-button");
                deleteButton.getStyleClass().add("deactivate-button");

                editButton.setOnAction(event -> {
                    Cours selected = getTableView().getItems().get(getIndex());
                    openForm(selected);
                });

                deleteButton.setOnAction(event -> {
                    Cours selected = getTableView().getItems().get(getIndex());
                    handleDelete(selected);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);

                if (empty || getIndex() >= getTableView().getItems().size() || !canWrite()) {
                    setGraphic(null);
                } else {
                    HBox buttons = new HBox(5, editButton, deleteButton);
                    buttons.setAlignment(Pos.CENTER);
                    setGraphic(buttons);
                }
            }
        });
    }

    // Remplit les deux filtres à partir de la base
    private void refreshFilters() {
        new UiJob().read(matiereFilter, matiereService::findAll, rows -> {
            matiereFilter.getItems().setAll(ALL_MATIERES);
            matiereFilter.getItems().addAll(rows);
            matiereFilter.setValue(ALL_MATIERES);
        }, error -> matiereFilter.setPromptText("Matières indisponibles"));
        new UiJob().read(enseignantFilter, enseignantService::findAll, rows -> {
            enseignantFilter.getItems().setAll(ALL_ENSEIGNANTS);
            enseignantFilter.getItems().addAll(rows);
            enseignantFilter.setValue(ALL_ENSEIGNANTS);
        }, error -> enseignantFilter.setPromptText("Enseignants indisponibles"));
    }

    private final UiJob results = new UiJob();

    private void loadCours() {
        String term = searchField.getText();
        int matiereId = matiereFilter.getValue() == null ? 0 : matiereFilter.getValue().getId();
        int enseignantId = enseignantFilter.getValue() == null ? 0 : enseignantFilter.getValue().getId();
        coursCountLabel.setText("Chargement…");
        results.submit(coursTable, !term.isEmpty(), () -> coursService.search(term, matiereId, enseignantId), rows -> {
            coursTable.setItems(FXCollections.observableArrayList(rows));
            coursTable.sort();
            coursCountLabel.setText(rows.size() + " cours");
        }, error -> coursCountLabel.setText("Chargement impossible"));
    }

    @FXML
    private void handleAddCours() {
        openForm(null);
    }

    @FXML
    private void handleOpenMatieres() {
        ((MainViewController) pageRoot.getProperties().get("router")).open("matieres-view");
    }

    @FXML
    private void handleOpenEnseignants() {
        ((MainViewController) pageRoot.getProperties().get("router")).open("enseignants-view");
    }

    // cours == null : ajout ; sinon : modification
    private void openForm(Cours cours) {

        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/cours-form.fxml")
            );

            Parent root = loader.load();

            CoursFormController controller = loader.getController();
            controller.setContext(currentUser, cours);

            Stage dialog = new Stage();
            dialog.setTitle(cours == null ? "Ajouter un cours" : "Modifier un cours");
            dialog.initModality(Modality.APPLICATION_MODAL);
            dialog.initOwner(coursTable.getScene().getWindow());

            Scene scene = new Scene(root);
            scene.getStylesheets().add(
                    getClass().getResource("/css/main.css").toExternalForm()
            );

            dialog.setScene(scene);
            dialog.setResizable(false);
            AtelierMotion.showForm(dialog);

            loadCours();

        } catch (IOException e) {
            e.printStackTrace();
            showError("Impossible d'ouvrir le formulaire.");
        }
    }

    private void handleDelete(Cours cours) {

        Window owner = coursTable.getScene().getWindow();

        Alert confirm = new AtelierAlert(Alert.AlertType.CONFIRMATION);
        confirm.initOwner(owner);
        confirm.setTitle("Supprimer un cours");
        confirm.setHeaderText(null);
        confirm.setContentText(
                "Voulez-vous vraiment supprimer le cours " + cours.getIntitule() + " ?"
        );

        Optional<ButtonType> result = confirm.showAndWait();

        if (result.isEmpty() || result.get() != ButtonType.OK) {
            return;
        }

        UiJob.change(pageRoot, () -> coursService.deleteCours(currentUser, cours.getId()), () -> {
            loadCours();
        });
    }

    private void showError(String message) {
        Alert alert = new AtelierAlert(Alert.AlertType.ERROR);
        alert.setTitle("Gestion des cours");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
