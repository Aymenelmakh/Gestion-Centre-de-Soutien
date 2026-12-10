USE gestion_centre_soutien;

-- Partie 5 : durcissement des tables inscription et presence.
-- A reporter aussi dans database/schema.sql (CREATE TABLE inscription / presence).
-- Pour une base DEJA creee : executer ce fichier une seule fois.

-- 1) Normaliser d'eventuelles anciennes valeurs avant d'ajouter les CHECK
UPDATE inscription SET statut = 'ACTIVE'
 WHERE statut NOT IN ('ACTIVE', 'ANNULEE');
UPDATE presence SET statut = 'ABSENT'
 WHERE statut NOT IN ('PRESENT', 'ABSENT', 'RETARD', 'EXCUSE');

-- 2) Date d'inscription (presente dans le diagramme de classes, absente du schema)
ALTER TABLE inscription
    ADD COLUMN date_inscription DATE NOT NULL DEFAULT (CURRENT_DATE);

-- 3) Valeurs de statut autorisees
ALTER TABLE inscription
    ADD CONSTRAINT chk_inscription_statut CHECK (statut IN ('ACTIVE', 'ANNULEE'));

ALTER TABLE presence
    ADD CONSTRAINT chk_presence_statut CHECK (statut IN ('PRESENT', 'ABSENT', 'RETARD', 'EXCUSE'));
