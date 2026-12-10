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

import ma.ensam.gestioncentre.model.Enseignant;
import ma.ensam.gestioncentre.model.User;
import ma.ensam.gestioncentre.service.EnseignantService;
import ma.ensam.gestioncentre.util.CustomDialog;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class EnseignantController {

    @FXML private VBox pageRoot;

    @FXML private TextField searchField;
    @FXML private Button addEnseignantButton;

    @FXML private Label enseignantCountLabel;

    @FXML private TableView<Enseignant> enseignantsTable;

    @FXML private TableColumn<Enseignant, String> nomColumn;
    @FXML private TableColumn<Enseignant, String> emailColumn;
    @FXML private TableColumn<Enseignant, Void> actionsColumn;

    private final EnseignantService enseignantService = new EnseignantService();

    private User currentUser;

    @FXML
    public void initialize() {
        configureTable();

        searchField.textProperty().addListener(
                (observable, oldValue, newValue) -> loadEnseignants()
        );

        loadEnseignants();
    }

    /** Appelé par MainViewController ou par une autre page du module. */
    public void setCurrentUser(User currentUser) {
        this.currentUser = currentUser;

        boolean canWrite = canWrite();
        addEnseignantButton.setVisible(canWrite);
        addEnseignantButton.setManaged(canWrite);

        enseignantsTable.refresh();
    }

    // Seuls ADMIN et SECRETAIRE peuvent modifier (ENSEIGNANT = lecture seule)
    private boolean canWrite() {
        return currentUser != null
                && ("ADMIN".equals(currentUser.getRole())
                || "SECRETAIRE".equals(currentUser.getRole()));
    }

    private void configureTable() {

        nomColumn.setCellValueFactory(new PropertyValueFactory<>("nom"));
        emailColumn.setCellValueFactory(new PropertyValueFactory<>("email"));

        actionsColumn.setMinWidth(330);
        actionsColumn.setPrefWidth(330);

        actionsColumn.setCellFactory(column -> new TableCell<>() {

            private final Button matieresButton = new Button("Matières");
            private final Button editButton = new Button("Modifier");
            private final Button deleteButton = new Button("Supprimer");

            {
                matieresButton.getStyleClass().add("reset-button");
                editButton.getStyleClass().add("edit-button");
                deleteButton.getStyleClass().add("deactivate-button");

                matieresButton.setOnAction(event -> {
                    Enseignant selected = getTableView().getItems().get(getIndex());
                    openMatieresDialog(selected);
                });

                editButton.setOnAction(event -> {
                    Enseignant selected = getTableView().getItems().get(getIndex());
                    openForm(selected);
                });

                deleteButton.setOnAction(event -> {
                    Enseignant selected = getTableView().getItems().get(getIndex());
                    handleDelete(selected);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);

                if (empty || getIndex() >= getTableView().getItems().size()) {
                    setGraphic(null);
                } else {
                    // ENSEIGNANT : consultation des matières uniquement
                    HBox buttons = canWrite()
                            ? new HBox(5, matieresButton, editButton, deleteButton)
                            : new HBox(5, matieresButton);
                    buttons.setAlignment(Pos.CENTER);
                    setGraphic(buttons);
                }
            }
        });
    }

    private void loadEnseignants() {

        try {
            List<Enseignant> enseignants = enseignantService.search(searchField.getText());

            enseignantsTable.setItems(
                    FXCollections.observableArrayList(enseignants)
            );

            int count = enseignants.size();

            enseignantCountLabel.setText(
                    count + (count <= 1 ? " enseignant" : " enseignants")
            );

        } catch (SQLException e) {
            e.printStackTrace();
            enseignantCountLabel.setText("Erreur lors du chargement des enseignants");
        }
    }

    @FXML
    private void handleAddEnseignant() {
        openForm(null);
    }

    // Retour à la page des matières, dans la zone de contenu principale
    @FXML
    private void handleOpenMatieres() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/matieres-view.fxml")
            );

            Parent page = loader.load();

            MatiereController controller = loader.getController();
            controller.setCurrentUser(currentUser);

            Pane holder = (Pane) pageRoot.getParent();
            holder.getChildren().setAll(page);

        } catch (IOException e) {
            e.printStackTrace();
            showError("Impossible d'ouvrir la page des matières.");
        }
    }
        // Ouvre la page des cours dans la zone de contenu principale
    @FXML
    private void handleOpenCours() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/cours-view.fxml")
            );

            Parent page = loader.load();

            CoursController controller = loader.getController();
            controller.setCurrentUser(currentUser);

            Pane holder = (Pane) pageRoot.getParent();
            holder.getChildren().setAll(page);

        } catch (IOException e) {
            e.printStackTrace();
            showError("Impossible d'ouvrir la page des cours.");
        }
    }
    // Fenêtre d'attribution des matières d'un enseignant
    private void openMatieresDialog(Enseignant enseignant) {

        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/enseignant-matieres.fxml")
            );

            Parent root = loader.load();

            EnseignantMatieresController controller = loader.getController();
            controller.setContext(currentUser, enseignant);

            Stage dialog = new Stage();
            dialog.setTitle("Matières de " + enseignant.getNom());
            dialog.initModality(Modality.APPLICATION_MODAL);
            dialog.initOwner(enseignantsTable.getScene().getWindow());

            Scene scene = new Scene(root);
            scene.getStylesheets().add(
                    getClass().getResource("/css/main.css").toExternalForm()
            );

            dialog.setScene(scene);
            dialog.setResizable(false);
            dialog.showAndWait();

        } catch (IOException e) {
            e.printStackTrace();
            showError("Impossible d'ouvrir la fenêtre des matières.");
        }
    }

    // enseignant == null : ajout ; sinon : modification
    private void openForm(Enseignant enseignant) {

        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/enseignant-form.fxml")
            );

            Parent root = loader.load();

            EnseignantFormController controller = loader.getController();
            controller.setContext(currentUser, enseignant);

            Stage dialog = new Stage();
            dialog.setTitle(enseignant == null
                    ? "Ajouter un enseignant"
                    : "Modifier un enseignant");
            dialog.initModality(Modality.APPLICATION_MODAL);
            dialog.initOwner(enseignantsTable.getScene().getWindow());

            Scene scene = new Scene(root);
            scene.getStylesheets().add(
                    getClass().getResource("/css/main.css").toExternalForm()
            );

            dialog.setScene(scene);
            dialog.setResizable(false);
            dialog.showAndWait();

            loadEnseignants();

        } catch (IOException e) {
            e.printStackTrace();
            showError("Impossible d'ouvrir le formulaire.");
        }
    }

    private void handleDelete(Enseignant enseignant) {

        Window owner = enseignantsTable.getScene().getWindow();

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.initOwner(owner);
        confirm.setTitle("Supprimer un enseignant");
        confirm.setHeaderText(null);
        confirm.setContentText(
                "Voulez-vous vraiment supprimer l'enseignant " + enseignant.getNom() + " ?"
        );

        Optional<ButtonType> result = confirm.showAndWait();

        if (result.isEmpty() || result.get() != ButtonType.OK) {
            return;
        }

        try {
            enseignantService.deleteEnseignant(currentUser, enseignant.getId());

            loadEnseignants();

        } catch (IllegalArgumentException e) {

            CustomDialog.showInfo(owner, "Action impossible", e.getMessage());

        } catch (SQLException e) {
            e.printStackTrace();
            showError("Impossible de supprimer l'enseignant.");
        }
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Gestion des enseignants");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}