package ma.ensam.gestioncentre.controller;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.util.StringConverter;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.Priority;
import javafx.stage.Screen;
import ma.ensam.gestioncentre.model.Cours;
import ma.ensam.gestioncentre.model.Eleve;
import ma.ensam.gestioncentre.model.Facture;
import ma.ensam.gestioncentre.model.ModePaiement;
import ma.ensam.gestioncentre.model.Paiement;
import ma.ensam.gestioncentre.model.Parent;
import ma.ensam.gestioncentre.model.StatutFacture;
import ma.ensam.gestioncentre.model.TypeRemise;
import ma.ensam.gestioncentre.model.User;
import ma.ensam.gestioncentre.service.EleveService;
import ma.ensam.gestioncentre.service.FacturationService;
import ma.ensam.gestioncentre.util.CalendrierScolaire;
import ma.ensam.gestioncentre.util.PDFUtil;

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
            private final Button modifier = bouton("Modifier");
            private final Button recu = bouton("Reçu PDF");
            private final Button annuler = bouton("Annuler");
            private final HBox box = new HBox(6, encaisser, modifier, recu, annuler);

            {
                annuler.getStyleClass().add("facture-danger-button");
                encaisser.setOnAction(e -> handleEncaisser(getTableView().getItems().get(getIndex())));
                modifier.setOnAction(e -> handleModifier(getTableView().getItems().get(getIndex())));
                recu.setOnAction(e -> handleRecu(getTableView().getItems().get(getIndex())));
                annuler.setOnAction(e -> handleAnnuler(getTableView().getItems().get(getIndex())));
            }
                // ------------------------------------------------------------------
    // Modification de la remise
    // ------------------------------------------------------------------

    private void handleModifier(Facture facture) {

        TextField remiseField = new TextField(
                facture.getRemise().setScale(2, java.math.RoundingMode.HALF_UP).toPlainString());
        TextField motifField = new TextField(
                facture.getMotifRemise() == null ? "" : facture.getMotifRemise());
        motifField.setPromptText("Motif (ex. Promotion rentrée, fratrie)");

        Label brutLabel = new Label("Montant brut : " + montant(facture.getMontantBrut()));
        Label totalLabel = new Label();
        totalLabel.getStyleClass().add("facture-total");
        Label erreurLabel = new Label();
        erreurLabel.getStyleClass().add("facture-error");

        Runnable apercu = () -> {
            try {
                BigDecimal r = remiseField.getText() == null || remiseField.getText().isBlank()
                        ? BigDecimal.ZERO : lireMontant(remiseField.getText());
                totalLabel.setText("Nouveau total : "
                        + montant(facture.getMontantBrut().subtract(r)));
                erreurLabel.setText("");
            } catch (IllegalArgumentException ex) {
                totalLabel.setText("");
                erreurLabel.setText(ex.getMessage());
            }
        };
        remiseField.textProperty().addListener((o, a, b) -> apercu.run());
        apercu.run();

        VBox contenu = new VBox(14,
                brutLabel,
                champ("Remise totale (MAD)", remiseField),
                champ("Motif", motifField),
                totalLabel, erreurLabel);
        contenu.setPadding(new Insets(10));
        contenu.setPrefWidth(420);

        Dialog<ButtonType> dialog = creerDialogue("Modifier la facture",
                facture.getNumero() + " - " + facture.getEleveNom(), contenu);
        ButtonType okType = new ButtonType("Enregistrer", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, okType);

        Button ok = (Button) dialog.getDialogPane().lookupButton(okType);
        ok.getStyleClass().add("facture-primary-button");
        ok.addEventFilter(ActionEvent.ACTION, event -> {
            try {
                BigDecimal r = remiseField.getText() == null || remiseField.getText().isBlank()
                        ? BigDecimal.ZERO : lireMontant(remiseField.getText());
                service.modifierRemise(currentUser, facture.getId(), r, motifField.getText());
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

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getIndex() < 0 || getIndex() >= getTableView().getItems().size()) {
                    setGraphic(null);
                    return;
                }
                Facture f = getTableView().getItems().get(getIndex());
                boolean annulee = f.getStatut() == StatutFacture.ANNULEE;
                boolean ouverte = f.getStatut() == StatutFacture.IMPAYEE
                        || f.getStatut() == StatutFacture.PARTIELLE;
                boolean modifiable = f.getStatut() == StatutFacture.IMPAYEE
                        && f.getMontantPaye().signum() == 0;

                encaisser.setVisible(ouverte);
                encaisser.setManaged(ouverte);

                // Modifier et Annuler : visibles sauf si annulée, grisés si impossibles
                modifier.setVisible(!annulee);
                modifier.setManaged(!annulee);
                modifier.setDisable(!modifiable);
                annuler.setVisible(!annulee);
                annuler.setManaged(!annulee);
                annuler.setDisable(!modifiable);

                recu.setVisible(!annulee);
                recu.setManaged(!annulee);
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
        List<Cours> coursListe;
        try {
            eleves = eleveService.findAll();
            coursListe = service.findCours(currentUser);
        } catch (SQLException | IllegalArgumentException e) {
            erreur("Impossible de charger les données.");
            return;
        }
        if (eleves.isEmpty()) {
            erreur("Créez d'abord au moins un élève.");
            return;
        }

        // --- Champs ---
        ComboBox<Eleve> eleveBox = new ComboBox<>(FXCollections.observableArrayList(eleves));
        eleveBox.setPromptText("Choisir un élève");
        eleveBox.setMaxWidth(Double.MAX_VALUE);

        ComboBox<Cours> coursBox = new ComboBox<>(FXCollections.observableArrayList(coursListe));
        coursBox.setPromptText("Choisir un cours du catalogue");
        coursBox.setMaxWidth(Double.MAX_VALUE);
        Button saisieLibre = bouton("Saisie libre");

        TextField prestationField = new TextField();
        prestationField.setPromptText("Ex. Frais d'inscription");
        TextField tarifField = new TextField();
        tarifField.setPromptText("Tarif par mois (MAD)");

        YearMonth courant = YearMonth.now();
        YearMonth debutAnnee = CalendrierScolaire.debutAnneeScolaire(courant);
        ObservableList<YearMonth> moisListe = FXCollections.observableArrayList(
                IntStream.range(0, 24)
                        .mapToObj(debutAnnee::plusMonths)
                        .filter(CalendrierScolaire::estMoisScolaire)
                        .toList());
        YearMonth parDefaut = CalendrierScolaire.estMoisScolaire(courant) ? courant : debutAnnee;

        StringConverter<YearMonth> convertisseur = new StringConverter<>() {
            @Override public String toString(YearMonth m) {
                return m == null ? "" : FacturationService.libelleMois(m);
            }
            @Override public YearMonth fromString(String s) { return null; }
        };

        ComboBox<YearMonth> debutBox = new ComboBox<>(moisListe);
        ComboBox<YearMonth> finBox = new ComboBox<>(moisListe);
        debutBox.setConverter(convertisseur);
        finBox.setConverter(convertisseur);
        debutBox.setValue(parDefaut);
        finBox.setValue(parDefaut);
        debutBox.setMaxWidth(Double.MAX_VALUE);
        finBox.setMaxWidth(Double.MAX_VALUE);

        Button anneeComplete = bouton("Toute l'année");
        Button jusquALaFin = bouton("Jusqu'à la fin de l'année");

        ComboBox<TypeRemise> typeBox =
                new ComboBox<>(FXCollections.observableArrayList(TypeRemise.values()));
        typeBox.setValue(TypeRemise.AUCUNE);
        typeBox.setMaxWidth(Double.MAX_VALUE);
        TextField valeurField = new TextField();
        valeurField.setPromptText("Valeur");
        valeurField.setDisable(true);
        TextField motifField = new TextField();
        motifField.setPromptText("Motif (ex. Promotion rentrée, fratrie)");
        motifField.setDisable(true);

        Label infoFin = new Label();
        infoFin.getStyleClass().add("facture-subtitle");
        Label resume = new Label();
        resume.getStyleClass().add("facture-total");
        Label erreurLabel = new Label();
        erreurLabel.getStyleClass().add("facture-error");

        // --- Aperçu en direct (aucun enregistrement) ---
        Runnable apercu = () -> {
            try {
                Eleve eleve = eleveBox.getValue();
                if (eleve == null) {
                    resume.setText("");
                    erreurLabel.setText("Choisissez un élève.");
                    return;
                }
                FacturationService.Devis d = service.calculerDevis(
                        prestationField.getText(),
                        lireMontant(tarifField.getText()),
                        debutBox.getValue(), finBox.getValue(),
                        typeBox.getValue(),
                        typeBox.getValue() == TypeRemise.AUCUNE
                                ? null : lireMontant(valeurField.getText()),
                        motifField.getText(),
                        eleve.getNiveau());
                resume.setText(d.lignes().size() + " mois  |  Brut : " + montant(d.brut())
                        + "  |  Remise : " + montant(d.remise())
                        + "  |  À payer : " + montant(d.total()));
                erreurLabel.setText("");
            } catch (IllegalArgumentException ex) {
                resume.setText("");
                erreurLabel.setText(ex.getMessage());
            }
        };

        // --- Choix d'un cours : intitulé et tarif repris, champs verrouillés ---
        coursBox.valueProperty().addListener((o, a, cours) -> {
            boolean choisi = cours != null;
            prestationField.setDisable(choisi);
            tarifField.setDisable(choisi);
            if (choisi) {
                prestationField.setText(cours.getIntitule());
                tarifField.setText(cours.getTarif().toPlainString());
            }
            apercu.run();
        });
        saisieLibre.setOnAction(e -> {
            coursBox.setValue(null);
            prestationField.clear();
            tarifField.clear();
        });

        // --- Mois de fin selon le niveau de l'élève ---
        eleveBox.valueProperty().addListener((o, a, eleve) -> {
            if (eleve != null) {
                YearMonth ref = debutBox.getValue() == null ? parDefaut : debutBox.getValue();
                YearMonth fin = FacturationService.finAnneePourNiveau(ref, eleve.getNiveau());
                infoFin.setText("Niveau « " + eleve.getNiveau() + " » : cours jusqu'à "
                        + FacturationService.libelleMois(fin) + ".");
            }
            apercu.run();
        });

        anneeComplete.setOnAction(e -> {
            Eleve eleve = eleveBox.getValue();
            YearMonth ref = debutBox.getValue() == null ? parDefaut : debutBox.getValue();
            debutBox.setValue(CalendrierScolaire.debutAnneeScolaire(ref));
            finBox.setValue(FacturationService.finAnneePourNiveau(ref,
                    eleve == null ? null : eleve.getNiveau()));
        });
        jusquALaFin.setOnAction(e -> {
            Eleve eleve = eleveBox.getValue();
            YearMonth ref = debutBox.getValue() == null ? parDefaut : debutBox.getValue();
            finBox.setValue(FacturationService.finAnneePourNiveau(ref,
                    eleve == null ? null : eleve.getNiveau()));
        });

        prestationField.textProperty().addListener((o, a, b) -> apercu.run());
        tarifField.textProperty().addListener((o, a, b) -> apercu.run());
        valeurField.textProperty().addListener((o, a, b) -> apercu.run());
        motifField.textProperty().addListener((o, a, b) -> apercu.run());
        debutBox.valueProperty().addListener((o, a, b) -> apercu.run());
        finBox.valueProperty().addListener((o, a, b) -> apercu.run());
        typeBox.valueProperty().addListener((o, a, b) -> {
            boolean avecRemise = b != TypeRemise.AUCUNE;
            valeurField.setDisable(!avecRemise);
            motifField.setDisable(!avecRemise);
            apercu.run();
        });

        // --- Mise en page compacte ---
        HBox coursLigne = new HBox(6, coursBox, saisieLibre);
        coursLigne.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(coursBox, Priority.ALWAYS);

        VBox prestationBloc = champ("Prestation", prestationField);
        VBox tarifBloc = champ("Tarif mensuel (MAD)", tarifField);
        tarifBloc.setPrefWidth(170);
        tarifBloc.setMinWidth(170);
        HBox ligneTarif = rangee(prestationBloc, tarifBloc);
        HBox.setHgrow(tarifBloc, Priority.NEVER);

        debutBox.setPrefWidth(170);
        finBox.setPrefWidth(170);
        HBox boutonsMois = new HBox(6, anneeComplete, jusquALaFin);
        boutonsMois.setAlignment(Pos.BOTTOM_LEFT);
        // Mêmes hauteurs que les listes de mois
        anneeComplete.minHeightProperty().bind(debutBox.heightProperty());
        anneeComplete.prefHeightProperty().bind(debutBox.heightProperty());
        jusquALaFin.minHeightProperty().bind(debutBox.heightProperty());
        jusquALaFin.prefHeightProperty().bind(debutBox.heightProperty());

        HBox ligneMois = new HBox(14, champ("Du mois", debutBox),
                champ("Au mois (inclus)", finBox), boutonsMois);
        ligneMois.setAlignment(Pos.BOTTOM_LEFT);

        VBox typeBloc = champ("Remise / promotion", typeBox);
        VBox valeurBloc = champ("Valeur", valeurField);
        typeBloc.setPrefWidth(190);
        valeurBloc.setPrefWidth(110);
        HBox ligneRemise = rangee(typeBloc, valeurBloc, champ("Motif", motifField));
        HBox.setHgrow(typeBloc, Priority.NEVER);
        HBox.setHgrow(valeurBloc, Priority.NEVER);

        VBox contenu = new VBox(18,
                rangee(champ("Élève", eleveBox), champ("Cours du catalogue", coursLigne)),
                ligneTarif,
                ligneMois,
                infoFin,
                ligneRemise,
                resume, erreurLabel);
        contenu.setPadding(new Insets(4));
        contenu.setPrefWidth(640);

        // Défilement : le formulaire ne dépasse jamais de l'écran
        ScrollPane defilement = new ScrollPane(contenu);
        defilement.setFitToWidth(true);
        defilement.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        defilement.getStyleClass().add("facture-scroll");
        double hauteurMax = Screen.getPrimary().getVisualBounds().getHeight() - 260;
        defilement.setPrefViewportHeight(Math.min(520, hauteurMax));
        Dialog<ButtonType> dialog = creerDialogue("Nouvelle facture",
                "Choisissez un cours ou saisissez librement, puis la période.", defilement);     
       
       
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
                BigDecimal valeur = typeBox.getValue() == TypeRemise.AUCUNE
                        ? null : lireMontant(valeurField.getText());

                if (coursBox.getValue() != null) {
                    service.creerFactureCours(currentUser, eleve.getId(),
                            coursBox.getValue().getId(),
                            debutBox.getValue(), finBox.getValue(),
                            typeBox.getValue(), valeur, motifField.getText());
                } else {
                    service.creerFactureMensuelle(currentUser, eleve.getId(),
                            prestationField.getText(), lireMontant(tarifField.getText()),
                            debutBox.getValue(), finBox.getValue(),
                            typeBox.getValue(), valeur, motifField.getText());
                }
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

        private Dialog<ButtonType> creerDialogue(String titre, String sousTitre, Node contenu) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(titre);
        dialog.initOwner(factureTable.getScene().getWindow());

        Label titreLabel = new Label(titre);
        titreLabel.getStyleClass().add("facture-dialog-title");
        Label sousTitreLabel = new Label(sousTitre);
        sousTitreLabel.getStyleClass().add("facture-subtitle");

        VBox racine = new VBox(4, titreLabel, sousTitreLabel, contenu);

        DialogPane pane = dialog.getDialogPane();
        pane.getStylesheets().addAll(factureTable.getScene().getStylesheets());
        pane.getStylesheets().add(
                getClass().getResource("/css/facturation.css").toExternalForm());
        pane.getStyleClass().add("facture-dialog");
        pane.setContent(racine);

        // Bouton Annuler : même style que les autres fenêtres de l'application
        dialog.setOnShowing(e -> {
            Node annuler = pane.lookupButton(ButtonType.CANCEL);
            if (annuler != null) {
                annuler.getStyleClass().add("facture-secondary-button");
            }
        });

        // Ordre des boutons : Annuler à gauche, action principale à droite
        dialog.setOnShown(e -> {
            Node barre = pane.lookup(".button-bar");
            if (barre instanceof ButtonBar bar) {
                bar.setButtonOrder(ButtonBar.BUTTON_ORDER_NONE);
            }
        });

        return dialog;
    }

    private HBox rangee(Node... noeuds) {
        HBox ligne = new HBox(14, noeuds);      // était 10
        for (Node n : noeuds) {
            HBox.setHgrow(n, Priority.ALWAYS);
        }
        return ligne;
    }

    private VBox champ(String libelle, javafx.scene.Node saisie) {
        Label label = new Label(libelle);
        label.getStyleClass().add("facture-field-label");
        return new VBox(6, label, saisie);       // était 4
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
