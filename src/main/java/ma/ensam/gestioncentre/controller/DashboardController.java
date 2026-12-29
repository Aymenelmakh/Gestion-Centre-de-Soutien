package ma.ensam.gestioncentre.controller;

import ma.ensam.gestioncentre.ui.AtelierMotion;
import javafx.concurrent.Service;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import ma.ensam.gestioncentre.dao.DashboardDAO;
import ma.ensam.gestioncentre.service.DashboardService.Snapshot;
import ma.ensam.gestioncentre.service.DashboardService;

import java.time.format.DateTimeFormatter;
import javafx.scene.chart.*;
import ma.ensam.gestioncentre.model.User;
import java.util.List;
import java.util.Locale;

public class DashboardController {
    @FXML private Label totalPaymentsLabel, attendanceRateLabel, roomOccupancyRateLabel, statusLabel;
    @FXML private ProgressBar attendanceBar, occupancyBar;
    @FXML private VBox upcoming, recent;
    @FXML private Button refreshButton;
    @FXML private ProgressIndicator busy;
    @FXML private javafx.scene.layout.HBox metrics;
    @FXML private Label chartState, trendCaption, attendanceNote, roomNote;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final java.util.logging.Logger LOG = java.util.logging.Logger.getLogger(DashboardController.class.getName());

    @FXML private Label students, teachers, courses, welcome, date;
    @FXML private Hyperlink planning;
    @FXML private Button export;
    private Snapshot shown;

    @FXML private void exportReport() {
        if (shown == null) return;
        var chooser = new javafx.stage.FileChooser();
        chooser.setTitle("Exporter les indicateurs");
        chooser.setInitialFileName("centre-" + shown.date() + ".csv");
        chooser.getExtensionFilters().add(new javafx.stage.FileChooser.ExtensionFilter("CSV", "*.csv"));
        var destination = chooser.showSaveDialog(export.getScene().getWindow());
        if (destination == null) return;
        Snapshot snapshot = shown;
        export.setDisable(true);
        new ma.ensam.gestioncentre.ui.UiJob().read(export, () -> {
            new ma.ensam.gestioncentre.service.CsvExportService().exportOverview(destination.toPath(), snapshot);
            return true;
        }, done -> {
            export.setDisable(false);
            statusLabel.setText("Rapport exporté");
        }, error -> {
            export.setDisable(false);
            statusLabel.setText("Export impossible");
        });
    }
    @FXML private AreaChart<String, Number> trend;

    public void configure(User user, Runnable openPlanning) {
        export.setVisible(!"ENSEIGNANT".equals(user.getRole()));
        export.setManaged(export.isVisible());
        welcome.setText("Bonjour, " + (user.getNom() == null ? user.getLogin() : user.getNom()));
        planning.setOnAction(e -> openPlanning.run());
    }

