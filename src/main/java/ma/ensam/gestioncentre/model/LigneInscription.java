package ma.ensam.gestioncentre.model;

/** Une ligne du tableau des inscrits : l'inscription et l'élève correspondant. */
public record LigneInscription(Inscription inscription, Eleve eleve) { }
