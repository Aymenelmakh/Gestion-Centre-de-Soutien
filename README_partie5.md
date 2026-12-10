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

## Fichiers partagés modifiés
* database/schema.sql : à mettre à jour (voir migrations/partie5_inscriptions_presences.sql)
* MainViewController.java : uniquement handleEnrollments() et handlePresences() (chargent la page dans contentArea)

## Méthodes utilisables par les parties 6 et 7
* InscriptionService : listerParEleve, listerParCours, placesRestantes
* PresenceService : tauxAssiduite, alertes

## Points à discuter
* Valeurs de statut : ACTIVE/ANNULEE (inscription), PRESENT/ABSENT/RETARD/EXCUSE (présence)
* Ajout de inscription.date_inscription et des CHECK sur les statuts
* Lectures SQL temporaires sur cours et creneau (TODO : remplacer par les services des parties 3 et 4)
* jour_semaine : 1 = lundi ... 7 = dimanche
