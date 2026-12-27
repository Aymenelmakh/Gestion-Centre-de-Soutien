package ma.ensam.gestioncentre.controller;

import ma.ensam.gestioncentre.ui.UiJob;
import ma.ensam.gestioncentre.ui.AtelierMotion;
import ma.ensam.gestioncentre.ui.AtelierIcon;
import ma.ensam.gestioncentre.ui.AtelierAlert;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;

import ma.ensam.gestioncentre.dao.UserDAO;
import ma.ensam.gestioncentre.model.User;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;
import java.io.IOException;
import javafx.scene.control.Alert;
import javafx.scene.control.TableCell;
import ma.ensam.gestioncentre.util.CustomDialog;

import ma.ensam.gestioncentre.service.UserManagementService;
import javafx.scene.layout.HBox;
import javafx.geometry.Pos;

public class AdminManagementController {

    @FXML private Button addUserButton;

    @FXML private Label userCountLabel;

    @FXML private TableView<User> usersTable;

    @FXML private TableColumn<User, String> nameColumn;
    @FXML private TableColumn<User, String> loginColumn;
    @FXML private TableColumn<User, String> emailColumn;
    @FXML private TableColumn<User, String> roleColumn;
    @FXML private TableColumn<User, String> statusColumn;
    @FXML private TableColumn<User, Void> actionsColumn;

    private final UserDAO userDAO = new UserDAO();

    private User currentAdmin;

    @FXML
    public void initialize() {
        configureTable();
        loadUsers();
    }

    private void configureTable() {

        nameColumn.setCellValueFactory(
                new PropertyValueFactory<>("nom")
        );

        loginColumn.setCellValueFactory(
                new PropertyValueFactory<>("login")
        );

        emailColumn.setCellValueFactory(
                new PropertyValueFactory<>("email")
        );

        roleColumn.setCellValueFactory(
                new PropertyValueFactory<>("role")
        );

        statusColumn.setCellValueFactory(
                new PropertyValueFactory<>("statut")
        );

        actionsColumn.setMinWidth(226);
        actionsColumn.setPrefWidth(226);

        actionsColumn.setCellFactory(column -> new TableCell<>() {

            private final Button actionButton = new Button();
            private final Button editButton = AtelierIcon.action("edit", "Modifier");
            private final Button resetButton = AtelierIcon.action("key", "Réinitialiser le mot de passe");
            {
                actionButton.setOnAction(event -> {
                    User selectedUser = getTableView()
                            .getItems()
                            .get(getIndex());

                    String newStatus = "ACTIF".equals(selectedUser.getStatut())
                            ? "INACTIF"
                            : "ACTIF";

                    UiJob.change(usersTable, () -> userManagementService.changeUserStatus(
                            selectedUser.getId(), currentAdmin.getId(), newStatus),
                            AdminManagementController.this::loadUsers);
                });
            }

            {
                editButton.getStyleClass().add("edit-button");

                editButton.setOnAction(event -> {
                    User selectedUser = getTableView()
                            .getItems()
                            .get(getIndex());

                    handleEditUser(selectedUser);
                });
            }

            {
                resetButton.getStyleClass().add("reset-button");

                resetButton.setOnAction(event -> {
                    User selectedUser = getTableView()
                            .getItems()
                            .get(getIndex());

                    handleResetPassword(selectedUser);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);

                if (empty || getIndex() >= getTableView().getItems().size()) {
                    setGraphic(null);
                } else {
                    User user = getTableView().getItems().get(getIndex());

                    boolean isActive = "ACTIF".equals(user.getStatut());

                    actionButton.setText(
                            isActive ? "Désactiver" : "Activer"
                    );

                    actionButton.getStyleClass().removeAll(
                            "activate-button",
                            "deactivate-button"
                    );

                    actionButton.getStyleClass().add(
                            isActive ? "deactivate-button" : "activate-button"
                    );

                    HBox buttons = new HBox(
                            5,
                            editButton,
                            resetButton,
                            actionButton
                    );

                    buttons.setAlignment(Pos.CENTER);
                    setGraphic(buttons);
                }
            }
        });
    }

    private final UiJob results = new UiJob();

    private void loadUsers() {
        String term = "";
        userCountLabel.setText("Chargement…");
        results.submit(usersTable, !term.isEmpty(), () -> userDAO.findAll(), rows -> {
            usersTable.setItems(FXCollections.observableArrayList(rows));
            usersTable.sort();
            userCountLabel.setText(rows.size() + " utilisateur" + (rows.size() > 1 ? "s" : ""));
        }, error -> userCountLabel.setText("Chargement impossible"));
    }

    @FXML
    private void handleAddUser() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/add-user.fxml")
            );

            Parent root = loader.load();

            Stage dialog = new Stage();
            dialog.setTitle("Ajouter un utilisateur");
            dialog.initModality(Modality.APPLICATION_MODAL);

            Window owner = addUserButton.getScene().getWindow();
            dialog.initOwner(owner);

            Scene scene = new Scene(root);
            scene.getStylesheets().add(
                    getClass().getResource("/css/main.css").toExternalForm()
            );

            dialog.setScene(scene);
            dialog.setResizable(false);
            AtelierMotion.showForm(dialog);
            loadUsers();

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private final UserManagementService userManagementService =
            new UserManagementService();

    public void setCurrentAdmin(User currentAdmin) {
        this.currentAdmin = currentAdmin;
    }

    private void showError(String message) {
        Alert alert = new AtelierAlert(Alert.AlertType.ERROR);
        alert.setTitle("Gestion des utilisateurs");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void handleEditUser(User user) {

        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/edit-user.fxml")
            );

            Parent root = loader.load();

            EditUserController controller = loader.getController();
            controller.setUser(user);
            controller.setCurrentAdminId(currentAdmin.getId());

            Stage dialog = new Stage();
            dialog.setTitle("Modifier un utilisateur");
            dialog.initModality(Modality.APPLICATION_MODAL);

            Window owner = usersTable.getScene().getWindow();
            dialog.initOwner(owner);

            Scene scene = new Scene(root);

            scene.getStylesheets().add(
                    getClass().getResource("/css/main.css").toExternalForm()
            );

            dialog.setScene(scene);
            dialog.setResizable(false);
            AtelierMotion.showForm(dialog);

            loadUsers();

        } catch (IOException e) {
            e.printStackTrace();
            showError("Impossible d'ouvrir la fenêtre de modification.");
        }
    }

    private void handleResetPassword(User user) {

        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/reset-password.fxml")
            );

            Parent root = loader.load();

            ResetPasswordController controller = loader.getController();
            controller.setUserId(user.getId());

            Stage dialog = new Stage();
            dialog.setTitle("Réinitialiser le mot de passe");
            dialog.initModality(Modality.APPLICATION_MODAL);

            Window owner = usersTable.getScene().getWindow();
            dialog.initOwner(owner);

            Scene scene = new Scene(root);

            scene.getStylesheets().add(
                    getClass().getResource("/css/main.css").toExternalForm()
            );

            dialog.setScene(scene);
            dialog.setResizable(false);
            AtelierMotion.showForm(dialog);

            if (controller.isResetSuccessful()) {
                CustomDialog.showInfo(
                        owner,
                        "Mot de passe réinitialisé",
                        "Le mot de passe de " + user.getNom()
                                + " a été réinitialisé avec succès."
                );
            }

        } catch (IOException e) {
            e.printStackTrace();
            showError("Impossible d'ouvrir la fenêtre de réinitialisation.");
        }
    }
}
