package ma.ensam.gestioncentre.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public class FactureLigne {

    private int id;
    private int factureId;
    private Integer coursId;
    private String libelle;
    private BigDecimal prixUnitaire;
    private LocalDate mois;

    public FactureLigne(String libelle, BigDecimal prixUnitaire) {
        this(0, 0, null, libelle, prixUnitaire, null);
    }

    public FactureLigne(int id, int factureId, Integer coursId,
                        String libelle, BigDecimal prixUnitaire) {
        this(id, factureId, coursId, libelle, prixUnitaire, null);
    }

    public FactureLigne(int id, int factureId, Integer coursId,
                        String libelle, BigDecimal prixUnitaire, LocalDate mois) {
        this.id = id;
        this.factureId = factureId;
        this.coursId = coursId;
        this.libelle = libelle;
        this.prixUnitaire = prixUnitaire;
        this.mois = mois;
    }

    public int getId() { return id; }
    public int getFactureId() { return factureId; }
    public Integer getCoursId() { return coursId; }
    public String getLibelle() { return libelle; }
    public BigDecimal getPrixUnitaire() { return prixUnitaire; }
    public LocalDate getMois() { return mois; }
    public void setCoursId(Integer coursId) { this.coursId = coursId; }
}