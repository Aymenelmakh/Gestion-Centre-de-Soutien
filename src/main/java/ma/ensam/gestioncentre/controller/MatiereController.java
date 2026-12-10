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
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;

import ma.ensam.gestioncentre.model.Matiere;
import ma.ensam.gestioncentre.model.User;
import ma.ensam.gestioncentre.service.MatiereService;
import ma.ensam.gestioncentre.util.CustomDialog;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class MatiereController {

    @FXML private TextField searchField;
    @FXML private Button addMatiereButton;

    @FXML private Label matiereCountLabel;

    @FXML private TableView<Matiere> matieresTable;
    @FXML private VBox pageRoot;
    @FXML private TableColumn<Matiere, String> nomColumn;
    @FXML private TableColumn<Matiere, Void> actionsColumn;

    private final MatiereService matiereService = new MatiereService();

    private User currentUser;

    @FXML
    public void initialize() {
        configureTable();

        searchField.textProperty().addListener(
                (observable, oldValue, newValue) -> loadMatieres()
        );

        loadMatieres();
    }

    /** Appelé par MainViewController après le chargement de la page. */
    public void setCurrentUser(User currentUser) {
        this.currentUser = currentUser;

        boolean canWrite = canWrite();
        addMatiereButton.setVisible(canWrite);
        addMatiereButton.setManaged(canWrite);

        matieresTable.refresh();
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

        actionsColumn.setCellFactory(column -> new TableCell<>() {

            private final Button editButton = new Button("Modifier");
            private final Button deleteButton = new Button("Supprimer");

            {
                editButton.getStyleClass().add("edit-button");
                deleteButton.getStyleClass().add("deactivate-button");

                editButton.setOnAction(event -> {
                    Matiere selected = getTableView().getItems().get(getIndex());
                    openForm(selected);
                });

                deleteButton.setOnAction(event -> {
                    Matiere selected = getTableView().getItems().get(getIndex());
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

    private void loadMatieres() {

        try {
            List<Matiere> matieres = matiereService.search(searchField.getText());

            matieresTable.setItems(
                    FXCollections.observableArrayList(matieres)
            );

            int count = matieres.size();

            matiereCountLabel.setText(
                    count + (count <= 1 ? " matière" : " matières")
            );

        } catch (SQLException e) {
            e.printStackTrace();
            matiereCountLabel.setText("Erreur lors du chargement des matières");
        }
    }
        // Ouvre la page des enseignants dans la zone de contenu principale
    @FXML
    private void handleOpenEnseignants() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/enseignants-view.fxml")
            );

            Parent page = loader.load();

            EnseignantController controller = loader.getController();
            controller.setCurrentUser(currentUser);

            Pane holder = (Pane) pageRoot.getParent();
            holder.getChildren().setAll(page);

        } catch (IOException e) {
            e.printStackTrace();
            showError("Impossible d'ouvrir la page des enseignants.");
        }
    }
    @FXML
    private void handleAddMatiere() {
        openForm(null);
    }

    // matiere == null : ajout ; sinon : modification
    private void openForm(Matiere matiere) {

        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/matiere-form.fxml")
            );

            Parent root = loader.load();

            MatiereFormController controller = loader.getController();
            controller.setContext(currentUser, matiere);

            Stage dialog = new Stage();
            dialog.setTitle(matiere == null
                    ? "Ajouter une matière"
                    : "Modifier une matière");
            dialog.initModality(Modality.APPLICATION_MODAL);
            dialog.initOwner(matieresTable.getScene().getWindow());

            Scene scene = new Scene(root);
            scene.getStylesheets().add(
                    getClass().getResource("/css/main.css").toExternalForm()
            );

            dialog.setScene(scene);
            dialog.setResizable(false);
            dialog.showAndWait();

            loadMatieres();

        } catch (IOException e) {
            e.printStackTrace();
            showError("Impossible d'ouvrir le formulaire.");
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

    private void handleDelete(Matiere matiere) {

        Window owner = matieresTable.getScene().getWindow();

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.initOwner(owner);
        confirm.setTitle("Supprimer une matière");
        confirm.setHeaderText(null);
        confirm.setContentText(
                "Voulez-vous vraiment supprimer la matière " + matiere.getNom() + " ?"
        );

        Optional<ButtonType> result = confirm.showAndWait();

        if (result.isEmpty() || result.get() != ButtonType.OK) {
            return;
        }

        try {
            matiereService.deleteMatiere(currentUser, matiere.getId());

            loadMatieres();

        } catch (IllegalArgumentException e) {

            CustomDialog.showInfo(owner, "Action impossible", e.getMessage());

        } catch (SQLException e) {
            e.printStackTrace();
            showError("Impossible de supprimer la matière.");
        }
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Gestion des matières");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}