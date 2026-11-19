package ma.ensam.gestioncentre.controller;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.StringConverter;

import ma.ensam.gestioncentre.model.Eleve;
import ma.ensam.gestioncentre.model.Parent;
import ma.ensam.gestioncentre.model.ParentLien;
import ma.ensam.gestioncentre.model.User;
import ma.ensam.gestioncentre.service.ParentService;

import java.sql.SQLException;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class EleveParentsController {

    @FXML private Label titleLabel;

    @FXML private TableView<ParentLien> linkedTable;
    @FXML private TableColumn<ParentLien, String> nomColumn;
    @FXML private TableColumn<ParentLien, String> telephoneColumn;
    @FXML private TableColumn<ParentLien, String> payeurColumn;
    @FXML private TableColumn<ParentLien, Void> actionsColumn;

    // Partie réservée à ADMIN et SECRETAIRE
    @FXML private VBox writePane;
    @FXML private ComboBox<Parent> parentCombo;
    @FXML private CheckBox payeurCheck;
    @FXML private TextField newNomField;
    @FXML private TextField newTelephoneField;

    @FXML private Label messageLabel;
    @FXML private Button closeButton;

    private final ParentService parentService = new ParentService();

    private User currentUser;
    private Eleve eleve;

    @FXML
    public void initialize() {
        configureTable();

        parentCombo.setPromptText("Choisir un parent");
        parentCombo.setConverter(new StringConverter<Parent>() {
            @Override
            public String toString(Parent parent) {
                return parent == null
                        ? ""
                        : parent.getNom() + " — " + parent.getTelephone();
            }

            @Override
            public Parent fromString(String text) {
                return null;
            }
        });
    }

    /** Appelé par EleveController juste après le chargement de la fenêtre. */
    public void setContext(User currentUser, Eleve eleve) {
        this.currentUser = currentUser;
        this.eleve = eleve;

        titleLabel.setText("Parents de " + eleve.getNomComplet());

        boolean canWrite = canWrite();
        writePane.setVisible(canWrite);
        writePane.setManaged(canWrite);
        actionsColumn.setVisible(canWrite);

        reload();
    }

    private boolean canWrite() {
        return currentUser != null
                && ("ADMIN".equals(currentUser.getRole())
                || "SECRETAIRE".equals(currentUser.getRole()));
    }

    private void configureTable() {

        nomColumn.setCellValueFactory(cellData ->
                new SimpleStringProperty(cellData.getValue().getParent().getNom())
        );

        telephoneColumn.setCellValueFactory(cellData ->
                new SimpleStringProperty(
                        cellData.getValue().getParent().getTelephone()
                )
        );

        payeurColumn.setCellValueFactory(cellData ->
                new SimpleStringProperty(
                        cellData.getValue().isPayeur() ? "Payeur" : ""
                )
        );

        actionsColumn.setMinWidth(210);
        actionsColumn.setPrefWidth(210);

        actionsColumn.setCellFactory(column -> new TableCell<>() {

            private final Button payeurButton = new Button("Payeur");
            private final Button unlinkButton = new Button("Délier");

            {
                payeurButton.getStyleClass().add("edit-button");
                unlinkButton.getStyleClass().add("deactivate-button");

                payeurButton.setOnAction(event -> {
                    ParentLien lien = getTableView().getItems().get(getIndex());
                    handleDefinePayeur(lien);
                });

                unlinkButton.setOnAction(event -> {
                    ParentLien lien = getTableView().getItems().get(getIndex());
                    handleUnlink(lien);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);

                if (empty || getIndex() >= getTableView().getItems().size()) {
                    setGraphic(null);
                } else {
                    ParentLien lien = getTableView().getItems().get(getIndex());

                    HBox buttons = lien.isPayeur()
                            ? new HBox(5, unlinkButton)
                            : new HBox(5, payeurButton, unlinkButton);

                    buttons.setAlignment(Pos.CENTER);
                    setGraphic(buttons);
                }
            }
        });
    }

    // Recharge les parents liés et la liste des parents encore disponibles
    private void reload() {

        try {
            List<ParentLien> liens = parentService.findByEleve(eleve.getId());

            linkedTable.setItems(FXCollections.observableArrayList(liens));

            Set<Integer> linkedIds = liens.stream()
                    .map(lien -> lien.getParent().getId())
                    .collect(Collectors.toSet());

            List<Parent> available = parentService.findAll().stream()
                    .filter(parent -> !linkedIds.contains(parent.getId()))
                    .collect(Collectors.toList());

            parentCombo.setItems(FXCollections.observableArrayList(available));
            parentCombo.setValue(null);

        } catch (SQLException e) {
            e.printStackTrace();
            messageLabel.setText("Erreur lors du chargement des parents.");
        }
    }

    @FXML
    private void handleLink() {

        Parent selected = parentCombo.getValue();

        if (selected == null) {
            messageLabel.setText("Veuillez choisir un parent dans la liste.");
            return;
        }

        try {
            parentService.linkParent(
                    currentUser,
                    eleve.getId(),
                    selected.getId(),
                    payeurCheck.isSelected()
            );

            payeurCheck.setSelected(false);
            messageLabel.setText("");
            reload();

        } catch (IllegalArgumentException e) {

            messageLabel.setText(e.getMessage());

        } catch (SQLException e) {

            e.printStackTrace();
            messageLabel.setText("Une erreur est survenue lors de la liaison.");
        }
    }

    @FXML
    private void handleCreateAndLink() {

        try {
            int parentId = parentService.createParent(
                    currentUser,
                    newNomField.getText(),
                    newTelephoneField.getText()
            );

            parentService.linkParent(
                    currentUser,
                    eleve.getId(),
                    parentId,
                    payeurCheck.isSelected()
            );

            newNomField.clear();
            newTelephoneField.clear();
            payeurCheck.setSelected(false);
            messageLabel.setText("");
            reload();

        } catch (IllegalArgumentException e) {

            messageLabel.setText(e.getMessage());

        } catch (SQLException e) {

            e.printStackTrace();
            messageLabel.setText("Une erreur est survenue lors de la création.");
        }
    }

    private void handleDefinePayeur(ParentLien lien) {

        try {
            parentService.definePayeur(
                    currentUser,
                    eleve.getId(),
                    lien.getParent().getId()
            );

            messageLabel.setText("");
            reload();

        } catch (IllegalArgumentException e) {

            messageLabel.setText(e.getMessage());

        } catch (SQLException e) {

            e.printStackTrace();
            messageLabel.setText("Impossible de définir le payeur.");
        }
    }

    private void handleUnlink(ParentLien lien) {

        try {
            parentService.unlinkParent(
                    currentUser,
                    eleve.getId(),
                    lien.getParent().getId()
            );

            messageLabel.setText("");
            reload();

        } catch (IllegalArgumentException e) {

            messageLabel.setText(e.getMessage());

        } catch (SQLException e) {

            e.printStackTrace();
            messageLabel.setText("Impossible de délier ce parent.");
        }
    }

    @FXML
    private void handleClose() {
        Stage stage = (Stage) closeButton.getScene().getWindow();
        stage.close();
    }
}
