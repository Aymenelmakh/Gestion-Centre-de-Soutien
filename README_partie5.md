# Partie 5 — Inscriptions et présences

## Contenu
* Modèles : Inscription, Seance, Presence, StatutInscription, StatutPresence, LignePresence, AlerteAbsence
* DAO : InscriptionDAO, SeanceDAO, PresenceDAO (SQL uniquement, PreparedStatement)
* Services : InscriptionService, PresenceService (validations, droits)
* Style : inscriptions-presences.css (classes préfixées .inscription-page / .presence-page)
* Écrans : inscriptions-view.fxml + InscriptionController ; presences-view.fxml + PresenceController
  (setCurrentUser(User), comme EleveController)
* Erreurs : SQLException (technique) et IllegalArgumentException (règle métier), comme la partie 2

## Règles métier
* ADMIN et SECRETAIRE : inscriptions en écriture ; ENSEIGNANT : consultation seulement
* Inscription refusée si le cours est complet (contrôle + insertion dans une transaction, ligne du cours verrouillée)
* Doublon refusé ; une inscription annulée est réactivée (contrainte UNIQUE eleve_id + cours_id)
* Présences : ADMIN/SECRETAIRE sur tous les cours, ENSEIGNANT uniquement sur ses propres cours
* Présences : seuls les élèves inscrits (ACTIVE) au cours, jamais pour une séance à venir
* Assiduité = (PRESENT + RETARD) / séances saisies, absences excusées exclues
* Alerte = au moins 3 absences non excusées (ABSENT) dans un cours (SEUIL_ABSENCES_DEFAUT)

## Schéma et mise à niveau

Une nouvelle installation utilise `database/schema.sql`. Pour une base MySQL 8 existante
où la colonne `inscription.date_inscription` manque, exécuter
[`004_inscription_date.sql`](database/migrations/004_inscription_date.sql) dans la base du centre.
Vérifier la base sélectionnée avec `SELECT DATABASE()` avant l'exécution.

Ce correctif conserve les inscriptions anciennes sans date et ne modifie aucun statut.
Les inscriptions actives non datées restent dans les feuilles de présence et sont
signalées séparément du graphique mensuel. Une deuxième exécution laisse la colonne existante intacte.
Ne pas enchaîner avec l'ancien script `partie5_inscriptions_presences.sql`, qui ajoute
la même colonne et réécrit certains statuts.

## Vérification sur une base de test

1. Ouvrir Centre et actualiser. Comparer les six mois aux inscriptions actives datées.
   Vérifier que le bouton redevient disponible après une erreur de connexion.
2. Ouvrir Présences. Comparer un cours sans séance, une séance sans inscrit et une séance passée avec inscrits.
3. Pointer un retard et une absence, annuler le changement de cours, enregistrer puis rouvrir la feuille.
   Vérifier la persistance des deux statuts et la conservation des autres pointages.
4. Vérifier le seuil de trois absences pour le même élève et le même cours.
5. Générer deux fois la même période. Vérifier que la seconde exécution ne crée aucune séance
   et que les pointages existants restent identiques.

## Méthodes utilisables par les parties 6 et 7
* InscriptionService : listerParEleve, listerParCours, placesRestantes
* PresenceService : tauxAssiduite, alertes

## Points à discuter
* Valeurs de statut : ACTIVE/ANNULEE (inscription), PRESENT/ABSENT/RETARD/EXCUSE (présence)
* Lectures SQL temporaires sur cours et creneau (TODO : remplacer par les services des parties 3 et 4)
* jour_semaine : 1 = lundi ... 7 = dimanche
