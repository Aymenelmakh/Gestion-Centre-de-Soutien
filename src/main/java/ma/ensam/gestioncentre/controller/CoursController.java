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

import ma.ensam.gestioncentre.model.Cours;
import ma.ensam.gestioncentre.model.Enseignant;
import ma.ensam.gestioncentre.model.Matiere;
import ma.ensam.gestioncentre.model.User;
import ma.ensam.gestioncentre.service.CoursService;
import ma.ensam.gestioncentre.service.EnseignantService;
import ma.ensam.gestioncentre.service.MatiereService;
import ma.ensam.gestioncentre.util.CustomDialog;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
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

            private final Button editButton = new Button("Modifier");
            private final Button deleteButton = new Button("Supprimer");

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

        try {
            List<Matiere> matieres = new ArrayList<>();
            matieres.add(ALL_MATIERES);
            matieres.addAll(matiereService.findAll());
            matiereFilter.setItems(FXCollections.observableArrayList(matieres));
            matiereFilter.setValue(ALL_MATIERES);

            List<Enseignant> enseignants = new ArrayList<>();
            enseignants.add(ALL_ENSEIGNANTS);
            enseignants.addAll(enseignantService.findAll());
            enseignantFilter.setItems(FXCollections.observableArrayList(enseignants));
            enseignantFilter.setValue(ALL_ENSEIGNANTS);

        } catch (SQLException e) {
            e.printStackTrace();
            matiereFilter.setItems(FXCollections.observableArrayList(ALL_MATIERES));
            matiereFilter.setValue(ALL_MATIERES);
            enseignantFilter.setItems(FXCollections.observableArrayList(ALL_ENSEIGNANTS));
            enseignantFilter.setValue(ALL_ENSEIGNANTS);
        }
    }

    private void loadCours() {

        try {
            Matiere matiere = matiereFilter.getValue();
            Enseignant enseignant = enseignantFilter.getValue();

            int matiereId = matiere == null ? 0 : matiere.getId();
            int enseignantId = enseignant == null ? 0 : enseignant.getId();

            List<Cours> cours = coursService.search(
                    searchField.getText(),
                    matiereId,
                    enseignantId
            );

            coursTable.setItems(FXCollections.observableArrayList(cours));

            coursCountLabel.setText(cours.size() + " cours");

        } catch (SQLException e) {
            e.printStackTrace();
            coursCountLabel.setText("Erreur lors du chargement des cours");
        }
    }

    @FXML
    private void handleAddCours() {
        openForm(null);
    }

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
            dialog.showAndWait();

            loadCours();

        } catch (IOException e) {
            e.printStackTrace();
            showError("Impossible d'ouvrir le formulaire.");
        }
    }

    private void handleDelete(Cours cours) {

        Window owner = coursTable.getScene().getWindow();

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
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

        try {
            coursService.deleteCours(currentUser, cours.getId());

            loadCours();

        } catch (IllegalArgumentException e) {

            CustomDialog.showInfo(owner, "Action impossible", e.getMessage());

        } catch (SQLException e) {
            e.printStackTrace();
            showError("Impossible de supprimer le cours.");
        }
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Gestion des cours");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}