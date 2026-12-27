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

import ma.ensam.gestioncentre.model.Eleve;
import ma.ensam.gestioncentre.model.User;
import ma.ensam.gestioncentre.service.EleveService;

import java.io.IOException;
import java.util.Optional;

public class EleveController {

    private static final String ALL_LEVELS = "Tous les niveaux";

    @FXML private VBox pageRoot;

    @FXML private TextField searchField;
    @FXML private ComboBox<String> niveauFilter;
    @FXML private Button addEleveButton;

    @FXML private Label eleveCountLabel;

    @FXML private TableView<Eleve> elevesTable;

    @FXML private TableColumn<Eleve, String> nomColumn;
    @FXML private TableColumn<Eleve, String> prenomColumn;
    @FXML private TableColumn<Eleve, String> niveauColumn;
    @FXML private TableColumn<Eleve, Void> actionsColumn;

    private final EleveService eleveService = new EleveService();

    private User currentUser;

    @FXML
    public void initialize() {
        configureTable();

        searchField.textProperty().addListener(
                (observable, oldValue, newValue) -> loadEleves()
        );

        refreshNiveaux();
        niveauFilter.setOnAction(event -> loadEleves());

        loadEleves();
    }

    /** Appelé par MainViewController après le chargement de la page. */
    public void setCurrentUser(User currentUser) {
        this.currentUser = currentUser;

        boolean canWrite = canWrite();
        addEleveButton.setVisible(canWrite);
        addEleveButton.setManaged(canWrite);

        elevesTable.refresh();
    }

    // Seuls ADMIN et SECRETAIRE peuvent modifier (ENSEIGNANT = lecture seule)
    private boolean canWrite() {
        return currentUser != null
                && ("ADMIN".equals(currentUser.getRole())
                || "SECRETAIRE".equals(currentUser.getRole()));
    }

    @FXML private ma.ensam.gestioncentre.ui.PersonPanel profile;

