package ma.ensam.gestioncentre.ui;

import javafx.scene.control.Button;
import javafx.scene.control.Tooltip;
import javafx.util.Duration;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;

/** Monochrome Feather icons, sized consistently with adjacent control text. */
public final class AtelierIcon extends StackPane {
    private final SVGPath path = new SVGPath();

    private String name;

    public AtelierIcon() {
        setMinSize(18, 18);
        setPrefSize(18, 18);
        setMaxSize(18, 18);
        setMouseTransparent(true);
        path.getStyleClass().add("atelier-glyph");
        path.setFill(null);
        path.setStroke(Color.web("#183D35"));
        path.setStrokeWidth(1.8);
        path.setStrokeLineCap(StrokeLineCap.ROUND);
        path.setStrokeLineJoin(StrokeLineJoin.ROUND);
        path.setScaleX(0.72);
        path.setScaleY(0.72);
        getChildren().add(path);
    }

    public static Button action(String name, String label) {
        AtelierIcon icon = new AtelierIcon();
        icon.setName(name);
        Button button = new Button(null, icon);
        button.getStyleClass().add("icon-action");
        button.setAccessibleText(label);
        Tooltip hint = new Tooltip(label);
        hint.setShowDelay(Duration.millis(350));
        button.setTooltip(hint);
        return button;
    }

    public String getName() { return name; }

    public void setName(String name) {
        this.name = name;
        path.setContent(switch (name) {
            case "home" -> "M3 10l9-8 9 8v11H3z M9 21v-7h6v7";
            case "user" -> "M4 21v-2a5 5 0 0 1 5-5h6a5 5 0 0 1 5 5v2 M16 7a4 4 0 1 1-8 0 4 4 0 1 1 8 0";
            case "search" -> "M17 10a7 7 0 1 1-14 0 7 7 0 1 1 14 0 M15 15l6 6";
            case "menu" -> "M3 5h18 M3 12h18 M3 19h18";
            case "exit" -> "M10 3H3v18h7 M10 12h11 M16 7l5 5-5 5";
            case "chart" -> "M4 20v-6 M12 20V4 M20 20V9";
            case "cancel" -> "M18 6 6 18 M6 6l12 12";
            case "download" -> "M21 15v5H3v-5 M7 10l5 5 5-5 M12 15V3";
            case "clock" -> "M22 12a10 10 0 1 1-20 0 10 10 0 1 1 20 0 M12 6v6l4 2";
            case "book" -> "M2 3h6a4 4 0 0 1 4 4v14a3 3 0 0 0-3-3H2z M22 3h-6a4 4 0 0 0-4 4v14a3 3 0 0 1 3-3h7z";
            case "users" -> "M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2 M13 7a4 4 0 1 1-8 0 4 4 0 1 1 8 0 M22 21v-2a4 4 0 0 0-3-3.87 M16 3.13a4 4 0 0 1 0 7.75";
            case "layers" -> "M12 2 2 7l10 5 10-5z M2 12l10 5 10-5 M2 17l10 5 10-5";
            case "list" -> "M9 6h12 M9 12h12 M9 18h12 M3 6h.01 M3 12h.01 M3 18h.01";
            case "check" -> "M20 6 9 17l-5-5";
            case "calendar" -> "M3 5h18v16H3z M16 3v4 M8 3v4 M3 11h18";
            case "credit" -> "M2 4h20v16H2z M2 10h20";
            case "sliders" -> "M4 21v-7 M4 10V3 M12 21v-9 M12 8V3 M20 21v-5 M20 12V3 M1 14h6 M9 8h6 M17 16h6";
            case "edit" -> "M12 20h9 M16.5 3.5a2.83 2.83 0 0 1 4 4L8 20l-5 1 1-5z M15 5l4 4";
            case "trash" -> "M3 6h18 M5 6l1 15h12l1-15 M9 6V3h6v3 M10 10v7 M14 10v7";
            case "key" -> "M21 2l-9.5 9.5 M16 7l3 3 3-3-3-3 M13 16a5.5 5.5 0 1 1-11 0 5.5 5.5 0 1 1 11 0";
            case "plus" -> "M12 5v14 M5 12h14";
            case "refresh" -> "M23 4v6h-6 M1 20v-6h6 M3.51 9a9 9 0 0 1 14.85-3.36L23 10 M1 14l4.64 4.36A9 9 0 0 0 20.49 15";
            case "eye" -> "M1 12s4-8 11-8 11 8 11 8-4 8-11 8S1 12 1 12z M15 12a3 3 0 1 1-6 0 3 3 0 1 1 6 0";
            case "info" -> "M22 12a10 10 0 1 1-20 0 10 10 0 1 1 20 0 M12 16v-4 M12 8h.01";
            default -> throw new IllegalArgumentException("Unknown icon: " + name);
        });
    }
}
