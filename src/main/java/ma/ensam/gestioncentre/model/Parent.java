package ma.ensam.gestioncentre.model;

public class Parent {

    private int id;
    private String nom;
    private String telephone;

    public Parent(int id, String nom, String telephone) {
        this.id = id;
        this.nom = nom;
        this.telephone = telephone;
    }

    // Constructeur pour un nouveau parent (id généré par la base)
    public Parent(String nom, String telephone) {
        this(0, nom, telephone);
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

    public String getTelephone() {
        return telephone;
    }

    public void setTelephone(String telephone) {
        this.telephone = telephone;
    }

    @Override
    public String toString() {
        return nom;
    }
}
