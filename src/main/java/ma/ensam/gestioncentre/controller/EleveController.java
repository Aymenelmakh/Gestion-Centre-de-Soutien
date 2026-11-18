package ma.ensam.gestioncentre.controller;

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
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

import ma.ensam.gestioncentre.model.Eleve;
import ma.ensam.gestioncentre.model.User;
import ma.ensam.gestioncentre.service.EleveService;
import ma.ensam.gestioncentre.util.CustomDialog;

import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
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

    private void configureTable() {

        nomColumn.setCellValueFactory(
                new PropertyValueFactory<>("nom")
        );

        prenomColumn.setCellValueFactory(
                new PropertyValueFactory<>("prenom")
        );

        niveauColumn.setCellValueFactory(
                new PropertyValueFactory<>("niveau")
        );

        actionsColumn.setMinWidth(330);
        actionsColumn.setPrefWidth(330);

        actionsColumn.setCellFactory(column -> new TableCell<>() {

            private final Button parentsButton = new Button("Parents");
            private final Button editButton = new Button("Modifier");
            private final Button deleteButton = new Button("Supprimer");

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
    private void refreshNiveaux() {

        String previous = niveauFilter.getValue();

        try {
            List<String> items = new ArrayList<>();
            items.add(ALL_LEVELS);
            items.addAll(eleveService.findNiveaux());

            niveauFilter.setItems(FXCollections.observableArrayList(items));

            if (previous != null && items.contains(previous)) {
                niveauFilter.setValue(previous);
            } else {
                niveauFilter.setValue(ALL_LEVELS);
            }

        } catch (SQLException e) {
            e.printStackTrace();
            niveauFilter.setItems(
                    FXCollections.observableArrayList(ALL_LEVELS)
            );
            niveauFilter.setValue(ALL_LEVELS);
        }
    }

    private void loadEleves() {

        try {
            String selected = niveauFilter.getValue();
            String niveau = (selected == null || ALL_LEVELS.equals(selected))
                    ? ""
                    : selected;

            List<Eleve> eleves = eleveService.search(
                    searchField.getText(),
                    niveau
            );

            elevesTable.setItems(
                    FXCollections.observableArrayList(eleves)
            );

            int count = eleves.size();

            eleveCountLabel.setText(
                    count + (count <= 1 ? " élève" : " élèves")
            );

        } catch (SQLException e) {
            e.printStackTrace();
            eleveCountLabel.setText("Erreur lors du chargement des élèves");
        }
    }

    @FXML
    private void handleAddEleve() {
        openForm(null);
    }

    // Ouvre la page de gestion des parents dans la zone de contenu principale
    @FXML
    private void handleOpenParents() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/parents-view.fxml")
            );

            Parent page = loader.load();

            ParentController controller = loader.getController();
            controller.setCurrentUser(currentUser);

            Pane holder = (Pane) pageRoot.getParent();
            holder.getChildren().setAll(page);

        } catch (IOException e) {
            e.printStackTrace();
            showError("Impossible d'ouvrir la page des parents.");
        }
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
            dialog.showAndWait();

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
            dialog.showAndWait();

            refreshNiveaux();
            loadEleves();

        } catch (IOException e) {
            e.printStackTrace();
            showError("Impossible d'ouvrir le formulaire.");
        }
    }

    private void handleDelete(Eleve eleve) {

        Window owner = elevesTable.getScene().getWindow();

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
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

        try {
            eleveService.deleteEleve(currentUser, eleve.getId());

            refreshNiveaux();
            loadEleves();

        } catch (IllegalArgumentException e) {

            CustomDialog.showInfo(owner, "Action impossible", e.getMessage());

        } catch (SQLException e) {
            e.printStackTrace();
            showError("Impossible de supprimer l'élève.");
        }
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Gestion des élèves");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
