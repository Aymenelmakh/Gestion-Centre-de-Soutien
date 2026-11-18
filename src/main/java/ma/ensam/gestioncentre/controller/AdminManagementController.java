package ma.ensam.gestioncentre.controller;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;

import ma.ensam.gestioncentre.dao.UserDAO;
import ma.ensam.gestioncentre.model.User;

import java.sql.SQLException;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;
import java.io.IOException;
import javafx.scene.control.Alert;
import javafx.scene.control.TableCell;
import javafx.util.Callback;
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

        actionsColumn.setMinWidth(330);
        actionsColumn.setPrefWidth(330);

        actionsColumn.setCellFactory(column -> new TableCell<>() {

            private final Button actionButton = new Button();
            private final Button editButton = new Button("Modifier");
            private final Button resetButton = new Button("Mot de passe");
            {
                actionButton.setOnAction(event -> {
                    User selectedUser = getTableView()
                            .getItems()
                            .get(getIndex());

                    String newStatus = "ACTIF".equals(selectedUser.getStatut())
                            ? "INACTIF"
                            : "ACTIF";

                    try {
                        userManagementService.changeUserStatus(
                                selectedUser.getId(),
                                currentAdmin.getId(),
                                newStatus
                        );

                        loadUsers();

                    } catch (IllegalArgumentException e) {

                        CustomDialog.showInfo(
                                usersTable.getScene().getWindow(),
                                "Action impossible",
                                e.getMessage()
                        );

                    } catch (SQLException e) {
                        e.printStackTrace();
                        showError("Impossible de modifier le statut du compte.");
                    }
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

    private void loadUsers() {

        try {
            var users = userDAO.findAll();

            usersTable.setItems(
                    FXCollections.observableArrayList(users)
            );

            int count = users.size();

            userCountLabel.setText(
                    count + (count <= 1
                            ? " utilisateur"
                            : " utilisateurs")
            );

        } catch (SQLException e) {
            e.printStackTrace();
            userCountLabel.setText(
                    "Erreur lors du chargement des utilisateurs"
            );
        }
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
            dialog.showAndWait();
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
        Alert alert = new Alert(Alert.AlertType.ERROR);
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
            dialog.showAndWait();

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
            dialog.showAndWait();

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
