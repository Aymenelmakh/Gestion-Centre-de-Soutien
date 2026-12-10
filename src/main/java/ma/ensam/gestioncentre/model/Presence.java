package ma.ensam.gestioncentre.model;

public class Presence {
    private int id;
    private int seanceId;
    private int eleveId;
    private StatutPresence statut;

    public Presence() { }

    public Presence(int id, int seanceId, int eleveId, StatutPresence statut) {
        this.id = id;
        this.seanceId = seanceId;
        this.eleveId = eleveId;
        this.statut = statut;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getSeanceId() { return seanceId; }
    public void setSeanceId(int seanceId) { this.seanceId = seanceId; }
    public int getEleveId() { return eleveId; }
    public void setEleveId(int eleveId) { this.eleveId = eleveId; }
    public StatutPresence getStatut() { return statut; }
    public void setStatut(StatutPresence statut) { this.statut = statut; }
}
