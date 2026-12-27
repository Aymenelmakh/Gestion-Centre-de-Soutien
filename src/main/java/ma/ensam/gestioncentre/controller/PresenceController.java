package ma.ensam.gestioncentre.controller;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.util.StringConverter;
import ma.ensam.gestioncentre.dao.SeanceDAO.Slot;
import ma.ensam.gestioncentre.model.*;
import ma.ensam.gestioncentre.service.InscriptionService;
import ma.ensam.gestioncentre.service.PresenceService;
import ma.ensam.gestioncentre.ui.AtelierAlert;
import ma.ensam.gestioncentre.ui.AtelierMotion;
import ma.ensam.gestioncentre.ui.UiJob;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Consumer;

public class PresenceController {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.FRANCE);
    private static final DateTimeFormatter INPUT = DateTimeFormatter.ofPattern("dd/MM/uuuu")
            .withResolverStyle(java.time.format.ResolverStyle.STRICT);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    @FXML private ComboBox<CoursOption> coursFilter;
    @FXML private ComboBox<Slot> seanceFilter;
    @FXML private HBox attendanceActions, generationBar;
    @FXML private Button reset, save, generateToggle, retry;
    @FXML private DatePicker debutPicker, finPicker;
    @FXML private Label countLabel, breakdown, rate, details, empty, feedback;
    @FXML private ProgressIndicator spinner;
    @FXML private TableView<LignePresence> presenceTable;
    @FXML private TableColumn<LignePresence, String> nomColumn, prenomColumn, alerteColumn;
    @FXML private TableColumn<LignePresence, LignePresence> statutColumn;

    private final InscriptionService inscriptions = new InscriptionService();
    private final PresenceService service = new PresenceService();
    private final UiJob job = new UiJob();
    private final Map<Integer, StatutPresence> saved = new HashMap<>(), marks = new HashMap<>();
    private Map<Integer, Integer> alerts = Map.of();
    private User user;
    private boolean switching, busy, writing;

    @FXML private void initialize() {
        nomColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().eleve().getNom()));
        prenomColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().eleve().getPrenom()));
        statutColumn.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue()));
        statutColumn.setCellFactory(c -> new StatusCell());
        alerteColumn.setCellValueFactory(c -> {
            Integer count = alerts.get(c.getValue().eleve().getId());
            return new SimpleStringProperty(count == null ? "" : count + " absences");
        });
        alerteColumn.setCellFactory(c -> new TableCell<>() {
            private final Label badge = new Label();
            { badge.getStyleClass().add("alerte-label"); }
            @Override protected void updateItem(String value, boolean blank) {
                super.updateItem(value, blank);
                badge.setText(value);
                setGraphic(blank || value == null || value.isEmpty() ? null : badge);
            }
        });
        seanceFilter.setConverter(new StringConverter<>() {
            public String toString(Slot slot) {
                return slot == null ? "" : DATE.format(slot.day()) + "  ·  " + TIME.format(slot.start())
                        + " – " + TIME.format(slot.end());
            }
            public Slot fromString(String text) { return null; }
        });
        for (DatePicker field : List.of(debutPicker, finPicker)) {
            field.setConverter(new javafx.util.converter.LocalDateStringConverter(INPUT, INPUT));
            field.setEditable(false);
            field.setValue(LocalDate.now());
        }
        rate.setTooltip(new Tooltip("Présents et retards parmi les statuts saisis, hors absences excusées"));
        spinner.managedProperty().bind(spinner.visibleProperty());
        retry.managedProperty().bind(retry.visibleProperty());
        generationBar.managedProperty().bind(generationBar.visibleProperty());
        watch(coursFilter, () -> loadSessions(""));
        watch(seanceFilter, () -> loadSheet(""));
    }

    private <T> void watch(ComboBox<T> filter, Runnable load) {
        filter.valueProperty().addListener((obs, old, value) -> {
            if (switching) return;
            if (canLeave()) load.run();
            else {
                switching = true;
                try { filter.getSelectionModel().select(old); }
                finally { switching = false; }
            }
        });
    }

    public void setCurrentUser(User user) {
        this.user = user;
        generateToggle.setVisible("ADMIN".equals(user.getRole()) || "SECRETAIRE".equals(user.getRole()));
        generateToggle.setManaged(generateToggle.isVisible());
        loadCourses();
    }

    private void loadCourses() {
        clear();
        start("Chargement des cours…", false);
        job.read(feedback, () -> inscriptions.listerCoursAccessibles(user), courses -> {
            coursFilter.getItems().setAll(courses);
            if (courses.isEmpty()) finish("Aucun cours accessible.", "");
            else coursFilter.getSelectionModel().selectFirst();
        }, failure("Cours indisponibles.", this::loadCourses));
    }

    private void clear() {
        saved.clear();
        marks.clear();
        presenceTable.getItems().clear();
        empty.setText("");
        details.setText("");
    }

    private void loadSessions(String message) {
        clear();
        switching = true;
        seanceFilter.getItems().clear();
        switching = false;
        if (coursFilter.getValue() == null) { finish("Sélectionnez un cours.", ""); return; }
        int course = coursFilter.getValue().id();
        start("Recherche des séances…", false);
        job.read(feedback, () -> service.slots(user, course), sessions -> {
            if (sessions.isEmpty()) { finish("Aucune séance planifiée pour ce cours.", message); return; }
            int index = 0;
            for (int i = 0; i < sessions.size(); i++)
                if (!sessions.get(i).day().isAfter(LocalDate.now())) index = i;
            switching = true;
            seanceFilter.getItems().setAll(sessions);
            seanceFilter.getSelectionModel().select(index);
            switching = false;
            loadSheet(message);
        }, failure("Séances indisponibles.", () -> loadSessions(message)));
    }

    private record Sheet(List<LignePresence> rows, Map<Integer, Integer> warnings) {}

    private void loadSheet(String message) {
        clear();
        Slot slot = seanceFilter.getValue();
        if (slot == null) { finish("Sélectionnez une séance.", ""); return; }
        int course = coursFilter.getValue().id();
        details.setText(slot.teacher() + "  ·  " + slot.room());
        start("Chargement de la feuille…", false);
        job.read(feedback, () -> {
            var rows = service.listerFeuille(user, slot.id());
            Map<Integer, Integer> warnings = new HashMap<>();
            for (var alert : service.alertesCours(user, course))
                warnings.put(alert.eleveId(), alert.nbAbsences());
            return new Sheet(rows, warnings);
        }, sheet -> {
            alerts = sheet.warnings();
            for (var row : sheet.rows())
                if (row.statut() != null) saved.put(row.eleve().getId(), row.statut());
            marks.putAll(saved);
            presenceTable.getItems().setAll(sheet.rows());
            presenceTable.sort();
            AtelierMotion.feedback(presenceTable);
            finish("Aucun élève inscrit à ce cours.", message);
            if (sheet.rows().isEmpty()) {
                countLabel.setText("0 inscrit");
                breakdown.setText(future() ? "Séance à venir" : "Aucun pointage à effectuer");
            }
        }, failure("Feuille indisponible.", () -> loadSheet(message)));
    }

    private void start(String text, boolean write) {
        writing = write;
        busy = true;
        retry.setVisible(false);
        note(text, false);
        update();
    }

    private void finish(String placeholder, String message) {
        writing = busy = false;
        empty.setText(placeholder);
        note(message, false);
        update();
    }

    private Consumer<Throwable> failure(String text, Runnable reload) {
        return error -> {
            writing = busy = false;
            String reason = error instanceof IllegalArgumentException ? error.getMessage()
                    : text + " Vérifiez la connexion puis réessayez.";
            note(reason, true);
            if (reload != null) {
                empty.setText("Données non chargées");
                retry.setVisible(true);
                retry.setOnAction(e -> reload.run());
            }
            update();
        };
    }

    private void note(String text, boolean error) {
        feedback.setText(text);
        feedback.pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("invalid"), error);
        AtelierMotion.feedback(feedback);
    }

    private boolean future() {
        return seanceFilter.getValue() != null && seanceFilter.getValue().day().isAfter(LocalDate.now());
    }

    private void update() {
        int size = presenceTable.getItems().size();
        boolean dirty = !marks.equals(saved);
        spinner.setVisible(busy);
        coursFilter.setDisable(busy);
        seanceFilter.setDisable(busy || seanceFilter.getItems().isEmpty());
        generateToggle.setDisable(busy || coursFilter.getValue() == null);
        generationBar.setDisable(busy || dirty || coursFilter.getValue() == null);
        attendanceActions.setVisible(size > 0);
        attendanceActions.setManaged(size > 0);
        attendanceActions.setDisable(busy || future() || size == 0);
        presenceTable.setPrefHeight(size == 0 ? 180 : 410);
        presenceTable.setDisable(busy);
        reset.setDisable(!dirty);
        save.setDisable(!dirty);
        countLabel.setText(size == 0 ? "Feuille de présence" : size + (size == 1 ? " inscrit" : " inscrits"));
        if (size == 0) {
            breakdown.setText("");
            rate.setText("");
            return;
        }
        var totals = new EnumMap<StatutPresence, Integer>(StatutPresence.class);
        marks.values().forEach(s -> totals.merge(s, 1, Integer::sum));
        int p = totals.getOrDefault(StatutPresence.PRESENT, 0);
        int a = totals.getOrDefault(StatutPresence.ABSENT, 0);
        int r = totals.getOrDefault(StatutPresence.RETARD, 0);
        int x = totals.getOrDefault(StatutPresence.EXCUSE, 0);
        breakdown.setText("Présents  " + p + "     Absents  " + a + "     Retards  " + r + "     Excusés  " + x);
        rate.setText(p + a + r == 0 ? "Non calculé" : Math.round(100.0 * (p + r) / (p + a + r)) + " %");
        String state = future() ? "Séance à venir · Consultation uniquement"
                : (dirty ? "Modifications non enregistrées   ·   " : "") + marks.size() + " / " + size + " statuts saisis";
        if (!busy && feedback.getText().isEmpty()) note(state, false);
    }

    public boolean canLeave() {
        if (writing) return false;
        if (marks.equals(saved)) return true;
        var discard = new ButtonType("Abandonner", ButtonBar.ButtonData.NO);
        var keep = new ButtonType("Continuer la saisie", ButtonBar.ButtonData.CANCEL_CLOSE);
        var dialog = new AtelierAlert(Alert.AlertType.CONFIRMATION,
                "Les modifications de cette feuille ne sont pas enregistrées.", keep, discard);
        dialog.setTitle("Feuille de présence");
        dialog.setHeaderText("Abandonner les modifications ?");
        return dialog.showAndWait().orElse(keep) == discard;
    }

    private void changed() {
        feedback.setText("");
        update();
    }

    private void markAll(StatutPresence status) {
        for (var row : presenceTable.getItems()) marks.put(row.eleve().getId(), status);
        presenceTable.refresh();
        changed();
    }

    @FXML private void handleToutPresent() { markAll(StatutPresence.PRESENT); }
    @FXML private void handleToutAbsent() { markAll(StatutPresence.ABSENT); }

    @FXML private void handleReset() {
        if (!canLeave()) return;
        marks.clear();
        marks.putAll(saved);
        presenceTable.refresh();
        changed();
    }

    @FXML private void handleEnregistrer() {
        int session = seanceFilter.getValue().id();
        var changes = new HashMap<>(marks);
        changes.entrySet().removeAll(saved.entrySet());
        start("Enregistrement…", true);
        job.read(feedback, () -> {
            service.saisirPresences(user, session, changes);
            return true;
        }, done -> loadSheet("Présences enregistrées."), failure("Enregistrement impossible.", null));
    }

    @FXML private void toggleGeneration() {
        generationBar.setVisible(!generationBar.isVisible());
        if (generationBar.isVisible()) AtelierMotion.reveal(generationBar);
    }

    @FXML private void handleGenerer() {
        LocalDate start = debutPicker.getValue(), end = finPicker.getValue();
        if (start == null || end == null || start.isAfter(end)) {
            note("Choisissez une période valide, du premier au dernier jour.", true);
            return;
        }
        int course = coursFilter.getValue().id();
        start("Génération des séances…", true);
        job.read(feedback, () -> service.genererSeancesCours(user, course, start, end),
                n -> loadSessions(n == 0 ? "Aucune nouvelle séance pour ces créneaux et ces dates."
                        : n + (n == 1 ? " séance créée." : " séances créées.")),
                failure("Génération impossible.", null));
    }

    private final class StatusCell extends TableCell<LignePresence, LignePresence> {
        private final HBox group = new HBox(5);
        private final ToggleGroup choices = new ToggleGroup();

        StatusCell() {
            for (var status : StatutPresence.values()) {
                ToggleButton option = new ToggleButton(status.getLibelle());
                option.getStyleClass().addAll("statut-toggle", status.name().toLowerCase(Locale.ROOT));
                option.setToggleGroup(choices);
                option.setUserData(status);
                option.setOnAction(e -> {
                    if (getItem() == null || busy || future()) return;
                    option.setSelected(true);
                    marks.put(getItem().eleve().getId(), status);
                    presenceTable.getSelectionModel().select(getIndex());
                    AtelierMotion.feedback(group);
                    changed();
                });
                group.getChildren().add(option);
            }
        }

        @Override protected void updateItem(LignePresence row, boolean blank) {
            super.updateItem(row, blank);
            setGraphic(blank || row == null ? null : group);
            if (blank || row == null) return;
            group.setDisable(future());
            var status = marks.get(row.eleve().getId());
            choices.selectToggle(status == null ? null : choices.getToggles().get(status.ordinal()));
        }
    }
}
