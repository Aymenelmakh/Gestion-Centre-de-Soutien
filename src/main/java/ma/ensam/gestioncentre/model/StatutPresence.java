package ma.ensam.gestioncentre.model;

public enum StatutPresence {
    PRESENT("Présent"), ABSENT("Absent"), RETARD("Retard"), EXCUSE("Excusé");

    private final String libelle;

    StatutPresence(String libelle) { this.libelle = libelle; }

    public String getLibelle() { return libelle; }
}
