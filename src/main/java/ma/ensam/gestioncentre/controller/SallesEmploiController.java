package ma.ensam.gestioncentre.controller;

import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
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
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;
import ma.ensam.gestioncentre.model.Creneau;
import ma.ensam.gestioncentre.model.Salle;
import ma.ensam.gestioncentre.model.Seance;
import ma.ensam.gestioncentre.model.User;
import ma.ensam.gestioncentre.service.CreneauService;
import ma.ensam.gestioncentre.service.SalleService;
import ma.ensam.gestioncentre.service.SeanceService;
import ma.ensam.gestioncentre.util.CustomDialog;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class SallesEmploiController {

    private enum Mode {
        SALLES,
        CRENEAUX,
        SEANCES
    }

    @FXML private VBox pageRoot;

    @FXML private Button sallesTabButton;
    @FXML private Button creneauxTabButton;
    @FXML private Button seancesTabButton;
    @FXML private Button primaryActionButton;

    // --- Salles ---
    @FXML private VBox sallesCard;
    @FXML private Label salleCountLabel;
    @FXML private TableView<Salle> sallesTable;
    @FXML private TableColumn<Salle, String> colSalleNom;
    @FXML private TableColumn<Salle, Integer> colSalleCapacite;
    @FXML private TableColumn<Salle, Void> colSalleActions;

    // --- Créneaux ---
    @FXML private VBox creneauxCard;
    @FXML private Label creneauCountLabel;
    @FXML private TableView<Creneau> creneauxTable;
    @FXML private TableColumn<Creneau, String> colCreneauCours;
    @FXML private TableColumn<Creneau, String> colCreneauEnseignant;
    @FXML private TableColumn<Creneau, String> colCreneauSalle;
    @FXML private TableColumn<Creneau, String> colCreneauJour;
    @FXML private TableColumn<Creneau, String> colCreneauHoraire;
    @FXML private TableColumn<Creneau, Void> colCreneauActions;

    // --- Séances ---
    @FXML private VBox seancesCard;
    @FXML private Label seanceCountLabel;
    @FXML private TableView<Seance> seancesTable;
    @FXML private TableColumn<Seance, String> colSeanceCreneau;
    @FXML private TableColumn<Seance, LocalDate> colSeanceDate;
    @FXML private TableColumn<Seance, Void> colSeanceActions;

    private final SalleService salleService = new SalleService();
    private final CreneauService creneauService = new CreneauService();
    private final SeanceService seanceService = new SeanceService();

    private final ObservableList<Salle> sallesData = FXCollections.observableArrayList();
    private final ObservableList<Creneau> creneauxData = FXCollections.observableArrayList();
    private final ObservableList<Seance> seancesData = FXCollections.observableArrayList();
    private final Map<Integer, String> creneauLibellesParId = new HashMap<>();

    private User currentUser;
    private Mode modeActuel = Mode.SALLES;

    @FXML
    public void initialize() {
        configurerColonnesSalles();
        configurerColonnesCreneaux();
        configurerColonnesSeances();
        appliquerModeAffichage();
        appliquerDroits();
        rafraichirTout();
    }

    /** Appelé par MainViewController après le chargement de la page. */
    public void setCurrentUser(User user) {
        this.currentUser = user;
        appliquerDroits();
    }

    // Seuls ADMIN et SECRETAIRE peuvent modifier (ENSEIGNANT = lecture seule)
    private boolean canWrite() {
        return currentUser != null
                && ("ADMIN".equals(currentUser.getRole())
                || "SECRETAIRE".equals(currentUser.getRole()));
    }

    private void appliquerDroits() {
        boolean write = canWrite();

        primaryActionButton.setVisible(write);
        primaryActionButton.setManaged(write);

        colSalleActions.setVisible(write);
        colCreneauActions.setVisible(write);
        colSeanceActions.setVisible(write);

        sallesTable.refresh();
        creneauxTable.refresh();
        seancesTable.refresh();
    }

    @FXML
    private void handleShowSalles() {
        modeActuel = Mode.SALLES;
        appliquerModeAffichage();
        rafraichirSalles();
    }

    @FXML
    private void handleShowCreneaux() {
        modeActuel = Mode.CRENEAUX;
        appliquerModeAffichage();
        rafraichirCreneaux();
    }

    @FXML
    private void handleShowSeances() {
        modeActuel = Mode.SEANCES;
        appliquerModeAffichage();
        rafraichirCreneaux();
        rafraichirSeances();
    }

    @FXML
    private void handlePrimaryAction() {
        switch (modeActuel) {
            case SALLES -> openSalleForm(null);
            case CRENEAUX -> openCreneauForm(null);
            case SEANCES -> openSeanceForm(null);
        }
    }

    private void appliquerModeAffichage() {
        boolean isSalles = modeActuel == Mode.SALLES;
        boolean isCreneaux = modeActuel == Mode.CRENEAUX;
        boolean isSeances = modeActuel == Mode.SEANCES;

        sallesCard.setVisible(isSalles);
        sallesCard.setManaged(isSalles);

        creneauxCard.setVisible(isCreneaux);
        creneauxCard.setManaged(isCreneaux);

        seancesCard.setVisible(isSeances);
        seancesCard.setManaged(isSeances);

        setTabActive(sallesTabButton, isSalles);
        setTabActive(creneauxTabButton, isCreneaux);
        setTabActive(seancesTabButton, isSeances);

        switch (modeActuel) {
            case SALLES -> primaryActionButton.setText("+ Ajouter une salle");
            case CRENEAUX -> primaryActionButton.setText("+ Ajouter un créneau");
            case SEANCES -> primaryActionButton.setText("+ Ajouter une séance");
        }
    }

    private void setTabActive(Button button, boolean active) {
        button.getStyleClass().remove("active-tab");
        if (active) {
            button.getStyleClass().add("active-tab");
        }
    }

    // ================= COLONNES TABLEAUX =================

    private void configurerColonnesSalles() {
        colSalleNom.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getNom()));
        colSalleCapacite.setCellValueFactory(data -> new SimpleIntegerProperty(data.getValue().getCapacite()).asObject());

        colSalleActions.setCellFactory(col -> new TableCell<>() {
            private final Button btnModifier = new Button("Modifier");
            private final Button btnSupprimer = new Button("Supprimer");
            private final HBox box = new HBox(8, btnModifier, btnSupprimer);

            {
                box.setAlignment(Pos.CENTER);
                btnModifier.getStyleClass().add("edit-button");
                btnSupprimer.getStyleClass().add("deactivate-button");

                btnModifier.setOnAction(e -> {
                    Salle salle = getTableView().getItems().get(getIndex());
                    openSalleForm(salle);
                });

                btnSupprimer.setOnAction(e -> {
                    Salle salle = getTableView().getItems().get(getIndex());
                    supprimerSalle(salle);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty || !canWrite() ? null : box);
            }
        });

        sallesTable.setItems(sallesData);
    }

    private void configurerColonnesCreneaux() {
        colCreneauCours.setCellValueFactory(data -> {
            String intitule = data.getValue().getCoursIntitule();
            return new SimpleStringProperty(
                    intitule != null && !intitule.isBlank() ? intitule : "Cours #" + data.getValue().getCoursId()
            );
        });
        colCreneauEnseignant.setCellValueFactory(data -> {
            String nom = data.getValue().getEnseignantNom();
            return new SimpleStringProperty(nom != null ? nom : "");
        });
        colCreneauSalle.setCellValueFactory(data -> {
            String nom = data.getValue().getSalleNom();
            return new SimpleStringProperty(
                    nom != null && !nom.isBlank() ? nom : "Salle #" + data.getValue().getSalleId()
            );
        });
        colCreneauJour.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getJourLibelle()));
        colCreneauHoraire.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getHoraireLibelle()));

        colCreneauActions.setCellFactory(col -> new TableCell<>() {
            private final Button btnModifier = new Button("Modifier");
            private final Button btnSupprimer = new Button("Supprimer");
            private final HBox box = new HBox(8, btnModifier, btnSupprimer);

            {
                box.setAlignment(Pos.CENTER);
                btnModifier.getStyleClass().add("edit-button");
                btnSupprimer.getStyleClass().add("deactivate-button");

                btnModifier.setOnAction(e -> {
                    Creneau creneau = getTableView().getItems().get(getIndex());
                    openCreneauForm(creneau);
                });

                btnSupprimer.setOnAction(e -> {
                    Creneau creneau = getTableView().getItems().get(getIndex());
                    supprimerCreneau(creneau);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty || !canWrite() ? null : box);
            }
        });

        creneauxTable.setItems(creneauxData);
    }

    private void configurerColonnesSeances() {
        colSeanceCreneau.setCellValueFactory(data -> {
            int creneauId = data.getValue().getCreneauId();
            String libelle = creneauLibellesParId.getOrDefault(creneauId, "Créneau #" + creneauId);
            return new SimpleStringProperty(libelle);
        });
        colSeanceDate.setCellValueFactory(data -> new SimpleObjectProperty<>(data.getValue().getDateSeance()));

        colSeanceActions.setCellFactory(col -> new TableCell<>() {
            private final Button btnModifier = new Button("Modifier");
            private final Button btnSupprimer = new Button("Supprimer");
            private final HBox box = new HBox(8, btnModifier, btnSupprimer);

            {
                box.setAlignment(Pos.CENTER);
                btnModifier.getStyleClass().add("edit-button");
                btnSupprimer.getStyleClass().add("deactivate-button");

                btnModifier.setOnAction(e -> {
                    Seance seance = getTableView().getItems().get(getIndex());
                    openSeanceForm(seance);
                });

                btnSupprimer.setOnAction(e -> {
                    Seance seance = getTableView().getItems().get(getIndex());
                    supprimerSeance(seance);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty || !canWrite() ? null : box);
            }
        });

        seancesTable.setItems(seancesData);
    }

    // ================= MODALES (STYLE ELEVE-FORM) =================

    private void openSalleForm(Salle salle) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/salle-form.fxml"));
            Parent root = loader.load();

            SalleFormController controller = loader.getController();
            controller.setContext(currentUser, salle);

            afficherModale(root, salle == null ? "Ajouter une salle" : "Modifier une salle", sallesTable.getScene().getWindow());

            rafraichirSalles();
            rafraichirCreneaux();
        } catch (IOException e) {
            e.printStackTrace();
            afficherErreur("Impossible d'ouvrir le formulaire de salle.");
        }
    }

    private void openCreneauForm(Creneau creneau) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/creneau-form.fxml"));
            Parent root = loader.load();

            CreneauFormController controller = loader.getController();
            controller.setContext(currentUser, creneau);

            afficherModale(root, creneau == null ? "Ajouter un créneau" : "Modifier un créneau", creneauxTable.getScene().getWindow());

            rafraichirCreneaux();
            seancesTable.refresh();
        } catch (IOException e) {
            e.printStackTrace();
            afficherErreur("Impossible d'ouvrir le formulaire de créneau.");
        }
    }

    private void openSeanceForm(Seance seance) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/seance-form.fxml"));
            Parent root = loader.load();

            SeanceFormController controller = loader.getController();
            controller.setContext(currentUser, seance);

            afficherModale(root, seance == null ? "Ajouter une séance" : "Modifier une séance", seancesTable.getScene().getWindow());

            rafraichirSeances();
        } catch (IOException e) {
            e.printStackTrace();
            afficherErreur("Impossible d'ouvrir le formulaire de séance.");
        }
    }

    private void afficherModale(Parent root, String title, Window owner) {
        Stage dialog = new Stage();
        dialog.setTitle(title);
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.initOwner(owner);

        Scene scene = new Scene(root);
        scene.getStylesheets().add(getClass().getResource("/css/main.css").toExternalForm());

        dialog.setScene(scene);
        dialog.setResizable(false);
        dialog.showAndWait();
    }

    // ================= SUPPRESSIONS =================

    private void supprimerSalle(Salle salle) {
        if (salle == null) return;
        Window owner = sallesTable.getScene().getWindow();
        if (!confirmerSuppression(owner, "Supprimer une salle", "Voulez-vous vraiment supprimer la salle « " + salle.getNom() + " » ?")) {
            return;
        }
        try {
            salleService.supprimerSalle(currentUser, salle.getId());
            rafraichirSalles();
        } catch (IllegalArgumentException | IllegalStateException e) {
            CustomDialog.showInfo(owner, "Action impossible", e.getMessage());
        } catch (SQLException e) {
            e.printStackTrace();
            afficherErreur("Impossible de supprimer la salle : " + e.getMessage());
        }
    }

    private void supprimerCreneau(Creneau creneau) {
        if (creneau == null) return;
        Window owner = creneauxTable.getScene().getWindow();
        if (!confirmerSuppression(owner, "Supprimer un créneau", "Voulez-vous vraiment supprimer le créneau « " + creneau.libelle() + " » ?")) {
            return;
        }
        try {
            creneauService.supprimerCreneau(currentUser, creneau.getId());
            rafraichirCreneaux();
        } catch (IllegalArgumentException | IllegalStateException e) {
            CustomDialog.showInfo(owner, "Action impossible", e.getMessage());
        } catch (SQLException e) {
            e.printStackTrace();
            afficherErreur("Impossible de supprimer le créneau : " + e.getMessage());
        }
    }

    private void supprimerSeance(Seance seance) {
        if (seance == null) return;
        Window owner = seancesTable.getScene().getWindow();
        if (!confirmerSuppression(owner, "Supprimer une séance", "Voulez-vous vraiment supprimer la séance du " + seance.getDateSeance() + " ?")) {
            return;
        }
        try {
            seanceService.supprimerSeance(currentUser, seance.getId());
            rafraichirSeances();
        } catch (IllegalArgumentException | IllegalStateException e) {
            CustomDialog.showInfo(owner, "Action impossible", e.getMessage());
        } catch (SQLException e) {
            e.printStackTrace();
            afficherErreur("Impossible de supprimer la séance : " + e.getMessage());
        }
    }

    private boolean confirmerSuppression(Window owner, String title, String message) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.initOwner(owner);
        confirm.setTitle(title);
        confirm.setHeaderText(null);
        confirm.setContentText(message);
        Optional<ButtonType> result = confirm.showAndWait();
        return result.isPresent() && result.get() == ButtonType.OK;
    }

    // ================= RAFRAÎCHISSEMENT =================

    private void rafraichirTout() {
        rafraichirSalles();
        rafraichirCreneaux();
        rafraichirSeances();
    }

    private void rafraichirSalles() {
        try {
            List<Salle> list = salleService.listerSalles();
            sallesData.setAll(list);
            salleCountLabel.setText(list.size() + (list.size() <= 1 ? " salle" : " salles"));
        } catch (SQLException e) {
            e.printStackTrace();
            salleCountLabel.setText("Erreur lors du chargement des salles");
        }
    }

    private void rafraichirCreneaux() {
        try {
            List<Creneau> list = creneauService.listerCreneaux();
            creneauxData.setAll(list);
            creneauCountLabel.setText(list.size() + (list.size() <= 1 ? " créneau" : " créneaux"));

            creneauLibellesParId.clear();
            for (Creneau creneau : list) {
                creneauLibellesParId.put(creneau.getId(), creneau.libelle());
            }
            seancesTable.refresh();
        } catch (SQLException e) {
            e.printStackTrace();
            creneauCountLabel.setText("Erreur lors du chargement des créneaux");
        }
    }

    private void rafraichirSeances() {
        try {
            List<Seance> list = seanceService.listerSeances();
            seancesData.setAll(list);
            seanceCountLabel.setText(list.size() + (list.size() <= 1 ? " séance" : " séances"));
        } catch (SQLException e) {
            e.printStackTrace();
            seanceCountLabel.setText("Erreur lors du chargement des séances");
        }
    }

    private void afficherErreur(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Gestion des salles & emplois du temps");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
