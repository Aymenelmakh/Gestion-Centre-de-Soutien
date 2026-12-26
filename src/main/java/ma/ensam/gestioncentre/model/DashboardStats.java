package ma.ensam.gestioncentre.model;

import java.math.BigDecimal;

public class DashboardStats {

    private BigDecimal totalPayments;
    private double attendanceRate;
    private double roomOccupancyRate;

    public DashboardStats(BigDecimal totalPayments, double attendanceRate,
                          double roomOccupancyRate) {
        this.totalPayments = totalPayments;
        this.attendanceRate = attendanceRate;
        this.roomOccupancyRate = roomOccupancyRate;
    }

    public BigDecimal getTotalPayments() {
        return totalPayments;
    }

    public void setTotalPayments(BigDecimal totalPayments) {
        this.totalPayments = totalPayments;
    }

    public double getAttendanceRate() {
        return attendanceRate;
    }

    public void setAttendanceRate(double attendanceRate) {
        this.attendanceRate = attendanceRate;
    }

    public double getRoomOccupancyRate() {
        return roomOccupancyRate;
    }

    public void setRoomOccupancyRate(double roomOccupancyRate) {
        this.roomOccupancyRate = roomOccupancyRate;
    }
}
