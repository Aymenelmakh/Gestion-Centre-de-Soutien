package ma.ensam.gestioncentre.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import ma.ensam.gestioncentre.model.Parent;
import ma.ensam.gestioncentre.model.User;
import ma.ensam.gestioncentre.service.ParentService;

import java.sql.SQLException;

public class ParentFormController {

    @FXML private Label eyebrowLabel;
    @FXML private Label titleLabel;
    @FXML private Label descriptionLabel;

    @FXML private TextField nomField;
    @FXML private TextField telephoneField;

    @FXML private Label messageLabel;

    @FXML private Button cancelButton;
    @FXML private Button saveButton;

    private final ParentService parentService = new ParentService();

    private User currentUser;

    // null : ajout d'un nouveau parent ; sinon : modification de ce parent
    private Parent parent;

    /** Appelé par ParentController juste après le chargement du formulaire. */
    public void setContext(User currentUser, Parent parent) {
        this.currentUser = currentUser;
        this.parent = parent;

        if (parent != null) {
            eyebrowLabel.setText("MODIFICATION");
            titleLabel.setText("Modifier un parent");
            descriptionLabel.setText("Mettez à jour les informations du parent.");
            saveButton.setText("Enregistrer");

            nomField.setText(parent.getNom());
            telephoneField.setText(parent.getTelephone());
        }
    }

    @FXML
    private void handleCancel() {
        Stage stage = (Stage) cancelButton.getScene().getWindow();
        stage.close();
    }

    @FXML
    private void handleSave() {

        try {
            if (parent == null) {
                parentService.createParent(
                        currentUser,
                        nomField.getText(),
                        telephoneField.getText()
                );
            } else {
                parentService.updateParent(
                        currentUser,
                        parent.getId(),
                        nomField.getText(),
                        telephoneField.getText()
                );
            }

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
