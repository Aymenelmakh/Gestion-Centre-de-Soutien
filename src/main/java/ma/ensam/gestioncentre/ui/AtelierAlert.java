package ma.ensam.gestioncentre.ui;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;

/** Keeps the standard JavaFX result, keyboard handling and modality. */
public final class AtelierAlert extends Alert {
    public AtelierAlert(AlertType type, String message, ButtonType... buttons) {
        super(type, message, buttons);
        getDialogPane().getStylesheets().add(AtelierAlert.class.getResource("/css/dialog.css").toExternalForm());
        getDialogPane().getStyleClass().add("atelier-alert");
        AtelierIcon icon = new AtelierIcon();
        icon.setName(type == AlertType.INFORMATION ? "check" : "info");
        setGraphic(icon);
        setOnShown(event -> AtelierMotion.openDialog(getDialogPane()));
    }

    public AtelierAlert(AlertType type) { this(type, ""); }
}
