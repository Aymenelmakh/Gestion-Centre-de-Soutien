package ma.ensam.gestioncentre.model;

/** Cours minimal pour les listes déroulantes (en attendant CoursService de la partie 3). */
public record CoursOption(int id, String intitule) {
    @Override
    public String toString() {
        return intitule;
    }
}
