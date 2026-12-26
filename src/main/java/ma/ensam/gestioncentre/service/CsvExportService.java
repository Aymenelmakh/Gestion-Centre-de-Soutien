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
        if (!Double.isFinite(attendanceRate) || !Double.isFinite(roomOccupancyRate)) {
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
                    stats.getTotalPayments().toPlainString(),
                    formatRate(attendanceRate),
                    formatRate(roomOccupancyRate));
        }
    }

    private String formatRate(double rate) {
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