package ma.ensam.gestioncentre.model;

/** Une ligne de la feuille de présence : l'élève et son statut (null = pas encore saisi). */
public record LignePresence(Eleve eleve, StatutPresence statut) { }
