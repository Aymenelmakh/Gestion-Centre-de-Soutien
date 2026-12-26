package ma.ensam.gestioncentre.model;

import java.time.LocalDate;
import java.util.Objects;

public class Seance {
    private int id;
    private int creneauId;
    private LocalDate dateSeance;

    public Seance() {
    }

    public Seance(int creneauId, LocalDate dateSeance) {
        this.creneauId = creneauId;
        this.dateSeance = dateSeance;
    }

    public Seance(int id, int creneauId, LocalDate dateSeance) {
        this.id = id;
        this.creneauId = creneauId;
        this.dateSeance = dateSeance;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getCreneauId() {
        return creneauId;
    }

    public void setCreneauId(int creneauId) {
        this.creneauId = creneauId;
    }

    public LocalDate getDateSeance() {
        return dateSeance;
    }

    public void setDateSeance(LocalDate dateSeance) {
        this.dateSeance = dateSeance;
    }

    // Compatibilité avec le code qui appelle getDate() / setDate()
    public LocalDate getDate() {
        return dateSeance;
    }

    public void setDate(LocalDate date) {
        this.dateSeance = date;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Seance seance)) return false;
        return id != 0 && id == seance.id;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}