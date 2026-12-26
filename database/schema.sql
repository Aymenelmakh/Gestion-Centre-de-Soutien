USE gestion_centre_soutien;

-- =========================================
-- 1. ENSEIGNANTS
-- =========================================

CREATE TABLE IF NOT EXISTS enseignant (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nom VARCHAR(100) NOT NULL,
    email VARCHAR(150) UNIQUE
    ) ENGINE=InnoDB;


-- =========================================
-- 2. UTILISATEURS
-- =========================================

CREATE TABLE IF NOT EXISTS utilisateur (
                                           id INT AUTO_INCREMENT PRIMARY KEY,
                                           nom VARCHAR(100) NOT NULL,
    login VARCHAR(100) NOT NULL UNIQUE,
    email VARCHAR(150) NOT NULL UNIQUE,
    mot_de_passe VARCHAR(255) NOT NULL,
    role VARCHAR(30) NOT NULL,
    enseignant_id INT UNIQUE,
    statut VARCHAR(20) NOT NULL DEFAULT 'ACTIF',

    CONSTRAINT fk_utilisateur_enseignant
    FOREIGN KEY (enseignant_id)
    REFERENCES enseignant(id)
    ON DELETE SET NULL,

    CONSTRAINT chk_utilisateur_role
    CHECK (role IN ('ADMIN', 'SECRETAIRE', 'ENSEIGNANT'))
    ) ENGINE=InnoDB;


-- =========================================
-- 3. ELEVES
-- =========================================

CREATE TABLE IF NOT EXISTS eleve (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nom VARCHAR(100) NOT NULL,
    prenom VARCHAR(100) NOT NULL,
    niveau VARCHAR(50) NOT NULL
    ) ENGINE=InnoDB;


-- =========================================
-- 4. PARENTS
-- =========================================

CREATE TABLE IF NOT EXISTS parent (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nom VARCHAR(100) NOT NULL,
    telephone VARCHAR(20)
    ) ENGINE=InnoDB;


-- =========================================
-- 5. RELATION ELEVES - PARENTS
-- =========================================

CREATE TABLE IF NOT EXISTS eleve_parent (
    eleve_id INT NOT NULL,
    parent_id INT NOT NULL,
    payeur BOOLEAN NOT NULL DEFAULT FALSE,

    PRIMARY KEY (eleve_id, parent_id),

    CONSTRAINT fk_eleve_parent_eleve
    FOREIGN KEY (eleve_id)
    REFERENCES eleve(id)
    ON DELETE CASCADE,

    CONSTRAINT fk_eleve_parent_parent
    FOREIGN KEY (parent_id)
    REFERENCES parent(id)
    ON DELETE CASCADE
    ) ENGINE=InnoDB;


-- =========================================
-- 6. MATIERES
-- =========================================

CREATE TABLE IF NOT EXISTS matiere (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nom VARCHAR(100) NOT NULL UNIQUE
    ) ENGINE=InnoDB;


-- =========================================
-- 7. RELATION ENSEIGNANTS - MATIERES
-- =========================================

CREATE TABLE IF NOT EXISTS enseignant_matiere (
    enseignant_id INT NOT NULL,
    matiere_id INT NOT NULL,

    PRIMARY KEY (enseignant_id, matiere_id),

    FOREIGN KEY (enseignant_id)
    REFERENCES enseignant(id)
    ON DELETE CASCADE,

    FOREIGN KEY (matiere_id)
    REFERENCES matiere(id)
    ON DELETE CASCADE
    ) ENGINE=InnoDB;


-- =========================================
-- 8. COURS
-- =========================================

CREATE TABLE IF NOT EXISTS cours (
    id INT AUTO_INCREMENT PRIMARY KEY,
    intitule VARCHAR(150) NOT NULL,
    matiere_id INT NOT NULL,
    enseignant_id INT NOT NULL,
    capacite_max INT NOT NULL,
    tarif DECIMAL(10,2) NOT NULL,

    CONSTRAINT fk_cours_matiere
    FOREIGN KEY (matiere_id)
    REFERENCES matiere(id),

    CONSTRAINT fk_cours_enseignant
    FOREIGN KEY (enseignant_id)
    REFERENCES enseignant(id),

    CONSTRAINT chk_cours_capacite
    CHECK (capacite_max > 0),

    CONSTRAINT chk_cours_tarif
    CHECK (tarif >= 0)
    ) ENGINE=InnoDB;


-- =========================================
-- 9. SALLES
-- =========================================

CREATE TABLE IF NOT EXISTS salle (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nom VARCHAR(100) NOT NULL UNIQUE,
    capacite INT NOT NULL,

    CONSTRAINT chk_salle_capacite
    CHECK (capacite > 0)
    ) ENGINE=InnoDB;


-- =========================================
-- 10. CRENEAUX
-- =========================================

