USE gestion_centre_soutien;
ALTER TABLE facture
ADD COLUMN montant_brut DECIMAL(10, 2) NOT NULL DEFAULT 0,
    ADD COLUMN remise DECIMAL(10, 2) NOT NULL DEFAULT 0,
    ADD COLUMN motif_remise VARCHAR(255) NULL;
UPDATE facture
SET montant_brut = montant_total
WHERE montant_brut = 0;
ALTER TABLE facture_ligne
ADD COLUMN mois DATE NULL;