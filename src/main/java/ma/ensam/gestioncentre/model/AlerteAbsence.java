package ma.ensam.gestioncentre.model;

/** Un élève ayant atteint le seuil d'absences non excusées dans un cours. */
public record AlerteAbsence(int eleveId, int coursId, int nbAbsences) { }
