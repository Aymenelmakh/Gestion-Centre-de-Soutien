package ma.ensam.gestioncentre.model;

import java.time.LocalDate;

public class Seance {
    private int id;
    private int creneauId;
    private LocalDate date;

    public Seance() { }

    public Seance(int id, int creneauId, LocalDate date) {
        this.id = id;
        this.creneauId = creneauId;
        this.date = date;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getCreneauId() { return creneauId; }
    public void setCreneauId(int creneauId) { this.creneauId = creneauId; }
    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
}
