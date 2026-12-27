package ma.ensam.gestioncentre.controller;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import ma.ensam.gestioncentre.model.User;
import ma.ensam.gestioncentre.ui.*;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

public class MainViewController {
    static { AtelierFonts.load(); }

    @FXML private Label userLoginLabel, userRoleLabel, userInitialsLabel, brand;
    @FXML private Button administrationButton, financeButton, logout;
    @FXML private VBox contentArea, navigationBar, rail;
    @FXML private ScrollPane viewport;
    @FXML private CheckBox reduce;
    @FXML private TextField finder;
    private List<Button> pages;
    private User currentUser;
    private PresenceController attendance;
    private boolean compact;
    private boolean narrow;

    @FXML private void initialize() {
        javafx.event.EventHandler<javafx.stage.WindowEvent> guard = event -> {
            if (attendance != null && !attendance.canLeave()) event.consume();
        };
        var close = javafx.stage.WindowEvent.WINDOW_CLOSE_REQUEST;
        contentArea.sceneProperty().flatMap(Scene::windowProperty).addListener((o, old, window) -> {
            if (old != null) old.removeEventFilter(close, guard);
            if (window != null) window.addEventFilter(close, guard);
        });
        pages = navigationBar.getChildren().stream().filter(Button.class::isInstance).map(Button.class::cast).toList();
        reduce.setSelected(AtelierMotion.reduced());
        reduce.setDisable(Boolean.getBoolean("atelier.reduceMotion"));
        reduce.setOnAction(e -> AtelierMotion.setReduced(reduce.isSelected()));
        finder.textProperty().addListener(o -> filter());
        rail.sceneProperty().flatMap(Scene::widthProperty).subscribe(width -> {
            if (width == null || width.doubleValue() <= 0) return;
            boolean next = width.doubleValue() < 1140;
            if (narrow != next) {
                narrow = next;
                resize(narrow);
            }
        });
        AtelierMotion.install(rail.getParent());
    }

    private void filter() {
        String term = fold(finder.getText());
        for (Button b : pages) {
            boolean show = allowed(b) && fold(b.getText()).contains(term);
            b.setVisible(show);
            b.setManaged(show);
        }
        finder.pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("empty-result"),
                pages.stream().noneMatch(Button::isVisible));
    }

    private static String fold(String value) {
        return java.text.Normalizer.normalize(value.trim().toLowerCase(Locale.FRENCH),
                java.text.Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
    }

    private boolean allowed(Button b) {
        if (currentUser == null) return false;
        boolean admin = "ADMIN".equals(currentUser.getRole());
        if (b == administrationButton) return admin;
        return b != financeButton || admin || "SECRETAIRE".equals(currentUser.getRole());
    }

    @FXML private void findModule() {
        pages.stream().filter(Button::isVisible).findFirst().ifPresent(Button::fire);
    }

    @FXML private void toggleRail() {
        resize(!compact);
        AtelierMotion.reveal(navigationBar);
    }

    private void resize(boolean small) {
        compact = small;
        brand.setVisible(!small);
        brand.setManaged(!small);
        rail.pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("compact"), small);
        java.util.stream.Stream.concat(pages.stream(), java.util.stream.Stream.of(logout)).forEach(b -> {
            b.setContentDisplay(small ? ContentDisplay.GRAPHIC_ONLY : ContentDisplay.LEFT);
            b.setTooltip(small ? new Tooltip(b.getText()) : null);
            b.setAccessibleText(b.getText());
        });
    }

    public void setUser(User user) {
        currentUser = user;
        String name = user.getNom() == null || user.getNom().isBlank() ? user.getLogin() : user.getNom();
        userLoginLabel.setText(name);
        userRoleLabel.setText(switch (user.getRole()) {
            case "ADMIN" -> "Administrateur";
            case "SECRETAIRE" -> "Secrétariat";
            default -> "Enseignant";
        });
        userInitialsLabel.setText(initialsOf(name));
        filter();
        handleDashboard();
    }

    private void handleDashboard() { open("dashboard"); }

    @FXML private void navigate(ActionEvent event) {
        open((String) ((Button)event.getSource()).getUserData());
    }

    void open(String file) {
        Button link = pages.stream().filter(b -> file.equals(b.getUserData())).findFirst().orElseThrow();
        if (!allowed(link) || (attendance != null && !attendance.canLeave())) return;
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/" + file + ".fxml"));
            Parent page = loader.load();
            switch ((Object) loader.getController()) {
                case DashboardController c -> c.configure(currentUser, () -> {
                    open("salles-emploi-view");
                    if (contentArea.lookup("#seancesTabButton") instanceof Button tab) tab.fire();
                });
                case EleveController c -> c.setCurrentUser(currentUser);
                case ParentController c -> c.setCurrentUser(currentUser);
                case EnseignantController c -> c.setCurrentUser(currentUser);
                case MatiereController c -> c.setCurrentUser(currentUser);
                case CoursController c -> c.setCurrentUser(currentUser);
                case SallesEmploiController c -> c.setCurrentUser(currentUser);
                case InscriptionController c -> c.setCurrentUser(currentUser);
                case PresenceController c -> c.setCurrentUser(currentUser);
                case FactureController c -> c.setCurrentUser(currentUser);
                case AdminManagementController c -> c.setCurrentAdmin(currentUser);
                default -> throw new IllegalArgumentException(file);
            }
            attendance = loader.getController() instanceof PresenceController c ? c : null;
            page.getProperties().put("router", this);
            contentArea.getChildren().setAll(page);
            viewport.setVvalue(0);
            finder.clear();
            pages.forEach(b -> b.getStyleClass().remove("active"));
            link.getStyleClass().add("active");
            AtelierMotion.reveal(page);
        } catch (IOException ex) {
            ex.printStackTrace();
            new AtelierAlert(Alert.AlertType.ERROR, "Impossible d’ouvrir " + link.getText()).show();
        }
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
        if (attendance != null && !attendance.canLeave()) return;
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
}
