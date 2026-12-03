package ma.ensam.gestioncentre.model;

import java.math.BigDecimal;

public class Cours {

    private int id;
    private String intitule;
    private int matiereId;
    private int enseignantId;
    private int capaciteMax;
    private BigDecimal tarif;

    // Remplis par les jointures du DAO : utilisés pour l'affichage dans les tableaux
    private String matiereNom;
    private String enseignantNom;

    public Cours(int id, String intitule, int matiereId, int enseignantId,
                 int capaciteMax, BigDecimal tarif) {
        this.id = id;
        this.intitule = intitule;
        this.matiereId = matiereId;
        this.enseignantId = enseignantId;
        this.capaciteMax = capaciteMax;
        this.tarif = tarif;
    }

    // Constructeur pour un nouveau cours (id généré par la base)
    public Cours(String intitule, int matiereId, int enseignantId,
                 int capaciteMax, BigDecimal tarif) {
        this(0, intitule, matiereId, enseignantId, capaciteMax, tarif);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getIntitule() {
        return intitule;
    }

    public void setIntitule(String intitule) {
        this.intitule = intitule;
    }

    public int getMatiereId() {
        return matiereId;
    }

    public void setMatiereId(int matiereId) {
        this.matiereId = matiereId;
    }

    public int getEnseignantId() {
        return enseignantId;
    }

    public void setEnseignantId(int enseignantId) {
        this.enseignantId = enseignantId;
    }

    public int getCapaciteMax() {
        return capaciteMax;
    }

    public void setCapaciteMax(int capaciteMax) {
        this.capaciteMax = capaciteMax;
    }

    public BigDecimal getTarif() {
        return tarif;
    }

    public void setTarif(BigDecimal tarif) {
        this.tarif = tarif;
    }

    public String getMatiereNom() {
        return matiereNom;
    }

    public void setMatiereNom(String matiereNom) {
        this.matiereNom = matiereNom;
    }

    public String getEnseignantNom() {
        return enseignantNom;
    }

    public void setEnseignantNom(String enseignantNom) {
        this.enseignantNom = enseignantNom;
    }

    // Affichage dans les ComboBox (ex. choix d'un cours pour une inscription)
    @Override
    public String toString() {
        return intitule;
    }
}
