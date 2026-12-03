package ma.ensam.gestioncentre.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import ma.ensam.gestioncentre.model.Enseignant;
import ma.ensam.gestioncentre.model.Matiere;
import ma.ensam.gestioncentre.model.User;
import ma.ensam.gestioncentre.service.EnseignantService;
import ma.ensam.gestioncentre.service.MatiereService;

import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class EnseignantMatieresController {

    @FXML private Label titleLabel;
    @FXML private VBox matieresBox;
    @FXML private Label messageLabel;
    @FXML private Button cancelButton;
    @FXML private Button saveButton;

    private final EnseignantService enseignantService = new EnseignantService();
    private final MatiereService matiereService = new MatiereService();

    // case à cocher -> id de la matière
    private final Map<CheckBox, Integer> boxes = new LinkedHashMap<>();

    private User currentUser;
    private Enseignant enseignant;

    /** Appelé par EnseignantController juste après le chargement de la fenêtre. */
    public void setContext(User currentUser, Enseignant enseignant) {
        this.currentUser = currentUser;
        this.enseignant = enseignant;

        titleLabel.setText("Matières de " + enseignant.getNom());

        boolean canWrite = currentUser != null
                && ("ADMIN".equals(currentUser.getRole())
                || "SECRETAIRE".equals(currentUser.getRole()));

        saveButton.setVisible(canWrite);
        saveButton.setManaged(canWrite);
        cancelButton.setText(canWrite ? "Annuler" : "Fermer");

        try {
            Set<Integer> current = enseignantService.findMatieres(enseignant.getId())
                    .stream()
                    .map(Matiere::getId)
                    .collect(Collectors.toSet());

            for (Matiere matiere : matiereService.findAll()) {
                CheckBox box = new CheckBox(matiere.getNom());
                box.setSelected(current.contains(matiere.getId()));
                box.setDisable(!canWrite);

                boxes.put(box, matiere.getId());
                matieresBox.getChildren().add(box);
            }

            if (boxes.isEmpty()) {
                messageLabel.setText(
                        "Aucune matière n'existe encore. Créez-en d'abord dans la page des matières."
                );
            }

        } catch (SQLException e) {
            e.printStackTrace();
            messageLabel.setText("Impossible de charger les matières.");
        }
    }

    @FXML
    private void handleCancel() {
        Stage stage = (Stage) cancelButton.getScene().getWindow();
        stage.close();
    }

    @FXML
    private void handleSave() {

        List<Integer> selectedIds = boxes.entrySet().stream()
                .filter(entry -> entry.getKey().isSelected())
                .map(Map.Entry::getValue)
                .toList();

        try {
            enseignantService.setMatieres(currentUser, enseignant.getId(), selectedIds);

            Stage stage = (Stage) saveButton.getScene().getWindow();
            stage.close();

        } catch (IllegalArgumentException e) {

            messageLabel.setText(e.getMessage());

        } catch (SQLException e) {

            e.printStackTrace();

            messageLabel.setText(
                    "Une erreur est survenue lors de l'enregistrement."
            );
        }
    }
}
