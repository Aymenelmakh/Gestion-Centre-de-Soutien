package ma.ensam.gestioncentre.model;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

public class Creneau {

    private static final DateTimeFormatter HEURE_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    private int id;
    private int coursId;
    private int salleId;
    private int jourSemaine; // 1 = lundi ... 7 = dimanche
    private LocalTime heureDebut;
    private LocalTime heureFin;

    // Remplis par les jointures du DAO pour l'affichage
    private String coursIntitule;
    private int enseignantId;
    private String enseignantNom;
    private String salleNom;

    public Creneau() {
    }

    public Creneau(int coursId, int salleId, int jourSemaine, LocalTime heureDebut, LocalTime heureFin) {
        this(0, coursId, salleId, jourSemaine, heureDebut, heureFin);
    }

    public Creneau(int id, int coursId, int salleId, int jourSemaine, LocalTime heureDebut, LocalTime heureFin) {
        this.id = id;
        this.coursId = coursId;
        this.salleId = salleId;
        this.jourSemaine = jourSemaine;
        this.heureDebut = heureDebut;
        this.heureFin = heureFin;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getCoursId() {
        return coursId;
    }

    public void setCoursId(int coursId) {
        this.coursId = coursId;
    }

    public int getSalleId() {
        return salleId;
    }

    public void setSalleId(int salleId) {
        this.salleId = salleId;
    }

    public int getJourSemaine() {
        return jourSemaine;
    }

    public void setJourSemaine(int jourSemaine) {
        this.jourSemaine = jourSemaine;
    }

    public LocalTime getHeureDebut() {
        return heureDebut;
    }

    public void setHeureDebut(LocalTime heureDebut) {
        this.heureDebut = heureDebut;
    }

    public LocalTime getHeureFin() {
        return heureFin;
    }

    public void setHeureFin(LocalTime heureFin) {
        this.heureFin = heureFin;
    }

    public String getCoursIntitule() {
        return coursIntitule;
    }

    public void setCoursIntitule(String coursIntitule) {
        this.coursIntitule = coursIntitule;
    }

    public int getEnseignantId() {
        return enseignantId;
    }

    public void setEnseignantId(int enseignantId) {
        this.enseignantId = enseignantId;
    }

    public String getEnseignantNom() {
        return enseignantNom;
    }

    public void setEnseignantNom(String enseignantNom) {
        this.enseignantNom = enseignantNom;
    }

    public String getSalleNom() {
        return salleNom;
    }

    public void setSalleNom(String salleNom) {
        this.salleNom = salleNom;
    }

    public static String nomJour(int jourSemaine) {
        return switch (jourSemaine) {
            case 1 -> "Lundi";
            case 2 -> "Mardi";
            case 3 -> "Mercredi";
            case 4 -> "Jeudi";
            case 5 -> "Vendredi";
            case 6 -> "Samedi";
            case 7 -> "Dimanche";
            default -> "Jour " + jourSemaine;
        };
    }

    public static String nomJourCourt(int jourSemaine) {
        return switch (jourSemaine) {
            case 1 -> "Lun";
            case 2 -> "Mar";
            case 3 -> "Mer";
            case 4 -> "Jeu";
            case 5 -> "Ven";
            case 6 -> "Sam";
            case 7 -> "Dim";
            default -> "J" + jourSemaine;
        };
    }

    public String getJourLibelle() {
        return nomJour(jourSemaine);
    }

    public String getHoraireLibelle() {
        String debut = heureDebut != null ? heureDebut.format(HEURE_FORMAT) : "?";
        String fin = heureFin != null ? heureFin.format(HEURE_FORMAT) : "?";
        return debut + " - " + fin;
    }

    public String libelle() {
        String cours = (coursIntitule != null && !coursIntitule.isBlank()) ? coursIntitule : "Cours #" + coursId;
        String salle = (salleNom != null && !salleNom.isBlank()) ? salleNom : "Salle #" + salleId;
        String debut = heureDebut != null ? heureDebut.format(HEURE_FORMAT) : "?";
        String fin = heureFin != null ? heureFin.format(HEURE_FORMAT) : "?";
        return cours + " • " + salle + " (" + nomJourCourt(jourSemaine) + " " + debut + "-" + fin + ")";
    }

    @Override
    public String toString() {
        return libelle();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Creneau creneau)) return false;
        return id != 0 && id == creneau.id;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
