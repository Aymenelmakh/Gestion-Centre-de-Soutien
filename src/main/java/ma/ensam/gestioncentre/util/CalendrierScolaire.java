package ma.ensam.gestioncentre.util;

import java.text.Normalizer;
import java.time.YearMonth;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class CalendrierScolaire {

    /** Niveaux pris en charge par le centre (collège et lycée). */
    public enum Niveau {
        PREMIERE_AC("1ère année collège"),
        DEUXIEME_AC("2ème année collège"),
        TROISIEME_AC("3ème année collège"),
        TRONC_COMMUN("Tronc commun"),
        PREMIERE_BAC("1ère année Bac"),
        DEUXIEME_BAC("2ème année Bac");

        private final String label;
        Niveau(String label) { this.label = label; }
        public String getLabel() { return label; }

        /** Retrouve le niveau depuis un texte libre ; null si non reconnu ou hors périmètre. */
        public static Niveau depuis(String texte) {
            if (texte == null) {
                return null;
            }
            String n = Normalizer.normalize(texte, Normalizer.Form.NFD)
                    .replaceAll("\\p{M}", "")
                    .toLowerCase()
                    .replaceAll("[^a-z0-9 ]", " ")
                    .replaceAll("\\s+", " ")
                    .trim();

            if (n.contains("primaire") || n.contains("prescolaire")
                    || n.contains("section") || n.contains("maternelle")) {
                return null;
            }
            if (n.contains("tronc") || n.equals("tc")) {
                return TRONC_COMMUN;
            }

            Matcher m = Pattern.compile("(?<![0-9a-z])([123])").matcher(n);
            int rang = m.find() ? Integer.parseInt(m.group(1)) : 0;

            if (n.contains("bac")) {
                return rang == 2 ? DEUXIEME_BAC : rang == 1 ? PREMIERE_BAC : null;
            }
            boolean college = n.contains("coll") || n.matches(".*\\b[123] ?ac\\b.*");
            if (college) {
                return switch (rang) {
                    case 1 -> PREMIERE_AC;
                    case 2 -> DEUXIEME_AC;
                    case 3 -> TROISIEME_AC;
                    default -> null;
                };
            }
            return null;
        }
    }

    private CalendrierScolaire() {}

    /** Septembre à juin : juillet et août ne sont pas facturés. */
    public static boolean estMoisScolaire(YearMonth m) {
        int mois = m.getMonthValue();
        return mois >= 9 || mois <= 6;
    }

    public static YearMonth debutAnneeScolaire(YearMonth m) {
        int annee = m.getMonthValue() >= 7 ? m.getYear() : m.getYear() - 1;
        return YearMonth.of(annee, 9);
    }

    /** Dernier mois facturable : mai pour la 2ème Bac, juin pour les autres niveaux. */
    public static YearMonth finAnnee(YearMonth ref, String niveau) {
        int plus = Niveau.depuis(niveau) == Niveau.DEUXIEME_BAC ? 8 : 9;
        return debutAnneeScolaire(ref).plusMonths(plus);
    }
}
