package ma.ensam.gestioncentre.controller;

import ma.ensam.gestioncentre.ui.UiJob;
import ma.ensam.gestioncentre.ui.AtelierMotion;
import ma.ensam.gestioncentre.ui.AtelierIcon;
import ma.ensam.gestioncentre.ui.AtelierAlert;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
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
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

import ma.ensam.gestioncentre.model.Parent;
import ma.ensam.gestioncentre.model.User;
import ma.ensam.gestioncentre.service.EleveService;
import ma.ensam.gestioncentre.service.ParentService;
import ma.ensam.gestioncentre.util.CustomDialog;

import java.io.IOException;
import java.util.Optional;
import java.util.stream.Collectors;

public class ParentController {

    @FXML private VBox pageRoot;

    @FXML private TextField searchField;
    @FXML private Button addParentButton;

    @FXML private Label parentCountLabel;

    @FXML private TableView<Parent> parentsTable;

    @FXML private TableColumn<Parent, String> nomColumn;
    @FXML private TableColumn<Parent, String> telephoneColumn;
    @FXML private TableColumn<Parent, Void> actionsColumn;

    private final ParentService parentService = new ParentService();
    private final EleveService eleveService = new EleveService();

    private User currentUser;

    @FXML
    public void initialize() {
        configureTable();

        searchField.textProperty().addListener(
                (observable, oldValue, newValue) -> loadParents()
        );

        loadParents();
    }

    /** Appelé par EleveController après le chargement de la page. */
    public void setCurrentUser(User currentUser) {
        this.currentUser = currentUser;

        boolean canWrite = canWrite();
        addParentButton.setVisible(canWrite);
        addParentButton.setManaged(canWrite);

        parentsTable.refresh();
    }

    // Seuls ADMIN et SECRETAIRE peuvent modifier (ENSEIGNANT = lecture seule)
    private boolean canWrite() {
        return currentUser != null
                && ("ADMIN".equals(currentUser.getRole())
                || "SECRETAIRE".equals(currentUser.getRole()));
    }

    @FXML private ma.ensam.gestioncentre.ui.PersonPanel profile;

    private void configureTable() {
        profile.connect(parentsTable, Parent::getNom, Parent::getTelephone, "Élèves liés", this::handleShowEleves);

        nomColumn.setCellValueFactory(
                new PropertyValueFactory<>("nom")
        );

        telephoneColumn.setCellValueFactory(
                new PropertyValueFactory<>("telephone")
        );

        actionsColumn.setMinWidth(186);
        actionsColumn.setPrefWidth(186);

        actionsColumn.setCellFactory(column -> new TableCell<>() {

            private final Button elevesButton = new Button("Élèves");
            private final Button editButton = AtelierIcon.action("edit", "Modifier");
            private final Button deleteButton = AtelierIcon.action("trash", "Supprimer");

            {
                elevesButton.getStyleClass().add("reset-button");
                editButton.getStyleClass().add("edit-button");
                deleteButton.getStyleClass().add("deactivate-button");

                elevesButton.setOnAction(event -> {
                    Parent selected = getTableView().getItems().get(getIndex());
                    handleShowEleves(selected);
                });

                editButton.setOnAction(event -> {
                    Parent selected = getTableView().getItems().get(getIndex());
                    openForm(selected);
                });

                deleteButton.setOnAction(event -> {
                    Parent selected = getTableView().getItems().get(getIndex());
                    handleDelete(selected);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);

                if (empty || getIndex() >= getTableView().getItems().size()) {
                    setGraphic(null);
                } else {
                    HBox buttons = canWrite()
                            ? new HBox(5, elevesButton, editButton, deleteButton)
                            : new HBox(5, elevesButton);

                    buttons.setAlignment(Pos.CENTER);
                    setGraphic(buttons);
                }
            }
        });
    }

    private final UiJob results = new UiJob();

    private void loadParents() {
        String term = searchField.getText();
        parentCountLabel.setText("Chargement…");
        results.submit(parentsTable, !term.isEmpty(), () -> parentService.search(term), rows -> {
            parentsTable.setItems(FXCollections.observableArrayList(rows));
            parentsTable.sort();
            if (!rows.isEmpty()) parentsTable.getSelectionModel().selectFirst();
            parentCountLabel.setText(rows.size() + " parent" + (rows.size() > 1 ? "s" : ""));
        }, error -> parentCountLabel.setText("Chargement impossible"));
    }

    // Retour à la page des élèves dans la zone de contenu principale
    @FXML
    private void handleBack() {
        ((MainViewController) pageRoot.getProperties().get("router")).open("eleves-view");
    }

    @FXML
    private void handleAddParent() {
        openForm(null);
    }

    // parent == null : ajout ; sinon : modification
    private void openForm(Parent parent) {

        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/parent-form.fxml")
            );

            javafx.scene.Parent root = loader.load();

            ParentFormController controller = loader.getController();
            controller.setContext(currentUser, parent);

            Stage dialog = new Stage();
            dialog.setTitle(parent == null
                    ? "Ajouter un parent"
                    : "Modifier un parent");
            dialog.initModality(Modality.APPLICATION_MODAL);
            dialog.initOwner(parentsTable.getScene().getWindow());

            Scene scene = new Scene(root);
            scene.getStylesheets().add(
                    getClass().getResource("/css/main.css").toExternalForm()
            );

            dialog.setScene(scene);
            dialog.setResizable(false);
            AtelierMotion.showForm(dialog);

            loadParents();

        } catch (IOException e) {
            e.printStackTrace();
            showError("Impossible d'ouvrir le formulaire.");
        }
    }

    private void handleShowEleves(Parent parent) {

        Window owner = parentsTable.getScene().getWindow();

        new UiJob().read(parentsTable, () -> eleveService.findByParent(parent.getId()), eleves -> {

            String message = eleves.isEmpty()
                    ? "Aucun élève n'est lié à ce parent."
                    : eleves.stream()
                    .map(eleve -> eleve.getNomComplet()
                            + " (" + eleve.getNiveau() + ")")
                    .collect(Collectors.joining("\n"));

            CustomDialog.showInfo(owner, "Élèves de " + parent.getNom(), message);

        }, error -> showError("Impossible de charger les élèves de ce parent."));
    }

    private void handleDelete(Parent parent) {

        Window owner = parentsTable.getScene().getWindow();

        Alert confirm = new AtelierAlert(Alert.AlertType.CONFIRMATION);
        confirm.initOwner(owner);
        confirm.setTitle("Supprimer un parent");
        confirm.setHeaderText(null);
        confirm.setContentText(
                "Voulez-vous vraiment supprimer " + parent.getNom()
                        + " ? Ses liens avec les élèves seront supprimés."
        );

        Optional<ButtonType> result = confirm.showAndWait();

        if (result.isEmpty() || result.get() != ButtonType.OK) {
            return;
        }

        UiJob.change(pageRoot, () -> parentService.deleteParent(currentUser, parent.getId()), () -> {
            loadParents();
        });
    }

    private void showError(String message) {
        Alert alert = new AtelierAlert(Alert.AlertType.ERROR);
        alert.setTitle("Gestion des parents");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
