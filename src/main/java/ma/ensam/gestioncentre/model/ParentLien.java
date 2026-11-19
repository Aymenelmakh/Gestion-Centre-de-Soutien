package ma.ensam.gestioncentre.model;

/**
 * Représente un parent lié à un élève (table eleve_parent).
 * payeur = true : ce parent est le responsable du paiement (utilisé par la facturation).
 */
public class ParentLien {

    private Parent parent;
    private boolean payeur;

    public ParentLien(Parent parent, boolean payeur) {
        this.parent = parent;
        this.payeur = payeur;
    }

    public Parent getParent() {
        return parent;
    }

    public boolean isPayeur() {
        return payeur;
    }

    public void setPayeur(boolean payeur) {
        this.payeur = payeur;
    }
}
