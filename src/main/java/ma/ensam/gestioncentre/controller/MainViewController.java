package ma.ensam.gestioncentre.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.text.Font;
import ma.ensam.gestioncentre.model.User;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import java.io.IOException;
import javafx.scene.control.Button;
import javafx.scene.layout.VBox;
import javafx.scene.layout.HBox;
import ma.ensam.gestioncentre.controller.AdminManagementController;

public class MainViewController {

    // Same fonts as the login screen, so this view also works if opened on its own.
    static {
        for (String file : new String[]{
                "WorkSans-Regular.ttf", "WorkSans-Bold.ttf",
                "Fraunces-Regular.ttf", "Fraunces-Bold.ttf",
                "FrauncesDisplay-Regular.ttf"}) {
            Font.loadFont(MainViewController.class.getResourceAsStream("/fonts/" + file), 12);
        }
    }

    @FXML
    private Label userLoginLabel;

    @FXML
    private Label userRoleLabel;

    @FXML
    private Label userInitialsLabel;

    @FXML
    private Button administrationButton;

    @FXML
    private VBox contentArea;

    @FXML
    private HBox navigationBar;

    private User currentUser;

    @FXML
    private void initialize() {
        setActiveNavigation("Centre");
    }

    public void setUser(User user) {
        this.currentUser = user;

        userLoginLabel.setText(user.getLogin());
        userRoleLabel.setText(letterSpaced(user.getRole().toUpperCase()));
        userInitialsLabel.setText(initialsOf(user.getLogin()));

        // Only administrators can see the Administration tab.
        administrationButton.setVisible("ADMIN".equals(user.getRole()));
        administrationButton.setManaged("ADMIN".equals(user.getRole()));
    }

    /** JavaFX CSS has no letter-spacing, so thin spaces are inserted between characters. */
    private static String letterSpaced(String text) {
        return String.join("\u2009", text.split(""));
    }

    /** "aymen.belkacem" or "Dr. Aymen Belkacem" -> "AB"; a single word -> its first letters. */
    private static String initialsOf(String name) {
        if (name == null || name.isBlank()) {
            return "?";
        }

        String[] parts = name.trim().split("[\\s._-]+");
        StringBuilder initials = new StringBuilder();

        for (String part : parts) {
            if (part.isEmpty() || part.equalsIgnoreCase("dr")) {
                continue;
            }
            initials.append(Character.toUpperCase(part.charAt(0)));
            if (initials.length() == 2) {
                break;
            }
        }

        if (initials.length() == 1 && parts[0].length() > 1) {
            initials.append(Character.toUpperCase(parts[0].charAt(1)));
        }

        return initials.length() == 0 ? "?" : initials.toString();
    }

    @FXML
    private void handleLogout() {
        try {
            // Load the login interface
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/login.fxml")
            );

            Parent loginRoot = loader.load();

            // Get the current application window
            Stage stage = (Stage) userLoginLabel.getScene().getWindow();
            // Clear the current user
            currentUser = null;

            // Return to the login screen
            Scene loginScene = new Scene(loginRoot);
            stage.setScene(loginScene);

            stage.setTitle("Centre de Soutien - Connexion");
            stage.centerOnScreen();

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void handleDashboard() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/dashboard.fxml")
            );

            Parent page = loader.load();
            contentArea.getChildren().setAll(page);

        } catch (IOException e) {
            e.printStackTrace();
        }
        setActiveNavigation("Centre");
    }

    @FXML
    private void handleStudents() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/eleves-view.fxml")
            );

            Parent page = loader.load();
            EleveController controller = loader.getController();
            controller.setCurrentUser(currentUser);

            contentArea.getChildren().setAll(page);

        } catch (IOException e) {
            e.printStackTrace();
        }
        setActiveNavigation("Pédagogie");
        System.out.println("Students selected");
    }

    @FXML
    private void handlePlanning() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/salles-emploi-view.fxml")
            );

            Parent page = loader.load();
            SallesEmploiController controller = loader.getController();
            controller.setCurrentUser(currentUser);

            contentArea.getChildren().setAll(page);

            setActiveNavigation("Organisation");
            System.out.println("Planning selected");

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // ---- PARTIE 6 : Facturation (onglet Finance) ----
    @FXML
    private void handleBilling() {

        // Finance réservée à ADMIN et SECRETAIRE (le service revérifie aussi)
        if (currentUser == null
                || (!"ADMIN".equals(currentUser.getRole())
                && !"SECRETAIRE".equals(currentUser.getRole()))) {
            return;
        }

        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/factures-view.fxml")
            );

            Parent page = loader.load();
            FactureController controller = loader.getController();
            controller.setCurrentUser(currentUser);

            contentArea.getChildren().setAll(page);

        } catch (IOException e) {
            e.printStackTrace();
        }
        setActiveNavigation("Finance");
    }

    @FXML
    private void handleTeachers() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/matieres-view.fxml")
            );

            Parent page = loader.load();
            MatiereController controller = loader.getController();
            controller.setCurrentUser(currentUser);

            contentArea.getChildren().setAll(page);

            setActiveNavigation("Enseignement");

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void handleCourses() {
        System.out.println("Courses selected");
    }

    @FXML
    private void handleEnrollments() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/inscriptions-view.fxml")
            );

            Parent page = loader.load();
            InscriptionController controller = loader.getController();
            controller.setCurrentUser(currentUser);

            contentArea.getChildren().setAll(page);

        } catch (IOException e) {
            e.printStackTrace();
        }
        setActiveNavigation("Inscriptions");
    }

    @FXML
    private void handleAttendance() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/presences-view.fxml")
            );

            Parent page = loader.load();
            PresenceController controller = loader.getController();
            controller.setCurrentUser(currentUser);

            contentArea.getChildren().setAll(page);

        } catch (IOException e) {
            e.printStackTrace();
        }
        setActiveNavigation("Présences");
    }


    @FXML
    private void handleAdministration() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/admin-management.fxml")
            );

            Parent page = loader.load();
            AdminManagementController controller = loader.getController();
            controller.setCurrentAdmin(currentUser);

            contentArea.getChildren().setAll(page);

            setActiveNavigation("Administration");

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void setActiveNavigation(String selectedSection) {

        for (javafx.scene.Node node : navigationBar.getChildren()) {

            if (node instanceof Button button) {

                button.getStyleClass().remove("active");

                if (button.getText().equals(selectedSection)) {
                    button.getStyleClass().add("active");
                }
            }
        }
    }
}