CREATE TABLE IF NOT EXISTS creneau (
    id INT AUTO_INCREMENT PRIMARY KEY,
    cours_id INT NOT NULL,
    salle_id INT NOT NULL,
    jour_semaine TINYINT NOT NULL,
    heure_debut TIME NOT NULL,
    heure_fin TIME NOT NULL,

    CONSTRAINT fk_creneau_cours
    FOREIGN KEY (cours_id)
    REFERENCES cours(id),

    CONSTRAINT fk_creneau_salle
    FOREIGN KEY (salle_id)
    REFERENCES salle(id),

    CONSTRAINT chk_creneau_jour
    CHECK (jour_semaine BETWEEN 1 AND 7),

    CONSTRAINT chk_creneau_heures
    CHECK (heure_fin > heure_debut)
    ) ENGINE=InnoDB;


-- =========================================
-- 11. SEANCES
-- =========================================

CREATE TABLE IF NOT EXISTS seance (
    id INT AUTO_INCREMENT PRIMARY KEY,
    creneau_id INT NOT NULL,
    date_seance DATE NOT NULL,

    CONSTRAINT fk_seance_creneau
    FOREIGN KEY (creneau_id)
    REFERENCES creneau(id),

    CONSTRAINT uq_seance_creneau_date
    UNIQUE (creneau_id, date_seance)
    ) ENGINE=InnoDB;


-- =========================================
-- 12. INSCRIPTIONS
-- =========================================

CREATE TABLE IF NOT EXISTS inscription (
    id INT AUTO_INCREMENT PRIMARY KEY,
    eleve_id INT NOT NULL,
    cours_id INT NOT NULL,
    statut VARCHAR(30) NOT NULL,
    date_inscription DATE NOT NULL DEFAULT (CURRENT_DATE),

    CONSTRAINT fk_inscription_eleve
    FOREIGN KEY (eleve_id)
    REFERENCES eleve(id),

    CONSTRAINT fk_inscription_cours
    FOREIGN KEY (cours_id)
    REFERENCES cours(id),

    CONSTRAINT uq_inscription_eleve_cours
    UNIQUE (eleve_id, cours_id),

    CONSTRAINT chk_inscription_statut
    CHECK (statut IN ('ACTIVE', 'ANNULEE'))
    ) ENGINE=InnoDB;

-- =========================================
-- 13. PRESENCES
-- =========================================

CREATE TABLE IF NOT EXISTS presence (
    id INT AUTO_INCREMENT PRIMARY KEY,
    seance_id INT NOT NULL,
    eleve_id INT NOT NULL,
    statut VARCHAR(30) NOT NULL,

    CONSTRAINT fk_presence_seance
    FOREIGN KEY (seance_id)
    REFERENCES seance(id),

    CONSTRAINT fk_presence_eleve
    FOREIGN KEY (eleve_id)
    REFERENCES eleve(id),

    CONSTRAINT uq_presence_seance_eleve
    UNIQUE (seance_id, eleve_id),

    CONSTRAINT chk_presence_statut
    CHECK (statut IN ('PRESENT', 'ABSENT', 'RETARD', 'EXCUSE'))
    ) ENGINE=InnoDB;


-- =========================================
-- 14. FACTURES
-- =========================================

CREATE TABLE IF NOT EXISTS facture (
    id INT AUTO_INCREMENT PRIMARY KEY,
    numero VARCHAR(50) NOT NULL UNIQUE,
    eleve_id INT NOT NULL,
    montant_total DECIMAL(10,2) NOT NULL,
    statut VARCHAR(30) NOT NULL,
    montant_brut DECIMAL(10,2) NOT NULL DEFAULT 0,
    remise DECIMAL(10,2) NOT NULL DEFAULT 0,
    motif_remise VARCHAR(255) NULL, 
    date_emission DATE NOT NULL DEFAULT (CURRENT_DATE),
    CONSTRAINT fk_facture_eleve
    FOREIGN KEY (eleve_id)
    REFERENCES eleve(id),

    CONSTRAINT chk_facture_montant
    CHECK (montant_total >= 0)
    ) ENGINE=InnoDB;


-- =========================================
-- 15. LIGNES DE FACTURES
-- =========================================

CREATE TABLE IF NOT EXISTS facture_ligne (
    id INT AUTO_INCREMENT PRIMARY KEY,
    facture_id INT NOT NULL,
    cours_id INT NULL,
    prix_unitaire DECIMAL(10,2) NOT NULL,
    libelle VARCHAR(150) NOT NULL DEFAULT '',
    mois DATE NULL,
    CONSTRAINT fk_facture_ligne_facture
    FOREIGN KEY (facture_id)
    REFERENCES facture(id),

    CONSTRAINT fk_facture_ligne_cours
    FOREIGN KEY (cours_id)
    REFERENCES cours(id),

    CONSTRAINT chk_facture_ligne_prix
    CHECK (prix_unitaire >= 0)
    ) ENGINE=InnoDB;


-- =========================================
-- 16. PAIEMENTS
-- =========================================

CREATE TABLE IF NOT EXISTS paiement (
    id INT AUTO_INCREMENT PRIMARY KEY,
    facture_id INT NOT NULL,
    montant DECIMAL(10,2) NOT NULL,
    mode VARCHAR(30) NOT NULL,
    date_paiement DATE NOT NULL DEFAULT (CURRENT_DATE),

    CONSTRAINT fk_paiement_facture
    FOREIGN KEY (facture_id)
    REFERENCES facture(id),

    CONSTRAINT chk_paiement_montant
    CHECK (montant > 0)
    ) ENGINE=InnoDB;
