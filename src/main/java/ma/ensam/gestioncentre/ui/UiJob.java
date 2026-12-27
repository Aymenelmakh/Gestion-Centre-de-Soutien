package ma.ensam.gestioncentre.ui;

import java.util.concurrent.Callable;
import java.util.function.Consumer;
import javafx.concurrent.Task;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.util.Duration;
import javafx.animation.PauseTransition;

/** One request channel per independent result. Only the newest result can update its owner. */
public final class UiJob {
    private final PauseTransition debounce = new PauseTransition(Duration.millis(155));
    private Task<?> active;

    public <T> void read(Node owner, Callable<T> query, Consumer<T> success, Consumer<Throwable> error) {
        submit(owner, false, query, success, error);
    }

    public <T> void submit(Node owner, boolean delay, Callable<T> query,
                           Consumer<T> success, Consumer<Throwable> error) {
        debounce.stop();
        if (active != null) active.cancel();
        Task<T> job = new Task<>() {
            @Override protected T call() throws Exception { return query.call(); }
        };
        active = job;
        tableState(owner, "Chargement des données…");
        job.setOnSucceeded(e -> {
            if (active != job) return;
            active = null;
            if (owner.getScene() != null) {
                tableState(owner, null);
                success.accept(job.getValue());
                if (owner instanceof javafx.scene.control.TableView<?>) AtelierMotion.feedback(owner);
            }
        });
        job.setOnFailed(e -> {
            if (active != job) return;
            active = null;
            java.util.logging.Logger.getLogger(UiJob.class.getName()).log(
                    java.util.logging.Level.WARNING, "Opération sur " + owner.getId(), job.getException());
            if (owner.getScene() != null) {
                tableState(owner, "Données indisponibles. Vérifiez la connexion et réessayez.");
                error.accept(job.getException());
            }
        });
        if (delay) {
            debounce.setOnFinished(e -> {
                debounce.setOnFinished(null);
                if (owner.getScene() != null) Thread.ofVirtual().start(job);
            });
            debounce.playFromStart();
        } else Thread.ofVirtual().start(job);
    }

    private static void tableState(Node owner, String message) {
        if (!(owner instanceof TableView<?> table) || !(table.getPlaceholder() instanceof Label hint)) return;
        if (message != null) {
            hint.getProperties().putIfAbsent("emptyMessage", hint.getText());
            hint.setText(message);
        } else if (hint.getProperties().remove("emptyMessage") instanceof String text) {
            hint.setText(text);
        }
        hint.pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("pending"), message != null);
    }

    @FunctionalInterface public interface Write { void run() throws Exception; }

    public static void change(Node page, Write write, Runnable success) {
        page.setDisable(true);
        page.setCursor(javafx.scene.Cursor.WAIT);
        new UiJob().read(page, () -> { write.run(); return true; }, done -> {
            page.setDisable(false);
            page.setCursor(null);
            success.run();
            AtelierMotion.reveal(page);
        }, error -> {
            page.setDisable(false);
            page.setCursor(null);
            String reason = error instanceof IllegalArgumentException || error instanceof IllegalStateException
                    ? error.getMessage() : "Opération impossible. Vérifiez les données et la connexion.";
            new AtelierAlert(javafx.scene.control.Alert.AlertType.ERROR, reason).show();
        });
    }

    public static void save(Node form, Label message, Write write, Runnable success) {
        var window = form.getScene().getWindow();
        javafx.event.EventHandler<javafx.stage.WindowEvent> pending = javafx.event.Event::consume;
        window.addEventFilter(javafx.stage.WindowEvent.WINDOW_CLOSE_REQUEST, pending);
        form.setDisable(true);
        message.setText("Enregistrement…");
        new UiJob().read(form, () -> { write.run(); return true; }, done -> {
            window.removeEventFilter(javafx.stage.WindowEvent.WINDOW_CLOSE_REQUEST, pending);
            form.setDisable(false);
            message.setText("");
            success.run();
        }, error -> {
            window.removeEventFilter(javafx.stage.WindowEvent.WINDOW_CLOSE_REQUEST, pending);
            form.setDisable(false);
            message.setText(error instanceof IllegalArgumentException || error instanceof IllegalStateException ? error.getMessage()
                    : "Enregistrement impossible. Vérifiez la connexion et réessayez.");
            AtelierMotion.reveal(message);
        });
    }
}
