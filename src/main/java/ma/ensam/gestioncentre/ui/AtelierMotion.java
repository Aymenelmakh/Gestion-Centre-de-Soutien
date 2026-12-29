package ma.ensam.gestioncentre.ui;

import javafx.animation.*;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.input.MouseEvent;
import javafx.stage.Stage;
import javafx.util.Duration;
import java.util.prefs.Preferences;
import java.util.function.DoubleConsumer;

public final class AtelierMotion {
    private static final Interpolator EASE = Interpolator.SPLINE(.2, 0, 0, 1);
    private static final Preferences PREF = Preferences.userNodeForPackage(AtelierMotion.class);
    private static boolean quiet = PREF.getBoolean("quiet", false);
    private AtelierMotion() {}

    public static boolean reduced() { return quiet || Boolean.getBoolean("atelier.reduceMotion"); }
    public static void setReduced(boolean value) {
        quiet = value;
        PREF.putBoolean("quiet", value);
    }

    /** One interruptible animation per node and channel. Detaching a page settles it immediately. */
    private static void animate(Node node, String channel, int ms, int delay, DoubleConsumer frame) {
        String key = "motion." + channel;
        Animation old = (Animation) node.getProperties().remove(key);
        if (old != null) old.stop();
        if (reduced() && !channel.equals("feedback")) {
            frame.accept(1);
            return;
        }
        Transition animation = new Transition() {
            { setCycleDuration(Duration.millis(ms)); setInterpolator(EASE); }
            @Override protected void interpolate(double t) { frame.accept(t); }
        };
        var listener = new javafx.beans.value.ChangeListener<javafx.scene.Scene>() {
            @Override public void changed(javafx.beans.value.ObservableValue<? extends javafx.scene.Scene> o,
                                          javafx.scene.Scene before, javafx.scene.Scene after) {
                if (after == null) {
                    animation.stop();
                    frame.accept(1);
                }
            }
        };
        node.getProperties().put(key, animation);
        node.sceneProperty().addListener(listener);
        animation.statusProperty().addListener((o, a, b) -> {
            if (b == Animation.Status.STOPPED) {
                node.sceneProperty().removeListener(listener);
                node.getProperties().remove(key, animation);
            }
        });
        frame.accept(0);
        animation.setDelay(Duration.millis(delay));
        animation.play();
    }

    public static void install(Node root) {
        if (root.getProperties().putIfAbsent("motion.installed", true) != null) return;
        root.addEventFilter(MouseEvent.MOUSE_ENTERED_TARGET, e -> {
            if (e.getTarget() instanceof ButtonBase b && !b.isDisabled() && !reduced()) {
                scale(b, 1.025);
            }
        });
        root.addEventFilter(MouseEvent.MOUSE_CLICKED, e -> {
            for (Node n = e.getPickResult().getIntersectedNode(); n != null; n = n.getParent()) {
                if (n instanceof TableRow<?> row && row.isSelected() && !row.isEmpty()) {
                    animate(row, "selection", 150, 0, t -> row.setTranslateX(2 * (1 - t)));
                    break;
                }
            }
        });
        root.addEventFilter(MouseEvent.MOUSE_EXITED_TARGET, e -> {
            if (e.getTarget() instanceof ButtonBase b) scale(b, 1);
        });
        root.addEventFilter(MouseEvent.MOUSE_PRESSED, e -> press(e, .97));
        root.addEventFilter(MouseEvent.MOUSE_RELEASED, e -> press(e, 1));
    }

    private static void press(MouseEvent event, double target) {
        for (Node n = event.getPickResult().getIntersectedNode(); n != null; n = n.getParent()) {
            if (n instanceof ButtonBase b && !b.isDisabled()) {
                scale(b, target);
                break;
            }
        }
    }

    private static void scale(Node node, double target) {
        double start = node.getScaleX();
        animate(node, "scale", 125, 0, t -> {
            double value = reduced() ? 1 : start + (target - start) * t;
            node.setScaleX(value);
            node.setScaleY(value);
        });
    }

    public static void updateMeter(ProgressBar bar, double value) {
        double start = bar.getProgress();
        animate(bar, "value", 490, 0, t -> bar.setProgress(start + (value - start) * t));
    }

    public static void draw(Node chart) {
        var clip = new javafx.scene.shape.Rectangle();
        chart.setClip(clip);
        animate(chart, "plot", 550, 60, t -> {
            clip.setWidth(chart.getLayoutBounds().getWidth() * t);
            clip.setHeight(chart.getLayoutBounds().getHeight());
            if (t == 1) chart.setClip(null);
        });
    }

    public static void count(Label label, long value) {
        var format = java.text.NumberFormat.getIntegerInstance(java.util.Locale.FRANCE);
        long start = (long) label.getProperties().getOrDefault("motion.count", 0L);
        animate(label, "value", 560, 45, t -> {
            long current = Math.round(start + (value - start) * t);
            label.getProperties().put("motion.count", current);
            label.setText(format.format(current));
        });
    }

    public static void money(Label label, java.math.BigDecimal value) {
        var format = java.text.NumberFormat.getNumberInstance(java.util.Locale.FRANCE);
        format.setMinimumFractionDigits(2);
        format.setMaximumFractionDigits(2);
        var start = (java.math.BigDecimal) label.getProperties().getOrDefault("motion.amount", java.math.BigDecimal.ZERO);
        var delta = value.subtract(start);
        animate(label, "value", 600, 60, t -> {
            var current = t == 1 ? value : start.add(delta.multiply(java.math.BigDecimal.valueOf(t)));
            label.getProperties().put("motion.amount", current);
            label.setText(format.format(current));
        });
    }

    public static void feedback(Node node) {
        boolean subtle = reduced();
        animate(node, "feedback", subtle ? 85 : 190, 0, t -> {
            node.setTranslateY(subtle ? 0 : 4 * (1 - t));
            node.setOpacity(1 - (subtle ? .15 : .6) * (1 - t));
        });
    }

    public static void closeForm(Stage stage) {
        if (reduced()) {
            stage.close();
            return;
        }
        Node root = stage.getScene().getRoot();
        if (root.getProperties().putIfAbsent("closing", true) != null) return;
        root.setDisable(true);
        animate(root, "enter", 130, 0, t -> {
            root.setOpacity(1 - .6 * t);
            root.setScaleX(1 - .025 * t);
            root.setScaleY(1 - .025 * t);
            if (t == 1) javafx.application.Platform.runLater(stage::close);
        });
    }

    public static void showForm(Stage dialog) {
        dialog.setOnShown(event -> openDialog(dialog.getScene().getRoot()));
        dialog.showAndWait();
    }
    public static void openDialog(Node content) {
        install(content);
        animate(content, "enter", 210, 0, t -> {
            content.setOpacity(.55 + .45*t);
            content.setScaleX(.975 + .025*t);
            content.setScaleY(.975 + .025*t);
        });
    }

    public static void reveal(Node page) { reveal(page, 0); }
    public static void reveal(Node page, int delay) {
        animate(page, "enter", 305, delay, t -> {
            page.setOpacity(.45 + .55*t);
            page.setTranslateY(14*(1-t));
        });
    }
}
