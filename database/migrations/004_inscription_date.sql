-- MySQL 8. Exécuter sur la base du centre. Aucun historique n'est reconstitué.
-- Les inscriptions existantes sans date restent explicitement non datées.
SET @missing_date = NOT EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'inscription' AND column_name = 'date_inscription'
);
SET @add_date = IF(@missing_date,
    'ALTER TABLE inscription ADD COLUMN date_inscription DATE NULL DEFAULT NULL', 'SELECT 1');
PREPARE migration FROM @add_date;
EXECUTE migration;
DEALLOCATE PREPARE migration;
SET @date_default = IF(@missing_date,
    IF(EXISTS(SELECT 1 FROM inscription WHERE date_inscription IS NULL),
       'ALTER TABLE inscription ALTER COLUMN date_inscription SET DEFAULT (CURRENT_DATE)',
       'ALTER TABLE inscription MODIFY date_inscription DATE NOT NULL DEFAULT (CURRENT_DATE)'), 'SELECT 1');
PREPARE migration FROM @date_default;
EXECUTE migration;
DEALLOCATE PREPARE migration;
