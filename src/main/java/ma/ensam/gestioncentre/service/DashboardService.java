package ma.ensam.gestioncentre.service;

import ma.ensam.gestioncentre.dao.DashboardDAO;
import ma.ensam.gestioncentre.model.DashboardStats;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Objects;

public class DashboardService {

    private final DashboardDAO dashboardDAO;

    public DashboardService() {
        this(new DashboardDAO());
    }

    public DashboardService(DashboardDAO dashboardDAO) {
        this.dashboardDAO = Objects.requireNonNull(dashboardDAO);
    }

    public DashboardStats loadDashboardStats() throws SQLException {
        LocalDate today = LocalDate.now();
        return loadDashboardStats(today.withDayOfMonth(1), today);
    }

    public DashboardStats loadDashboardStats(LocalDate start, LocalDate end)
            throws SQLException {
        BigDecimal totalPayments = dashboardDAO.findTotalPayments();
        double attendanceRate = dashboardDAO.findAttendanceRate(start, end);
        double roomOccupancyRate = dashboardDAO.findRoomOccupancyRate();

        return new DashboardStats(
                totalPayments,
                attendanceRate,
                roomOccupancyRate
        );
    }
}
