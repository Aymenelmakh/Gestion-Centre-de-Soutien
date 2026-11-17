
package ma.ensam.gestioncentre.util;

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

        Label icon = new Label("i");
        icon.getStyleClass().add("dialog-icon");

        Label heading = new Label(title);
        heading.getStyleClass().add("dialog-title");

        Label description = new Label(message);
        description.getStyleClass().add("dialog-message");
        description.setWrapText(true);

        VBox content = new VBox(12, icon, heading, description);
        content.setAlignment(Pos.CENTER);
        content.setPadding(new Insets(25));
        content.getStyleClass().add("dialog-content");

        dialogPane.setContent(content);

        Button okButton = (Button) dialogPane.lookupButton(ButtonType.OK);
        okButton.setText("Compris");
        okButton.getStyleClass().add("dialog-button");

        dialogPane.getStylesheets().add(
                CustomDialog.class.getResource("/css/dialog.css").toExternalForm()
        );

        dialog.showAndWait();
    }
}