    private void plot(Snapshot result) {
        var data = result.activity();
        AtelierMotion.count(students, data.students());
        AtelierMotion.count(teachers, data.teachers());
        AtelierMotion.count(courses, data.courses());
        long total = data.enrollments().stream().mapToLong(Long::longValue).sum();
        String period = DateTimeFormatter.ofPattern("MMM yyyy", Locale.FRANCE).format(result.date().minusMonths(5))
                + " – " + DateTimeFormatter.ofPattern("MMM yyyy", Locale.FRANCE).format(result.date());
        trendCaption.setText(period + "   ·   " + total + (total == 1 ? " inscription active" : " inscriptions actives")
                + (data.undated() > 0 ? "   ·   " + data.undated() + " sans date hors graphique" : ""));
        chartState.setManaged(total == 0);
        chartState.setVisible(total == 0);
        trend.setManaged(total > 0);
        trend.setVisible(total > 0);
        if (total == 0) {
            trend.getData().clear();
            chartState.setText("Aucune inscription active datée sur les six derniers mois.");
            return;
        }
        var series = new XYChart.Series<String, Number>();
        var month = DateTimeFormatter.ofPattern("MMM", Locale.FRENCH);
        long max = 0;
        for (int i = 0; i < 6; i++) {
            long n = data.enrollments().get(i);
            max = Math.max(n, max);
            series.getData().add(new XYChart.Data<>(month.format(result.date().minusMonths(5-i)), n));
        }
        NumberAxis axis = (NumberAxis) trend.getYAxis();
        double step = Math.max(1, Math.ceil(max / 5.0));
        axis.setUpperBound(Math.max(2, Math.floor(max / step) + 1) * step);
        axis.setTickUnit(step);
        trend.getData().setAll(List.of(series));
        for (var item : series.getData()) {
            String caption = result.date().minusMonths(5 - series.getData().indexOf(item))
                    .format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.FRANCE)) + " · " + item.getYValue()
                    + (item.getYValue().longValue() == 1 ? " inscription active" : " inscriptions actives");
            Tooltip.install(item.getNode(), new Tooltip(caption));
        }
        AtelierMotion.draw(trend);
    }

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEE d MMM", Locale.FRENCH);
    private final Service<Snapshot> refresh = new Service<>() {
        @Override protected Task<Snapshot> createTask() {
            return new Task<>() {
                @Override protected Snapshot call() throws Exception {
                    return new DashboardService().loadOverview();
                }
            };
        }
    };

    @FXML private void initialize() {
        date.setText(java.time.LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.FRENCH)));
        refreshButton.disableProperty().bind(refresh.runningProperty());
        busy.visibleProperty().bind(refresh.runningProperty());
        busy.managedProperty().bind(busy.visibleProperty());
        refresh.setOnRunning(e -> feedback("Actualisation…", false));
        refresh.setOnFailed(e -> failed(refresh.getException()));
        refresh.setOnSucceeded(e -> {
            try {
                Snapshot result = refresh.getValue();
                plot(result);
                AtelierMotion.money(totalPaymentsLabel, result.stats().getTotalPayments());
                displayRate(attendanceBar, attendanceRateLabel, result.stats().getAttendanceRate());
                displayRate(occupancyBar, roomOccupancyRateLabel, result.stats().getRoomOccupancyRate());
                displaySessions(upcoming, result.next(), "Aucune séance planifiée à venir.");
                displaySessions(recent, result.past(), "Aucune séance passée pour le moment.");
                if (shown == null) export.setDisable(false);
                shown = result;
                feedback("À jour à " + TIME.format(java.time.LocalTime.now()), false);
                AtelierMotion.reveal(metrics, 0);
                AtelierMotion.reveal(trend.getParent(), 65);
                AtelierMotion.reveal(upcoming.getParent(), 110);
                AtelierMotion.reveal(recent.getParent(), 155);
                AtelierMotion.reveal(occupancyBar.getParent(), 195);
            } catch (RuntimeException error) {
                failed(error);
            }
        });
        refreshButton.sceneProperty().addListener((o, previous, scene) -> {
            if (scene == null) refresh.cancel();
            else refresh.restart();
        });
    }

    private void feedback(String text, boolean error) {
        statusLabel.setText(text);
        statusLabel.pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("error"), error);
        AtelierMotion.feedback(statusLabel);
    }

    private void failed(Throwable error) {
        LOG.log(java.util.logging.Level.SEVERE, "Actualisation du centre", error);
        String reason = error instanceof java.sql.SQLException sql && sql.getErrorCode() == 1054
                ? "Schéma incomplet. Vérifiez les migrations."
                : error instanceof java.sql.SQLException ? "Vérifiez la connexion à la base." : "Affichage impossible. Réessayez.";
        feedback(reason + (shown == null ? "" : " Dernières données conservées."), true);
        if (shown == null) {
            for (Label label : List.of(students, teachers, courses, totalPaymentsLabel)) label.setText("N/D");
            attendanceBar.setVisible(false);
            occupancyBar.setVisible(false);
            chartState.setText("Inscriptions indisponibles. Utilisez Actualiser pour réessayer.");
            for (VBox list : List.of(recent, upcoming)) list.getChildren().setAll(new Label("Planning indisponible"));
            attendanceRateLabel.setText("N/D");
            roomOccupancyRateLabel.setText("N/D");
        }
    }

    @FXML private void handleRefresh() {
        if (!refresh.isRunning()) refresh.restart();
    }

    private void displayRate(ProgressBar bar, Label label, double rate) {
        boolean known = Double.isFinite(rate);
        bar.setVisible(known);
        bar.setManaged(known);
        if (bar == attendanceBar) {
            attendanceNote.setText(known ? "Retards inclus, absences excusées exclues." : "Aucun pointage comptabilisable ce mois-ci.");
        } else {
            roomNote.setText(known ? "Inscriptions actives rapportées aux places planifiées." : "Aucune capacité planifiée.");
        }
        if (!known) {
            label.setText("N/D");
            return;
        }
        label.setText(String.format(Locale.FRANCE, "%.1f %%", rate));
        AtelierMotion.updateMeter(bar, Math.clamp(rate / 100, 0, 1));
    }

    private void displaySessions(VBox list, List<DashboardDAO.Session> sessions, String empty) {
        list.getChildren().clear();
        if (sessions.isEmpty()) list.getChildren().add(new Label(empty));
        for (var session : sessions) {
            Label course = new Label(session.course());
            course.setWrapText(true);
            course.getStyleClass().add("session-title");
            Label time = new Label(TIME.format(session.time()));
            time.getStyleClass().add("session-time");
            Label end = new Label(TIME.format(session.end()));
            end.getStyleClass().add("caption");
            Label detail = new Label(DAY.format(session.day()) + " · " + session.room() + " · " + session.teacher());
            detail.setWrapText(true);
            detail.getStyleClass().add("caption");
            VBox description = new VBox(2, course, detail);
            if (list == recent) {
                String status = session.recorded() == 0 ? "Non pointée" : session.recorded() + (session.recorded() == 1 ? " pointage" : " pointages");
                Label record = new Label((session.ongoing() ? "En cours · " : "") + status);
                record.getStyleClass().add("caption");
                description.getChildren().add(record);
            }
            var row = new javafx.scene.layout.HBox(8, new VBox(2, time, end), description);
            row.getStyleClass().add("schedule-row");
            list.getChildren().add(row);
            AtelierMotion.reveal(row, list.getChildren().size() * 55);
        }
    }
}
