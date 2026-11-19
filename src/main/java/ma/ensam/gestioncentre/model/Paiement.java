package ma.ensam.gestioncentre.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Paiement {

    private int id;
    private int factureId;
    private BigDecimal montant;
    private ModePaiement mode;
    private LocalDate datePaiement;

    public Paiement(int id, int factureId, BigDecimal montant,
                    ModePaiement mode, LocalDate datePaiement) {
        this.id = id;
        this.factureId = factureId;
        this.montant = montant;
        this.mode = mode;
        this.datePaiement = datePaiement;
    }

    public Paiement(int factureId, BigDecimal montant, ModePaiement mode) {
        this(0, factureId, montant, mode, LocalDate.now());
    }

    public int getId() { return id; }
    public int getFactureId() { return factureId; }
    public BigDecimal getMontant() { return montant; }
    public ModePaiement getMode() { return mode; }
    public LocalDate getDatePaiement() { return datePaiement; }
}
