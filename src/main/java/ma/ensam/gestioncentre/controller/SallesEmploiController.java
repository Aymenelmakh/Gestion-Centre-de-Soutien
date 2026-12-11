package ma.ensam.gestioncentre.controller;

import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;
import ma.ensam.gestioncentre.config.DatabaseConnection;
import ma.ensam.gestioncentre.model.Salle;
import ma.ensam.gestioncentre.model.Seance;
import ma.ensam.gestioncentre.service.SalleService;
import ma.ensam.gestioncentre.service.SeanceService;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SallesEmploiController {

    public record CreneauOption(
            int id,
            String coursIntitule,
            String salleNom,
            int jourSemaine,
            LocalTime heureDebut,
            LocalTime heureFin
    ) {
        public String libelle() {
            String jour = switch (jourSemaine) {
                case 1 -> "Lun";
                case 2 -> "Mar";
                case 3 -> "Mer";
                case 4 -> "Jeu";
                case 5 -> "Ven";
                case 6 -> "Sam";
                case 7 -> "Dim";
                default -> "Jour " + jourSemaine;
            };
            String cours = (coursIntitule != null && !coursIntitule.isBlank()) ? coursIntitule : "Cours";
            String salle = (salleNom != null && !salleNom.isBlank()) ? salleNom : "Salle";
            return cours + " • " + salle + " (" + jour + " " + heureDebut + "-" + heureFin + ")";
        }
    }

    @FXML
    private VBox pageRoot;

    @FXML
    private Button switchModeButton;

    @FXML
    private Button primaryActionButton;

    // --- Salles ---
    @FXML
    private VBox sallesCard;

    @FXML
    private Label salleCountLabel;

    @FXML
    private TextField txtNomSalle;

    @FXML
    private TextField txtCapaciteSalle;

    @FXML
    private TableView<Salle> sallesTable;

    @FXML
    private TableColumn<Salle, String> colSalleNom;

    @FXML
    private TableColumn<Salle, Integer> colSalleCapacite;

    @FXML
    private TableColumn<Salle, Void> colSalleActions;

    // --- Séances ---
    @FXML
    private VBox seancesCard;

    @FXML
    private Label seanceCountLabel;

    @FXML
    private ComboBox<CreneauOption> cmbCreneau;

    @FXML
    private TextField txtDateSeance;

    @FXML
    private TableView<Seance> seancesTable;

    @FXML
    private TableColumn<Seance, String> colSeanceCreneau;

    @FXML
    private TableColumn<Seance, LocalDate> colSeanceDate;

    @FXML
    private TableColumn<Seance, Void> colSeanceActions;

    private final SalleService salleService = new SalleService();
    private final SeanceService seanceService = new SeanceService();

    private final ObservableList<Salle> sallesData = FXCollections.observableArrayList();
    private final ObservableList<Seance> seancesData = FXCollections.observableArrayList();
    private final ObservableList<CreneauOption> creneauxData = FXCollections.observableArrayList();
    private final Map<Integer, String> creneauLibellesParId = new HashMap<>();

    private boolean modeSeances = false;
    private Salle salleEnModification = null;

    @FXML
    public void initialize() {
        configurerComboCreneau();
        configurerColonnesSalles();
        configurerColonnesSeances();
        appliquerModeAffichage();
        rafraichirTout();
    }

    private void configurerComboCreneau() {
        cmbCreneau.setItems(creneauxData);

        StringConverter<CreneauOption> converter = new StringConverter<>() {
            @Override
            public String toString(CreneauOption option) {
                return option == null ? "" : option.libelle();
            }

            @Override
            public CreneauOption fromString(String string) {
                return null;
            }
        };
        cmbCreneau.setConverter(converter);

        cmbCreneau.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(CreneauOption item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.libelle());
            }
        });
    }

    @FXML
    private void handleSwitchMode() {
        modeSeances = !modeSeances;
        appliquerModeAffichage();
        if (modeSeances) {
            rafraichirCreneaux();
            rafraichirSeances();
        } else {
            rafraichirSalles();
        }
    }

    @FXML
    private void handlePrimaryAction() {
        if (modeSeances) {
            handlePlanifierSeance();
        } else {
            handleSauvegarderSalle();
        }
    }

    private void appliquerModeAffichage() {
        sallesCard.setVisible(!modeSeances);
        sallesCard.setManaged(!modeSeances);

        seancesCard.setVisible(modeSeances);
        seancesCard.setManaged(modeSeances);

        if (modeSeances) {
            switchModeButton.setText("Gérer les salles");
            primaryActionButton.setText("+ Planifier une séance");
        } else {
            switchModeButton.setText("Emplois du temps");
            primaryActionButton.setText(salleEnModification == null ? "+ Ajouter une salle" : "Enregistrer");
        }
    }

    private void configurerColonnesSalles() {
        colSalleNom.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getNom()));
        colSalleCapacite.setCellValueFactory(data -> new SimpleIntegerProperty(data.getValue().getCapacite()).asObject());

        colSalleActions.setCellFactory(col -> new TableCell<>() {
            private final Button btnModifier = new Button("Modifier");
            private final Button btnSupprimer = new Button("Supprimer");
            private final HBox box = new HBox(8, btnModifier, btnSupprimer);

            {
                box.setAlignment(Pos.CENTER_LEFT);
                btnModifier.setStyle("-fx-background-color: #ECE6D8; -fx-text-fill: #2B332E; -fx-font-size: 12px; -fx-background-radius: 5px; -fx-padding: 6px 12px; -fx-cursor: hand;");
                btnSupprimer.setStyle("-fx-background-color: #F7DEDE; -fx-text-fill: #B04444; -fx-font-size: 12px; -fx-background-radius: 5px; -fx-padding: 6px 12px; -fx-cursor: hand;");

                btnModifier.setOnAction(e -> {
                    Salle salle = getTableView().getItems().get(getIndex());
                    salleEnModification = salle;
                    txtNomSalle.setText(salle.getNom());
                    txtCapaciteSalle.setText(String.valueOf(salle.getCapacite()));
                    primaryActionButton.setText("Enregistrer");
                });

                btnSupprimer.setOnAction(e -> {
                    Salle salle = getTableView().getItems().get(getIndex());
                    supprimerSalle(salle);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : box);
            }
        });

        sallesTable.setItems(sallesData);
    }

    private void configurerColonnesSeances() {
        colSeanceCreneau.setCellValueFactory(data -> {
            int creneauId = data.getValue().getCreneauId();
            String libelle = creneauLibellesParId.getOrDefault(creneauId, "Créneau #" + creneauId);
            return new SimpleStringProperty(libelle);
        });
        colSeanceDate.setCellValueFactory(data -> new SimpleObjectProperty<>(data.getValue().getDateSeance()));

        colSeanceActions.setCellFactory(col -> new TableCell<>() {
            private final Button btnSupprimer = new Button("Supprimer");
            private final HBox box = new HBox(8, btnSupprimer);

            {
                box.setAlignment(Pos.CENTER_LEFT);
                btnSupprimer.setStyle("-fx-background-color: #F7DEDE; -fx-text-fill: #B04444; -fx-font-size: 12px; -fx-background-radius: 5px; -fx-padding: 6px 12px; -fx-cursor: hand;");

                btnSupprimer.setOnAction(e -> {
                    Seance seance = getTableView().getItems().get(getIndex());
                    supprimerSeance(seance);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : box);
            }
        });

        seancesTable.setItems(seancesData);
    }

    private void handleSauvegarderSalle() {
        try {
            int capacite = Integer.parseInt(txtCapaciteSalle.getText().trim());
            if (salleEnModification == null) {
                salleService.ajouterSalle(txtNomSalle.getText(), capacite);
                afficherInfo("Salle ajoutée avec succès.");
            } else {
                salleEnModification.setNom(txtNomSalle.getText());
                salleEnModification.setCapacite(capacite);
                salleService.modifierSalle(salleEnModification);
                afficherInfo("Salle modifiée avec succès.");
            }
            handleViderSalle();
            rafraichirSalles();
        } catch (NumberFormatException e) {
            afficherErreur("La capacité doit être un nombre entier valide.");
        } catch (IllegalArgumentException | SQLException e) {
            afficherErreur(e.getMessage());
        }
    }

    private void supprimerSalle(Salle salle) {
        if (salle == null) return;
        try {
            salleService.supprimerSalle(salle.getId());
            if (salleEnModification != null && salleEnModification.getId() == salle.getId()) {
                handleViderSalle();
            }
            rafraichirSalles();
            afficherInfo("Salle supprimée avec succès.");
        } catch (IllegalArgumentException | SQLException e) {
            afficherErreur(e.getMessage());
        }
    }

    @FXML
    private void handleViderSalle() {
        salleEnModification = null;
        txtNomSalle.clear();
        txtCapaciteSalle.clear();
        sallesTable.getSelectionModel().clearSelection();
        if (!modeSeances) {
            primaryActionButton.setText("+ Ajouter une salle");
        }
    }

    private void handlePlanifierSeance() {
        CreneauOption selectedCreneau = cmbCreneau.getSelectionModel().getSelectedItem();
        if (selectedCreneau == null) {
            afficherErreur("Veuillez sélectionner un créneau.");
            return;
        }

        try {
            LocalDate dateSeance = LocalDate.parse(txtDateSeance.getText().trim());

            seanceService.planifierSeance(selectedCreneau.id(), dateSeance);
            cmbCreneau.getSelectionModel().clearSelection();
            txtDateSeance.clear();
            rafraichirSeances();
            afficherInfo("Séance planifiée avec succès.");
        } catch (DateTimeParseException e) {
            afficherErreur("Format de date invalide (utilisez YYYY-MM-DD, ex: 2026-12-28).");
        } catch (IllegalArgumentException | IllegalStateException | SQLException e) {
            afficherErreur(e.getMessage());
        }
    }

    private void supprimerSeance(Seance seance) {
        if (seance == null) return;
        try {
            seanceService.supprimerSeance(seance.getId());
            rafraichirSeances();
            afficherInfo("Séance supprimée avec succès.");
        } catch (IllegalArgumentException | SQLException e) {
            afficherErreur(e.getMessage());
        }
    }

    private void rafraichirTout() {
        rafraichirSalles();
        rafraichirCreneaux();
        rafraichirSeances();
    }

    private void rafraichirSalles() {
        try {
            var list = salleService.listerSalles();
            sallesData.setAll(list);
            salleCountLabel.setText(list.size() + (list.size() <= 1 ? " salle" : " salles"));
        } catch (SQLException e) {
            afficherErreur("Erreur chargement des salles : " + e.getMessage());
        }
    }

    private void rafraichirCreneaux() {
        String sql = """
                SELECT cr.id,
                       c.intitule AS cours_intitule,
                       s.nom AS salle_nom,
                       cr.jour_semaine,
                       cr.heure_debut,
                       cr.heure_fin
                FROM creneau cr
                LEFT JOIN cours c ON cr.cours_id = c.id
                LEFT JOIN salle s ON cr.salle_id = s.id
                ORDER BY cr.jour_semaine, cr.heure_debut, cr.id
                """;
        List<CreneauOption> loaded = new ArrayList<>();
        Map<Integer, String> map = new HashMap<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                int id = rs.getInt("id");
                String cours = rs.getString("cours_intitule");
                String salle = rs.getString("salle_nom");
                int jour = rs.getInt("jour_semaine");
                LocalTime debut = rs.getTime("heure_debut").toLocalTime();
                LocalTime fin = rs.getTime("heure_fin").toLocalTime();

                CreneauOption option = new CreneauOption(id, cours, salle, jour, debut, fin);
                loaded.add(option);
                map.put(id, option.libelle());
            }

            creneauxData.setAll(loaded);
            creneauLibellesParId.clear();
            creneauLibellesParId.putAll(map);
            seancesTable.refresh();
        } catch (SQLException e) {
            afficherErreur("Erreur chargement des créneaux : " + e.getMessage());
        }
    }

    private void rafraichirSeances() {
        try {
            var list = seanceService.listerSeances();
            seancesData.setAll(list);
            seanceCountLabel.setText(list.size() + (list.size() <= 1 ? " séance" : " séances"));
        } catch (SQLException e) {
            afficherErreur("Erreur chargement des séances : " + e.getMessage());
        }
    }

    private void afficherErreur(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Erreur");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void afficherInfo(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Information");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}