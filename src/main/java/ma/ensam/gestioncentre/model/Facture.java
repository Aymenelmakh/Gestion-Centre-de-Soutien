package ma.ensam.gestioncentre.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class Facture {

    private int id;
    private String numero;
    private int eleveId;
    private String eleveNom;
    private BigDecimal montantTotal = BigDecimal.ZERO;
    private BigDecimal montantPaye = BigDecimal.ZERO;
    private StatutFacture statut = StatutFacture.IMPAYEE;
    private LocalDate dateEmission = LocalDate.now();
    private List<FactureLigne> lignes = new ArrayList<>();

    public BigDecimal getSolde() {
        return montantTotal.subtract(montantPaye);
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getNumero() { return numero; }
    public void setNumero(String numero) { this.numero = numero; }
    public int getEleveId() { return eleveId; }
    public void setEleveId(int eleveId) { this.eleveId = eleveId; }
    public String getEleveNom() { return eleveNom; }
    public void setEleveNom(String eleveNom) { this.eleveNom = eleveNom; }
    public BigDecimal getMontantTotal() { return montantTotal; }
    public void setMontantTotal(BigDecimal montantTotal) { this.montantTotal = montantTotal; }
    public BigDecimal getMontantPaye() { return montantPaye; }
    public void setMontantPaye(BigDecimal montantPaye) { this.montantPaye = montantPaye; }
    public StatutFacture getStatut() { return statut; }
    public void setStatut(StatutFacture statut) { this.statut = statut; }
    public LocalDate getDateEmission() { return dateEmission; }
    public void setDateEmission(LocalDate dateEmission) { this.dateEmission = dateEmission; }
    public List<FactureLigne> getLignes() { return lignes; }
    public void setLignes(List<FactureLigne> lignes) { this.lignes = lignes; }
    
        private BigDecimal montantBrut = BigDecimal.ZERO;
    private BigDecimal remise = BigDecimal.ZERO;
    private String motifRemise;

    public BigDecimal getMontantBrut() { return montantBrut; }
    public void setMontantBrut(BigDecimal montantBrut) { this.montantBrut = montantBrut; }
    public BigDecimal getRemise() { return remise; }
    public void setRemise(BigDecimal remise) { this.remise = remise; }
    public String getMotifRemise() { return motifRemise; }
    public void setMotifRemise(String motifRemise) { this.motifRemise = motifRemise; }

}