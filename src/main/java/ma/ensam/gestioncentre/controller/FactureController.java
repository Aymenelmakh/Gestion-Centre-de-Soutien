package ma.ensam.gestioncentre.controller;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import ma.ensam.gestioncentre.model.*;
import ma.ensam.gestioncentre.service.EleveService;
import ma.ensam.gestioncentre.service.FacturationService;
import ma.ensam.gestioncentre.util.PDFUtil;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

public class FactureController {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @FXML private TextField searchField;
    @FXML private ComboBox<String> statutFilter;
    @FXML private Label countLabel;
    @FXML private TableView<Facture> factureTable;
    @FXML private TableColumn<Facture, String> numeroColumn;
    @FXML private TableColumn<Facture, String> eleveColumn;
    @FXML private TableColumn<Facture, String> dateColumn;
    @FXML private TableColumn<Facture, String> totalColumn;
    @FXML private TableColumn<Facture, String> payeColumn;
    @FXML private TableColumn<Facture, String> soldeColumn;
    @FXML private TableColumn<Facture, StatutFacture> statutColumn;
    @FXML private TableColumn<Facture, Void> actionsColumn;

    private final FacturationService service = new FacturationService();
    private final EleveService eleveService = new EleveService();

    private User currentUser;

    // ------------------------------------------------------------------
    // Initialisation
    // ------------------------------------------------------------------

