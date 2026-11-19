package ma.ensam.gestioncentre.model;

import java.math.BigDecimal;

public class FactureLigne {

    private int id;
    private int factureId;
    private Integer coursId;          // null tant que le module Cours n'est pas intégré
    private String libelle;
    private BigDecimal prixUnitaire;

    public FactureLigne(String libelle, BigDecimal prixUnitaire) {
        this(0, 0, null, libelle, prixUnitaire);
    }

    public FactureLigne(int id, int factureId, Integer coursId,
                        String libelle, BigDecimal prixUnitaire) {
        this.id = id;
        this.factureId = factureId;
        this.coursId = coursId;
        this.libelle = libelle;
        this.prixUnitaire = prixUnitaire;
    }

    public int getId() { return id; }
    public int getFactureId() { return factureId; }
    public Integer getCoursId() { return coursId; }
    public String getLibelle() { return libelle; }
    public BigDecimal getPrixUnitaire() { return prixUnitaire; }
    public void setCoursId(Integer coursId) { this.coursId = coursId; }
}
