package ma.ensam.gestioncentre.model;

public class User {

    private int id;
    private String nom;
    private String login;
    private String email;
    private String password;
    private String role;
    private Integer enseignantId;
    private String statut;

    public User(int id, String nom, String login, String email,
                String password, String role, Integer enseignantId, String statut) {
        this.id = id;
        this.nom = nom;
        this.login = login;
        this.email = email;
        this.password = password;
        this.role = role;
        this.enseignantId = enseignantId;
        this.statut = statut;
    }

    public int getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }

    public String getLogin() {
        return login;
    }

    public String getEmail() {
        return email;
    }

    public String getPassword() {
        return password;
    }

    public String getRole() {
        return role;
    }

    public Integer getEnseignantId() {
        return enseignantId;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public void setLogin(String login) {
        this.login = login;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public void setEnseignantId(Integer enseignantId) {
        this.enseignantId = enseignantId;
    }

    public String getStatut() {
        return statut;
    }

    public void setStatut(String statut) {
        this.statut = statut;
    }
}