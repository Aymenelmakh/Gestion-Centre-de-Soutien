package ma.ensam.gestioncentre.ui;

import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import java.util.function.Consumer;
import java.util.function.Function;

public final class PersonPanel extends VBox {
    public PersonPanel() {
        getStyleClass().add("person-panel");
        setAlignment(Pos.TOP_CENTER);
        setSpacing(14);
    }

    public <T> void connect(TableView<T> table, Function<T, String> name,
                            Function<T, String> subtitle, String action, Consumer<T> open) {
        Label avatar = new Label();
        avatar.getStyleClass().add("monogram");
        Label title = new Label();
        title.setWrapText(true);
        title.getStyleClass().add("section-title");
        Label detail = new Label();
        detail.setWrapText(true);
        Button button = new Button(action);
        button.getStyleClass().add("outline-button");
        button.setOnAction(e -> {
            T item = table.getSelectionModel().getSelectedItem();
            if (item != null) open.accept(item);
        });
        getChildren().setAll(avatar, title, detail, new Separator(), button);
        managedProperty().bind(visibleProperty());
        setVisible(false);
        table.getSelectionModel().selectedItemProperty().addListener((o, before, item) -> {
            setVisible(item != null);
            if (item == null) return;
            String full = name.apply(item);
            String[] parts = full.trim().split("\\s+");
            String initials = parts[0].substring(0, Math.min(1, parts[0].length()));
            if (parts.length > 1) initials += parts[parts.length-1].charAt(0);
            avatar.setText(initials.toUpperCase(java.util.Locale.FRENCH));
            title.setText(full);
            detail.setText(subtitle.apply(item));
            if (before == null) AtelierMotion.reveal(this);
        });
    }
}
