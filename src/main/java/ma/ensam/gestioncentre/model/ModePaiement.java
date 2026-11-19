package ma.ensam.gestioncentre.model;

public enum ModePaiement {
    ESPECES("Espèces"), CHEQUE("Chèque"), VIREMENT("Virement");

    private final String label;
    ModePaiement(String label) { this.label = label; }
    public String getLabel() { return label; }
    @Override public String toString() { return label; }
}