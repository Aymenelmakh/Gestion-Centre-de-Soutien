package ma.ensam.gestioncentre.service;

import ma.ensam.gestioncentre.dao.DashboardDAO;
import ma.ensam.gestioncentre.model.DashboardStats;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DashboardReportTest {
    @Test void exportsZeroMonthsAndCrossesYearBoundary(@TempDir Path directory) throws Exception {
        var report = new DashboardService.Snapshot(new DashboardStats(new BigDecimal("42.50"), 88, 55),
                List.of(), List.of(), new DashboardDAO.Activity(9, 4, 3, List.of(0L, 4L, 1L, 0L, 3L, 2L)),
                LocalDate.of(2026, 2, 3));
        var file = directory.resolve("report.csv");
        new CsvExportService().exportOverview(file, report);
        var rows = Files.readAllLines(file);
        assertEquals(11, rows.size());
        assertEquals("\"42.50\",\"88.00\",\"55.00\"", rows.get(1));
        assertEquals("\"2025-09\",\"0\"", rows.get(5));
        assertEquals("\"2026-02\",\"2\"", rows.getLast());
    }

    @Test void distinguishesMissingMeasurementsFromZero(@TempDir Path directory) throws Exception {
        var file = directory.resolve("indicateurs.csv");
        new CsvExportService().exportDashboardStats(file, new DashboardStats(BigDecimal.ZERO, Double.NaN, 0));
        assertEquals("\"0.00\",\"Non disponible\",\"0.00\"", Files.readAllLines(file).get(1));
    }
}
