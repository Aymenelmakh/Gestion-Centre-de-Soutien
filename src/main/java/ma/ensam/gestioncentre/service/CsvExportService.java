package ma.ensam.gestioncentre.service;

import ma.ensam.gestioncentre.model.DashboardStats;

import java.io.BufferedWriter;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Objects;

public class CsvExportService {

    public void exportDashboardStats(Path destination, DashboardStats stats)
            throws IOException {
        Objects.requireNonNull(destination, "Le chemin du fichier est obligatoire.");
        Objects.requireNonNull(stats, "Les statistiques du tableau de bord sont obligatoires.");
        Objects.requireNonNull(stats.getTotalPayments(), "Le total des paiements est obligatoire.");

        double attendanceRate = stats.getAttendanceRate();
        double roomOccupancyRate = stats.getRoomOccupancyRate();
        if (Double.isInfinite(attendanceRate) || Double.isInfinite(roomOccupancyRate)) {
            throw new IllegalArgumentException("Les taux doivent être des nombres finis.");
        }

        try (BufferedWriter writer = Files.newBufferedWriter(
                destination,
                StandardCharsets.UTF_8,
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING,
                StandardOpenOption.WRITE)) {

            writeRow(writer,
                    "Total des paiements (MAD)",
                    "Taux d'assiduité (%)",
                    "Taux d'occupation des salles (%)");
            writeRow(writer,
                    stats.getTotalPayments().setScale(2, RoundingMode.HALF_UP).toPlainString(),
                    formatRate(attendanceRate),
                    formatRate(roomOccupancyRate));
        }
    }

    public void exportOverview(Path destination, DashboardService.Snapshot snapshot) throws IOException {
        exportDashboardStats(destination, snapshot.stats());
        try (BufferedWriter writer = Files.newBufferedWriter(destination, StandardCharsets.UTF_8,
                StandardOpenOption.APPEND)) {
            var activity = snapshot.activity();
            writeRow(writer, "Élèves", "Enseignants", "Cours");
            writeRow(writer, Long.toString(activity.students()), Long.toString(activity.teachers()),
                    Long.toString(activity.courses()));
            writeRow(writer, "Mois", "Inscriptions actives");
            var month = java.time.YearMonth.from(snapshot.date()).minusMonths(5);
            for (long count : activity.enrollments()) {
                writeRow(writer, month.toString(), Long.toString(count));
                month = month.plusMonths(1);
            }
        }
    }

    private String formatRate(double rate) {
        if (Double.isNaN(rate)) return "Non disponible";
        return BigDecimal.valueOf(rate)
                .setScale(2, RoundingMode.HALF_UP)
                .toPlainString();
    }

    private void writeRow(BufferedWriter writer, String... values) throws IOException {
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                writer.write(',');
            }
            writer.write('"');
            writer.write(values[i].replace("\"", "\"\""));
            writer.write('"');
        }
        writer.newLine();
    }
}