    @FXML
    private void initialize() {

        statutFilter.getItems().add("Tous les statuts");
        for (StatutFacture s : StatutFacture.values()) {
            statutFilter.getItems().add(s.getLabel());
        }
        statutFilter.getSelectionModel().selectFirst();

        numeroColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNumero()));
        eleveColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getEleveNom()));
        dateColumn.setCellValueFactory(c ->
                new SimpleStringProperty(c.getValue().getDateEmission().format(DATE)));
        totalColumn.setCellValueFactory(c ->
                new SimpleStringProperty(montant(c.getValue().getMontantTotal())));
        payeColumn.setCellValueFactory(c ->
                new SimpleStringProperty(montant(c.getValue().getMontantPaye())));
        soldeColumn.setCellValueFactory(c ->
                new SimpleStringProperty(montant(c.getValue().getSolde())));

        statutColumn.setCellValueFactory(c ->
                new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getStatut()));
        statutColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(StatutFacture statut, boolean empty) {
                super.updateItem(statut, empty);
                if (empty || statut == null) {
                    setGraphic(null);
                    return;
                }
                Label badge = new Label(statut.getLabel());
                badge.getStyleClass().addAll("facture-badge",
                        "facture-badge-" + statut.name().toLowerCase());
                setGraphic(badge);
            }
        });

        actionsColumn.setCellFactory(col -> new TableCell<>() {
            private final Button encaisser = bouton("Encaisser");
            private final Button recu = bouton("Reçu PDF");
            private final Button annuler = bouton("Annuler");
            private final HBox box = new HBox(6, encaisser, recu, annuler);

            {
                annuler.getStyleClass().add("facture-danger-button");
                encaisser.setOnAction(e -> handleEncaisser(getTableView().getItems().get(getIndex())));
                recu.setOnAction(e -> handleRecu(getTableView().getItems().get(getIndex())));
                annuler.setOnAction(e -> handleAnnuler(getTableView().getItems().get(getIndex())));
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getIndex() < 0 || getIndex() >= getTableView().getItems().size()) {
                    setGraphic(null);
                    return;
                }
                Facture f = getTableView().getItems().get(getIndex());
                boolean ouverte = f.getStatut() == StatutFacture.IMPAYEE
                        || f.getStatut() == StatutFacture.PARTIELLE;

                encaisser.setVisible(ouverte);
                encaisser.setManaged(ouverte);
                annuler.setVisible(ouverte && f.getMontantPaye().signum() == 0);
                annuler.setManaged(annuler.isVisible());
                recu.setVisible(f.getStatut() != StatutFacture.ANNULEE);
                recu.setManaged(recu.isVisible());
                setGraphic(box);
            }
        });

        searchField.textProperty().addListener((obs, o, n) -> refresh());
        statutFilter.valueProperty().addListener((obs, o, n) -> refresh());
    }

    /** Appelé par MainViewController juste après le chargement de la page. */
    public void setCurrentUser(User user) {
        this.currentUser = user;
        refresh();
    }

    private void refresh() {
        if (currentUser == null) {
            return;
        }
        try {
            List<Facture> factures =
                    service.search(currentUser, searchField.getText(), selectedStatut());
            factureTable.setItems(FXCollections.observableArrayList(factures));
            countLabel.setText(factures.size() + (factures.size() > 1 ? " factures" : " facture"));
        } catch (IllegalArgumentException e) {
            erreur(e.getMessage());
        } catch (SQLException e) {
            erreur("Impossible de charger les factures.");
            e.printStackTrace();
        }
    }

    private StatutFacture selectedStatut() {
        int index = statutFilter.getSelectionModel().getSelectedIndex();
        return index <= 0 ? null : StatutFacture.values()[index - 1];
    }

    // ------------------------------------------------------------------
    // Nouvelle facture
    // ------------------------------------------------------------------

    @FXML
    private void handleNouvelleFacture() {

        List<Eleve> eleves;
        try {
            eleves = eleveService.findAll();
        } catch (SQLException e) {
            erreur("Impossible de charger les élèves.");
            return;
        }
        if (eleves.isEmpty()) {
            erreur("Créez d'abord au moins un élève.");
            return;
        }

        ComboBox<Eleve> eleveBox = new ComboBox<>(FXCollections.observableArrayList(eleves));
        eleveBox.setPromptText("Choisir un élève");
        eleveBox.setMaxWidth(Double.MAX_VALUE);
        eleveBox.getStyleClass().add("facture-input");

        TextField libelleField = new TextField();
        libelleField.setPromptText("Ex. Mathématiques - novembre");
        libelleField.getStyleClass().add("facture-input");
        HBox.setHgrow(libelleField, javafx.scene.layout.Priority.ALWAYS);

        TextField prixField = new TextField();
        prixField.setPromptText("Prix");
        prixField.setPrefWidth(100);
        prixField.getStyleClass().add("facture-input");

        Button ajouter = new Button("Ajouter");
        ajouter.getStyleClass().add("facture-primary-button");

        ObservableList<FactureLigne> lignes = FXCollections.observableArrayList();
        ListView<FactureLigne> liste = new ListView<>(lignes);
        liste.setPrefHeight(150);
        liste.getStyleClass().add("facture-list");
        liste.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(FactureLigne l, boolean empty) {
                super.updateItem(l, empty);
                setText(empty || l == null ? null
                        : l.getLibelle() + "  -  " + montant(l.getPrixUnitaire()));
            }
        });

        Button retirer = bouton("Retirer la ligne");

        Label totalLabel = new Label("Total : 0.00 MAD");
        totalLabel.getStyleClass().add("facture-total");

        Label erreurLabel = new Label();
        erreurLabel.getStyleClass().add("facture-error");

        Runnable majTotal = () -> {
            BigDecimal total = lignes.stream().map(FactureLigne::getPrixUnitaire)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            totalLabel.setText("Total : " + montant(total));
        };

        ajouter.setOnAction(e -> {
            try {
                BigDecimal prix = lireMontant(prixField.getText());
                String libelle = libelleField.getText() == null ? "" : libelleField.getText().trim();
                if (libelle.isEmpty()) {
                    throw new IllegalArgumentException("Saisissez un libellé.");
                }
                if (prix.signum() <= 0) {
                    throw new IllegalArgumentException("Le prix doit être supérieur à 0.");
                }
                lignes.add(new FactureLigne(libelle, prix));
                libelleField.clear();
                prixField.clear();
                erreurLabel.setText("");
                majTotal.run();
            } catch (IllegalArgumentException ex) {
                erreurLabel.setText(ex.getMessage());
            }
        });

        retirer.setOnAction(e -> {
            FactureLigne choisie = liste.getSelectionModel().getSelectedItem();
            if (choisie != null) {
                lignes.remove(choisie);
                majTotal.run();
            }
        });

        VBox contenu = new VBox(10,
                champ("Élève", eleveBox),
                new Label("Lignes de la facture"),
                new HBox(8, libelleField, prixField, ajouter),
                liste, retirer, totalLabel, erreurLabel);
        contenu.setPadding(new Insets(10));
        contenu.setPrefWidth(520);

        Dialog<ButtonType> dialog = creerDialogue("Nouvelle facture",
                "Ajoutez une ou plusieurs lignes pour l'élève.", contenu);
        ButtonType creerType = new ButtonType("Créer la facture", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, creerType);

        Button ok = (Button) dialog.getDialogPane().lookupButton(creerType);
        ok.getStyleClass().add("facture-primary-button");
        ok.addEventFilter(ActionEvent.ACTION, event -> {
            try {
                Eleve eleve = eleveBox.getValue();
                if (eleve == null) {
                    throw new IllegalArgumentException("Choisissez un élève.");
                }
                service.creerFacture(currentUser, eleve.getId(), List.copyOf(lignes));
            } catch (IllegalArgumentException ex) {
                erreurLabel.setText(ex.getMessage());
                event.consume();
            } catch (SQLException ex) {
                erreurLabel.setText("Erreur base de données.");
                ex.printStackTrace();
                event.consume();
            }
        });

        if (dialog.showAndWait().filter(b -> b == creerType).isPresent()) {
            refresh();
        }
    }

    // ------------------------------------------------------------------
    // Encaissement
    // ------------------------------------------------------------------

    private void handleEncaisser(Facture facture) {

        TextField montantField = new TextField(facture.getSolde().toPlainString());
        montantField.getStyleClass().add("facture-input");

        ComboBox<ModePaiement> modeBox =
                new ComboBox<>(FXCollections.observableArrayList(ModePaiement.values()));
        modeBox.getSelectionModel().selectFirst();
        modeBox.setMaxWidth(Double.MAX_VALUE);
        modeBox.getStyleClass().add("facture-input");

        Label erreurLabel = new Label();
        erreurLabel.getStyleClass().add("facture-error");

        VBox contenu = new VBox(10,
                new Label("Solde restant : " + montant(facture.getSolde())),
                champ("Montant encaissé", montantField),
                champ("Mode de paiement", modeBox),
                erreurLabel);
        contenu.setPadding(new Insets(10));
        contenu.setPrefWidth(380);

        Dialog<ButtonType> dialog = creerDialogue("Encaisser",
                facture.getNumero() + " - " + facture.getEleveNom(), contenu);
        ButtonType okType = new ButtonType("Valider le paiement", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, okType);

        Button ok = (Button) dialog.getDialogPane().lookupButton(okType);
        ok.getStyleClass().add("facture-primary-button");
        ok.addEventFilter(ActionEvent.ACTION, event -> {
            try {
                service.enregistrerPaiement(currentUser, facture.getId(),
                        lireMontant(montantField.getText()), modeBox.getValue());
            } catch (IllegalArgumentException ex) {
                erreurLabel.setText(ex.getMessage());
                event.consume();
            } catch (SQLException ex) {
                erreurLabel.setText("Erreur base de données.");
                ex.printStackTrace();
                event.consume();
            }
        });

        if (dialog.showAndWait().filter(b -> b == okType).isPresent()) {
            refresh();
        }
    }

    // ------------------------------------------------------------------
    // Annulation
    // ------------------------------------------------------------------

    private void handleAnnuler(Facture facture) {
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION,
                "Annuler la facture " + facture.getNumero() + " ?",
                ButtonType.YES, ButtonType.NO);
        confirmation.setHeaderText(null);

        if (confirmation.showAndWait().filter(b -> b == ButtonType.YES).isEmpty()) {
            return;
        }
        try {
            service.annulerFacture(currentUser, facture.getId());
            refresh();
        } catch (IllegalArgumentException e) {
            erreur(e.getMessage());
        } catch (SQLException e) {
            erreur("Erreur base de données.");
            e.printStackTrace();
        }
    }

    // ------------------------------------------------------------------
    // Reçu PDF
    // ------------------------------------------------------------------

    private void handleRecu(Facture ligneTable) {
        try {
            Optional<Facture> complete = service.findById(currentUser, ligneTable.getId());
            if (complete.isEmpty()) {
                erreur("Facture introuvable.");
                return;
            }
            Facture facture = complete.get();
            List<Paiement> paiements = service.findPaiements(currentUser, facture.getId());
            Parent payeur = service.findPayeur(facture.getEleveId()).orElse(null);

            FileChooser chooser = new FileChooser();
            chooser.setTitle("Enregistrer le reçu");
            chooser.setInitialFileName("recu-" + facture.getNumero() + ".pdf");
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF", "*.pdf"));

            File fichier = chooser.showSaveDialog(factureTable.getScene().getWindow());
            if (fichier == null) {
                return;
            }

            PDFUtil.genererRecu(facture, paiements, payeur, fichier);

            Alert ok = new Alert(Alert.AlertType.INFORMATION,
                    "Reçu enregistré :\n" + fichier.getAbsolutePath());
            ok.setHeaderText(null);
            ok.showAndWait();

        } catch (IllegalArgumentException e) {
            erreur(e.getMessage());
        } catch (SQLException | IOException e) {
            erreur("Impossible de générer le reçu.");
            e.printStackTrace();
        }
    }

    // ------------------------------------------------------------------
    // Utilitaires
    // ------------------------------------------------------------------

    private Dialog<ButtonType> creerDialogue(String titre, String sousTitre, VBox contenu) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(titre);
        dialog.initOwner(factureTable.getScene().getWindow());

        Label titreLabel = new Label(titre);
        titreLabel.getStyleClass().add("facture-dialog-title");
        Label sousTitreLabel = new Label(sousTitre);
        sousTitreLabel.getStyleClass().add("facture-subtitle");

        VBox racine = new VBox(6, titreLabel, sousTitreLabel, contenu);

        DialogPane pane = dialog.getDialogPane();
                pane.getStylesheets().addAll(factureTable.getScene().getStylesheets());
        pane.getStylesheets().add(
                getClass().getResource("/css/facturation.css").toExternalForm());
        pane.getStyleClass().add("facture-dialog");
        pane.setContent(racine);
        return dialog;
    }

    private VBox champ(String libelle, javafx.scene.Node saisie) {
        Label label = new Label(libelle);
        label.getStyleClass().add("facture-field-label");
        return new VBox(4, label, saisie);
    }

    private Button bouton(String texte) {
        Button b = new Button(texte);
        b.getStyleClass().add("facture-action-button");
        return b;
    }

    /** Accepte "250", "250.50" et "250,50". */
    private BigDecimal lireMontant(String texte) {
        if (texte == null || texte.isBlank()) {
            throw new IllegalArgumentException("Saisissez un montant.");
        }
        try {
            return new BigDecimal(texte.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Montant invalide.");
        }
    }

    private static String montant(BigDecimal valeur) {
        return valeur.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString() + " MAD";
    }

    private void erreur(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message);
        alert.setHeaderText(null);
        alert.showAndWait();
    }
}