    private void configureTable() {
        profile.connect(elevesTable, Eleve::getNomComplet, Eleve::getNiveau, "Parents liés", this::openParentsDialog);

        nomColumn.setCellValueFactory(
                new PropertyValueFactory<>("nom")
        );

        prenomColumn.setCellValueFactory(
                new PropertyValueFactory<>("prenom")
        );

        niveauColumn.setCellValueFactory(
                new PropertyValueFactory<>("niveau")
        );

        actionsColumn.setMinWidth(186);
        actionsColumn.setPrefWidth(186);

        actionsColumn.setCellFactory(column -> new TableCell<>() {

            private final Button parentsButton = new Button("Parents");
            private final Button editButton = AtelierIcon.action("edit", "Modifier");
            private final Button deleteButton = AtelierIcon.action("trash", "Supprimer");

            {
                parentsButton.getStyleClass().add("reset-button");
                editButton.getStyleClass().add("edit-button");
                deleteButton.getStyleClass().add("deactivate-button");

                parentsButton.setOnAction(event -> {
                    Eleve selected = getTableView().getItems().get(getIndex());
                    openParentsDialog(selected);
                });

                editButton.setOnAction(event -> {
                    Eleve selected = getTableView().getItems().get(getIndex());
                    openForm(selected);
                });

                deleteButton.setOnAction(event -> {
                    Eleve selected = getTableView().getItems().get(getIndex());
                    handleDelete(selected);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);

                if (empty || getIndex() >= getTableView().getItems().size()) {
                    setGraphic(null);
                } else {
                    // ENSEIGNANT : consultation des parents uniquement
                    HBox buttons = canWrite()
                            ? new HBox(5, parentsButton, editButton, deleteButton)
                            : new HBox(5, parentsButton);
                    buttons.setAlignment(Pos.CENTER);
                    setGraphic(buttons);
                }
            }
        });
    }

    // Remplit la liste des niveaux du filtre à partir de la base
    private final UiJob levels = new UiJob();

    private void refreshNiveaux() {
        levels.read(niveauFilter, eleveService::findNiveaux, values -> {
            String previous = niveauFilter.getValue();
            niveauFilter.getItems().setAll(ALL_LEVELS);
            niveauFilter.getItems().addAll(values);
            niveauFilter.setValue(previous != null && values.contains(previous) ? previous : ALL_LEVELS);
        }, error -> niveauFilter.setPromptText("Niveaux indisponibles"));
    }

    private final UiJob results = new UiJob();

    private void loadEleves() {
        String term = searchField.getText();
        String niveau = ALL_LEVELS.equals(niveauFilter.getValue()) || niveauFilter.getValue() == null ? "" : niveauFilter.getValue();
        eleveCountLabel.setText("Chargement…");
        results.submit(elevesTable, !term.isEmpty(), () -> eleveService.search(term, niveau), rows -> {
            elevesTable.setItems(FXCollections.observableArrayList(rows));
            elevesTable.sort();
            if (!rows.isEmpty()) elevesTable.getSelectionModel().selectFirst();
            eleveCountLabel.setText(rows.size() + " élève" + (rows.size() > 1 ? "s" : ""));
        }, error -> eleveCountLabel.setText("Chargement impossible"));
    }

    @FXML
    private void handleAddEleve() {
        openForm(null);
    }

    // Ouvre la page de gestion des parents dans la zone de contenu principale
    @FXML
    private void handleOpenParents() {
        ((MainViewController) pageRoot.getProperties().get("router")).open("parents-view");
    }

    // Fenêtre des parents d'un élève (lier, délier, payeur, créer)
    private void openParentsDialog(Eleve eleve) {

        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/eleve-parents.fxml")
            );

            Parent root = loader.load();

            EleveParentsController controller = loader.getController();
            controller.setContext(currentUser, eleve);

            Stage dialog = new Stage();
            dialog.setTitle("Parents de " + eleve.getNomComplet());
            dialog.initModality(Modality.APPLICATION_MODAL);
            dialog.initOwner(elevesTable.getScene().getWindow());

            Scene scene = new Scene(root);
            scene.getStylesheets().add(
                    getClass().getResource("/css/main.css").toExternalForm()
            );

            dialog.setScene(scene);
            dialog.setResizable(false);
            AtelierMotion.showForm(dialog);

        } catch (IOException e) {
            e.printStackTrace();
            showError("Impossible d'ouvrir la fenêtre des parents.");
        }
    }

    // eleve == null : ajout ; sinon : modification
    private void openForm(Eleve eleve) {

        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/eleve-form.fxml")
            );

            Parent root = loader.load();

            EleveFormController controller = loader.getController();
            controller.setContext(currentUser, eleve);

            Stage dialog = new Stage();
            dialog.setTitle(eleve == null
                    ? "Ajouter un élève"
                    : "Modifier un élève");
            dialog.initModality(Modality.APPLICATION_MODAL);

            Window owner = elevesTable.getScene().getWindow();
            dialog.initOwner(owner);

            Scene scene = new Scene(root);
            scene.getStylesheets().add(
                    getClass().getResource("/css/main.css").toExternalForm()
            );

            dialog.setScene(scene);
            dialog.setResizable(false);
            AtelierMotion.showForm(dialog);

            refreshNiveaux();
            loadEleves();

        } catch (IOException e) {
            e.printStackTrace();
            showError("Impossible d'ouvrir le formulaire.");
        }
    }

    private void handleDelete(Eleve eleve) {

        Window owner = elevesTable.getScene().getWindow();

        Alert confirm = new AtelierAlert(Alert.AlertType.CONFIRMATION);
        confirm.initOwner(owner);
        confirm.setTitle("Supprimer un élève");
        confirm.setHeaderText(null);
        confirm.setContentText(
                "Voulez-vous vraiment supprimer " + eleve.getNomComplet() + " ?"
        );

        Optional<ButtonType> result = confirm.showAndWait();

        if (result.isEmpty() || result.get() != ButtonType.OK) {
            return;
        }

        UiJob.change(pageRoot, () -> eleveService.deleteEleve(currentUser, eleve.getId()), () -> {
            refreshNiveaux();
            loadEleves();
        });
    }

    private void showError(String message) {
        Alert alert = new AtelierAlert(Alert.AlertType.ERROR);
        alert.setTitle("Gestion des élèves");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
