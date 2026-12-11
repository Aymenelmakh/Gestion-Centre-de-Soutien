package ma.ensam.gestioncentre.model;

import java.time.LocalDate;

public class Inscription {
    private int id;
    private int eleveId;
    private int coursId;
    private StatutInscription statut;
    private LocalDate dateInscription;

    public Inscription() { }

    public Inscription(int id, int eleveId, int coursId, StatutInscription statut, LocalDate dateInscription) {
        this.id = id;
        this.eleveId = eleveId;
        this.coursId = coursId;
        this.statut = statut;
        this.dateInscription = dateInscription;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getEleveId() { return eleveId; }
    public void setEleveId(int eleveId) { this.eleveId = eleveId; }
    public int getCoursId() { return coursId; }
    public void setCoursId(int coursId) { this.coursId = coursId; }
    public StatutInscription getStatut() { return statut; }
    public void setStatut(StatutInscription statut) { this.statut = statut; }
    public LocalDate getDateInscription() { return dateInscription; }
    public void setDateInscription(LocalDate dateInscription) { this.dateInscription = dateInscription; }
}
