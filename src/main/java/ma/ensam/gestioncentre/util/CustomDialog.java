
package ma.ensam.gestioncentre.util;

import ma.ensam.gestioncentre.ui.AtelierIcon;
import ma.ensam.gestioncentre.ui.AtelierMotion;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

public class CustomDialog {

    public static void showInfo(Window owner, String title, String message) {

        Dialog<Void> dialog = new Dialog<>();

        dialog.setTitle(title);

        if (owner != null) {
            dialog.initOwner(owner);
        }

        DialogPane dialogPane = dialog.getDialogPane();

        dialogPane.getButtonTypes().add(ButtonType.OK);
        dialogPane.setGraphic(null);
        dialogPane.getStyleClass().add("custom-dialog");

        AtelierIcon icon = new AtelierIcon();
        icon.setName("info");

        Label heading = new Label(title);
        heading.getStyleClass().add("dialog-title");

        Label description = new Label(message);
        description.getStyleClass().add("dialog-message");
        description.setWrapText(true);

        VBox content = new VBox(12, icon, heading, description);
        content.setAlignment(Pos.CENTER_LEFT);
        content.setPadding(new Insets(25));
        content.getStyleClass().add("dialog-content");

        dialogPane.setContent(content);

        Button okButton = (Button) dialogPane.lookupButton(ButtonType.OK);
        okButton.setText("Compris");
        okButton.getStyleClass().add("dialog-button");

        dialogPane.getStylesheets().add(
                CustomDialog.class.getResource("/css/dialog.css").toExternalForm()
        );

        dialog.setOnShown(e -> AtelierMotion.openDialog(content));
        dialog.showAndWait();
    }
}
