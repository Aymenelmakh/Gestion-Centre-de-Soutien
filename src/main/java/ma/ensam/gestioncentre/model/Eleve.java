package ma.ensam.gestioncentre.model;

public class Eleve {

    private int id;
    private String nom;
    private String prenom;
    private String niveau;

    public Eleve(int id, String nom, String prenom, String niveau) {
        this.id = id;
        this.nom = nom;
        this.prenom = prenom;
        this.niveau = niveau;
    }

    // Constructeur pour un nouvel élève (id généré par la base)
    public Eleve(String nom, String prenom, String niveau) {
        this(0, nom, prenom, niveau);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getPrenom() {
        return prenom;
    }

    public void setPrenom(String prenom) {
        this.prenom = prenom;
    }

    public String getNiveau() {
        return niveau;
    }

    public void setNiveau(String niveau) {
        this.niveau = niveau;
    }

    public String getNomComplet() {
        return prenom + " " + nom;
    }

    @Override
    public String toString() {
        return getNomComplet();
    }
}
