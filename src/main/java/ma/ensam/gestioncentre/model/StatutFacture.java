package ma.ensam.gestioncentre.model;

public enum StatutFacture {
    IMPAYEE("Impayée"), PARTIELLE("Partielle"), PAYEE("Payée"), ANNULEE("Annulée");

    private final String label;
    StatutFacture(String label) { this.label = label; }
    public String getLabel() { return label; }
    @Override public String toString() { return label; }
} 
    
