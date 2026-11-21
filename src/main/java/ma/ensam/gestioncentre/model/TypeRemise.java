package ma.ensam.gestioncentre.model;

public enum TypeRemise {
    AUCUNE("Aucune"), POURCENTAGE("Pourcentage (%)"), MONTANT("Montant fixe (MAD)");

    private final String label;
    TypeRemise(String label) { this.label = label; }
    @Override public String toString() { return label; }
}
