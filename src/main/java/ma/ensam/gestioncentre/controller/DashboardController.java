package ma.ensam.gestioncentre.controller;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.chart.PieChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import ma.ensam.gestioncentre.dao.DashboardDAO;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Currency;
import java.util.Locale;
import java.text.NumberFormat;

public class DashboardController {

    @FXML private Label totalPaymentsLabel;
    @FXML private Label attendanceRateLabel;
    @FXML private Label roomOccupancyRateLabel;
    @FXML private PieChart attendanceChart;
    @FXML private PieChart roomOccupancyChart;

    private final DashboardDAO dashboardDAO = new DashboardDAO();

    @FXML
    private void initialize() {
        loadDashboard();
    }

    @FXML
    private void handleRefresh() {
        loadDashboard();
    }

    private void loadDashboard() {
        try {
            BigDecimal totalPayments = dashboardDAO.findTotalPayments();
            LocalDate today = LocalDate.now();
            LocalDate monthStart = today.withDayOfMonth(1);
            double attendanceRate =
                    dashboardDAO.findAttendanceRate(monthStart, today);
            double roomOccupancyRate = dashboardDAO.findRoomOccupancyRate();

            NumberFormat currencyFormat =
                    NumberFormat.getCurrencyInstance(Locale.forLanguageTag("fr-MA"));
            currencyFormat.setCurrency(Currency.getInstance("MAD"));

            totalPaymentsLabel.setText(
                    currencyFormat.format(totalPayments == null
                            ? BigDecimal.ZERO : totalPayments)
            );
            attendanceRateLabel.setText(formatPercentage(attendanceRate));
            roomOccupancyRateLabel.setText(formatPercentage(roomOccupancyRate));

            updateRateChart(attendanceChart, "Présents", attendanceRate);
            updateRateChart(roomOccupancyChart, "Occupées", roomOccupancyRate);
        } catch (SQLException e) {
            e.printStackTrace();
            showError("Impossible de charger les indicateurs du tableau de bord.");
        }
    }

    private void updateRateChart(PieChart chart, String occupiedLabel, double rate) {
        double displayedRate = Math.max(0, Math.min(rate, 100));
        chart.setData(FXCollections.observableArrayList(
                new PieChart.Data(occupiedLabel, displayedRate),
                new PieChart.Data("Restant", 100 - displayedRate)
        ));
        chart.setLegendVisible(false);
    }

    private String formatPercentage(double value) {
        return String.format(Locale.FRANCE, "%.1f%%", value);
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Tableau de bord");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
