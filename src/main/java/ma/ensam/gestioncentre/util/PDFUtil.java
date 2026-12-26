package ma.ensam.gestioncentre.util;

import ma.ensam.gestioncentre.model.Facture;
import ma.ensam.gestioncentre.model.FactureLigne;
import ma.ensam.gestioncentre.model.Paiement;
import ma.ensam.gestioncentre.model.Parent;
import ma.ensam.gestioncentre.model.StatutFacture;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

import java.awt.Color;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;
import java.util.List;

public final class PDFUtil {

    // ---- Palette de l'application ----
    private static final Color VERT = new Color(0x18, 0x3D, 0x35);
    private static final Color VERT_CLAIR = new Color(0xDC, 0xE6, 0xDF);
    private static final Color BEIGE = new Color(0xF6, 0xF3, 0xEC);
    private static final Color LIGNE = new Color(0xE4, 0xE0, 0xD4);
    private static final Color OCRE = new Color(0xD9, 0x95, 0x4A);
    private static final Color BRUN = new Color(0x98, 0x72, 0x46);
    private static final Color TEXTE = new Color(0x3A, 0x47, 0x41);
    private static final Color GRIS = new Color(0x6F, 0x74, 0x6D);
    private static final Color ROUGE = new Color(0xA9, 0x44, 0x38);
    private static final Color ZEBRE = new Color(0xFC, 0xFB, 0xF8);
    private static final Color BLANC = Color.WHITE;

    // ---- Polices (standard PDF) ----
    private static final PDType1Font SANS =
            new PDType1Font(Standard14Fonts.FontName.HELVETICA);
    private static final PDType1Font SANS_GRAS =
            new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
    private static final PDType1Font SANS_ITALIQUE =
            new PDType1Font(Standard14Fonts.FontName.HELVETICA_OBLIQUE);
    private static final PDType1Font SERIF_GRAS =
            new PDType1Font(Standard14Fonts.FontName.TIMES_BOLD);

    // ---- Mise en page (A4) ----
    private static final float L = PDRectangle.A4.getWidth();
    private static final float H = PDRectangle.A4.getHeight();
    private static final float M = 40;                 // marge
    private static final float CONTENU = L - 2 * M;    // largeur utile
    private static final float BAS = 75;               // limite basse du contenu
    private static final float LARGEUR_TOTAUX = 230;

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private PDFUtil() {}

    // ==================================================================
    // Point d'entrée
    // ==================================================================

    public static void genererRecu(Facture facture, List<Paiement> paiements,
                                   Parent payeur, File sortie) throws IOException {

        try (PDDocument document = new PDDocument()) {

            Feuille f = new Feuille(document, facture.getNumero());

            enTete(f, facture, !paiements.isEmpty());
            cartes(f, facture, payeur);
            tableauLignes(f, facture);
            totaux(f, facture);
            if (!paiements.isEmpty()) {
                tableauPaiements(f, paiements);
            }
            resume(f, facture);
            signature(f);

            f.fermer();
            document.save(sortie);
        }
    }

    // ==================================================================
    // Sections
    // ==================================================================

    private static void enTete(Feuille f, Facture facture, boolean aDesPaiements)
            throws IOException {

        float hauteur = 92;
        f.rect(0, H - hauteur, L, hauteur, VERT);

        // Logo : cercle + astérisque (comme dans la barre de l'application)
        float cx = M + 20, cy = H - 46, r = 19;
        f.cercle(cx, cy, r, BEIGE, 1.2f);
        f.asterisque(cx, cy, r * 0.55f, OCRE, 1.4f);

        f.texte(SERIF_GRAS, 22, BLANC, M + 50, H - 44, "Centre de Soutien");
        f.texte(SANS, 7, OCRE, M + 51, H - 60, "L'ATELIER DE L'APPRENTISSAGE");

        f.droite(SERIF_GRAS, 24, BLANC, L - M, H - 42, aDesPaiements ? "REÇU" : "FACTURE");
        f.droite(SANS_GRAS, 10, VERT_CLAIR, L - M, H - 58, "N° " + facture.getNumero());
        f.droite(SANS, 9, VERT_CLAIR, L - M, H - 72,
                "Émise le " + facture.getDateEmission().format(DATE));

        f.y = H - hauteur - 26;
    }

    private static void cartes(Feuille f, Facture facture, Parent payeur) throws IOException {

        float largeur = (CONTENU - 12) / 2;
        float hauteur = 58;
        f.assurer(hauteur + 20);

        float bas = f.y - hauteur;

        carte(f, M, bas, largeur, hauteur, "ÉLÈVE",
                facture.getEleveNom(), "Facture " + facture.getNumero());

        String nomPayeur = payeur == null ? "Non renseigné" : payeur.getNom();
        String tel = payeur == null || payeur.getTelephone() == null
                || payeur.getTelephone().isBlank() ? "" : "Tél. " + payeur.getTelephone();
        carte(f, M + largeur + 12, bas, largeur, hauteur, "PAYEUR", nomPayeur, tel);

        f.y = bas - 24;
    }

    private static void carte(Feuille f, float x, float bas, float largeur, float hauteur,
                              String etiquette, String titre, String sousTitre)
            throws IOException {
        f.rect(x, bas, largeur, hauteur, BEIGE);
        f.bordure(x, bas, largeur, hauteur, LIGNE, 0.8f);
        f.texte(SANS_GRAS, 7, BRUN, x + 12, bas + hauteur - 16, etiquette);
        f.texte(SERIF_GRAS, 13, VERT, x + 12, bas + hauteur - 34,
                tronquer(SERIF_GRAS, 13, titre, largeur - 24));
        if (!sousTitre.isEmpty()) {
            f.texte(SANS, 9, GRIS, x + 12, bas + hauteur - 48,
                    tronquer(SANS, 9, sousTitre, largeur - 24));
        }
    }

    private static void tableauLignes(Feuille f, Facture facture) throws IOException {

        f.assurer(70);
        f.texte(SERIF_GRAS, 13, VERT, M, f.y, "Détail de la facture");
        badgeStatut(f, facture.getStatut(), L - M, f.y);
        f.y -= 12;

        enteteTableau(f, "DESCRIPTION", null, "MONTANT");

        int i = 0;
        for (FactureLigne ligne : facture.getLignes()) {
            f.assurer(18);
            if (i % 2 == 1) {
                f.rect(M, f.y - 18, CONTENU, 18, ZEBRE);
            }
            f.texte(SANS, 9, TEXTE, M + 8, f.y - 12,
                    tronquer(SANS, 9, ligne.getLibelle(), CONTENU - 130));
            f.droite(SANS, 9, TEXTE, L - M - 8, f.y - 12, montant(ligne.getPrixUnitaire()));
            f.ligne(M, L - M, f.y - 18, LIGNE, 0.5f);
            f.y -= 18;
            i++;
        }
        f.y -= 14;
    }

    private static void totaux(Feuille f, Facture facture) throws IOException {

        boolean remise = facture.getRemise().signum() > 0;
        f.assurer((remise ? 3 : 1) * 18 + 20);

        float x = L - M - LARGEUR_TOTAUX;

        if (remise) {
            ligneTotal(f, x, "Sous-total", montant(facture.getMontantBrut()), SANS, TEXTE);

            String motif = facture.getMotifRemise() == null ? "" : facture.getMotifRemise();
            if (!motif.isBlank()) {
                f.texte(SANS_ITALIQUE, 8, GRIS, M, f.y - 12,
                        tronquer(SANS_ITALIQUE, 8, "Remise accordée : " + motif,
                                CONTENU - LARGEUR_TOTAUX - 20));
            }
            ligneTotal(f, x, "Remise", "- " + montant(facture.getRemise()), SANS, ROUGE);
        }

        f.ligne(x, L - M, f.y, VERT, 1f);
        ligneTotal(f, x, "Total à payer", montant(facture.getMontantTotal()), SANS_GRAS, VERT);
        f.y -= 16;
    }

    private static void ligneTotal(Feuille f, float x, String libelle, String valeur,
                                   PDType1Font police, Color couleur) throws IOException {
        f.texte(police, 10, couleur, x + 8, f.y - 13, libelle);
        f.droite(police, 10, couleur, L - M - 8, f.y - 13, valeur);
        f.y -= 18;
    }

    private static void tableauPaiements(Feuille f, List<Paiement> paiements)
            throws IOException {

        f.assurer(70);
        f.texte(SERIF_GRAS, 13, VERT, M, f.y, "Paiements reçus");
        f.y -= 12;

        enteteTableau(f, "DATE", "MODE", "MONTANT");

        int i = 0;
        for (Paiement p : paiements) {
            f.assurer(18);
            if (i % 2 == 1) {
                f.rect(M, f.y - 18, CONTENU, 18, ZEBRE);
            }
            f.texte(SANS, 9, TEXTE, M + 8, f.y - 12, p.getDatePaiement().format(DATE));
            f.texte(SANS, 9, TEXTE, M + 130, f.y - 12, p.getMode().getLabel());
            f.droite(SANS, 9, TEXTE, L - M - 8, f.y - 12, montant(p.getMontant()));
            f.ligne(M, L - M, f.y - 18, LIGNE, 0.5f);
            f.y -= 18;
            i++;
        }
        f.y -= 14;
    }

    private static void resume(Feuille f, Facture facture) throws IOException {

        f.assurer(18 + 32 + 20);
        float x = L - M - LARGEUR_TOTAUX;

        ligneTotal(f, x, "Total payé", montant(facture.getMontantPaye()), SANS, TEXTE);

        boolean solde = facture.getSolde().signum() <= 0;
        Color fond = solde ? VERT_CLAIR : VERT;
        Color texte = solde ? VERT : BLANC;

        f.rect(x, f.y - 30, LARGEUR_TOTAUX, 30, fond);
        f.texte(SANS_GRAS, 11, texte, x + 10, f.y - 19, "Solde restant");
        f.droite(SANS_GRAS, 12, texte, L - M - 10, f.y - 19, montant(facture.getSolde()));
        f.y -= 46;
    }

    private static void signature(Feuille f) throws IOException {

        f.assurer(70);
        f.texte(SANS, 8, GRIS, M, f.y - 10, "Montants exprimés en dirhams marocains (MAD).");

        f.droite(SANS, 8, GRIS, L - M, f.y - 10, "Cachet et signature du centre");
        f.ligne(L - M - 170, L - M, f.y - 56, LIGNE, 0.8f);
        f.y -= 64;
    }

    // ==================================================================
    // Éléments réutilisables
    // ==================================================================

    /** En-tête de tableau : colonne 1 à gauche, colonne 2 optionnelle, dernière à droite. */
    private static void enteteTableau(Feuille f, String c1, String c2, String c3)
            throws IOException {
        f.assurer(38);
        f.rect(M, f.y - 20, CONTENU, 20, BEIGE);
        f.bordure(M, f.y - 20, CONTENU, 20, LIGNE, 0.8f);
        f.texte(SANS_GRAS, 8, VERT, M + 8, f.y - 13, c1);
        if (c2 != null) {
            f.texte(SANS_GRAS, 8, VERT, M + 130, f.y - 13, c2);
        }
        f.droite(SANS_GRAS, 8, VERT, L - M - 8, f.y - 13, c3);
        f.y -= 20;
    }

    /** Pastille de statut, mêmes couleurs que l'écran Finance. */
    private static void badgeStatut(Feuille f, StatutFacture statut, float xDroit, float y)
            throws IOException {

        Color fond;
        Color texte;
        switch (statut) {
            case PAYEE -> { fond = VERT_CLAIR; texte = VERT; }
            case PARTIELLE -> { fond = new Color(0xF3, 0xE3, 0xC8); texte = new Color(0x8A, 0x63, 0x35); }
            case ANNULEE -> { fond = new Color(0xE8, 0xE4, 0xD8); texte = GRIS; }
            default -> { fond = new Color(0xF8, 0xE8, 0xE5); texte = ROUGE; }
        }

        String libelle = statut.getLabel().toUpperCase();
        float largeur = largeur(SANS_GRAS, 8, libelle) + 18;
        f.rect(xDroit - largeur, y - 4, largeur, 16, fond);
        f.texte(SANS_GRAS, 8, texte, xDroit - largeur + 9, y + 1, libelle);
    }

    private static float largeur(PDType1Font police, float taille, String texte)
            throws IOException {
        return police.getStringWidth(nettoyer(texte)) / 1000f * taille;
    }

    private static String tronquer(PDType1Font police, float taille, String texte, float max)
            throws IOException {
        String s = nettoyer(texte == null ? "" : texte);
        if (largeur(police, taille, s) <= max) {
            return s;
        }
        while (s.length() > 1 && largeur(police, taille, s + "...") > max) {
            s = s.substring(0, s.length() - 1);
        }
        return s + "...";
    }

    /** Les polices standard n'acceptent que le Latin-1 : on remplace le reste. */
    private static String nettoyer(String texte) {
        StringBuilder sb = new StringBuilder();
        for (char c : texte.toCharArray()) {
            if (c == '\u2019' || c == '\u2018') {
                sb.append('\'');
            } else if (c == '\u2013' || c == '\u2014') {
                sb.append('-');
            } else if (c == '\u00AB' || c == '\u00BB' || c == '\u201C' || c == '\u201D') {
                sb.append('"');
            } else {
                sb.append(c >= 32 && c <= 255 ? c : '?');
            }
        }
        return sb.toString();
    }

    private static String montant(BigDecimal valeur) {
        return valeur.setScale(2, RoundingMode.HALF_UP).toPlainString() + " MAD";
    }

    // ==================================================================
    // Gestion des pages et primitives de dessin
    // ==================================================================

    private static final class Feuille {

        private final PDDocument document;
        private final String reference;
        private PDPageContentStream cs;
        private int numero = 0;
        float y;

        Feuille(PDDocument document, String reference) throws IOException {
            this.document = document;
            this.reference = reference;
            nouvellePage();
        }

        void nouvellePage() throws IOException {
            if (cs != null) {
                cs.close();
            }
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);
            cs = new PDPageContentStream(document, page);
            numero++;

            // Pied de page
            ligne(M, L - M, 52, LIGNE, 0.8f);
            texte(SANS, 8, GRIS, M, 38, "Centre de Soutien  ·  Document généré automatiquement");
            droite(SANS, 8, GRIS, L - M, 38, "Page " + numero);

            y = H - M;
            if (numero > 1) {
                texte(SERIF_GRAS, 13, VERT, M, y, "Centre de Soutien");
                droite(SANS, 9, GRIS, L - M, y, "Facture " + reference + " (suite)");
                ligne(M, L - M, y - 8, LIGNE, 0.8f);
                y -= 30;
            }
        }

        /** Passe à une nouvelle page s'il ne reste pas assez de place. */
        void assurer(float hauteur) throws IOException {
            if (y - hauteur < BAS) {
                nouvellePage();
            }
        }

        void fermer() throws IOException {
            if (cs != null) {
                cs.close();
                cs = null;
            }
        }

        void texte(PDType1Font police, float taille, Color couleur, float x, float yy,
                   String texte) throws IOException {
            cs.beginText();
            cs.setFont(police, taille);
            cs.setNonStrokingColor(couleur);
            cs.newLineAtOffset(x, yy);
            cs.showText(nettoyer(texte));
            cs.endText();
        }

        void droite(PDType1Font police, float taille, Color couleur, float xDroit, float yy,
                    String texte) throws IOException {
            texte(police, taille, couleur, xDroit - largeur(police, taille, texte), yy, texte);
        }

        void rect(float x, float yy, float largeur, float hauteur, Color couleur)
                throws IOException {
            cs.setNonStrokingColor(couleur);
            cs.addRect(x, yy, largeur, hauteur);
            cs.fill();
        }

        void bordure(float x, float yy, float largeur, float hauteur, Color couleur,
                     float epaisseur) throws IOException {
            cs.setStrokingColor(couleur);
            cs.setLineWidth(epaisseur);
            cs.addRect(x, yy, largeur, hauteur);
            cs.stroke();
        }

        void ligne(float x1, float x2, float yy, Color couleur, float epaisseur)
                throws IOException {
            cs.setStrokingColor(couleur);
            cs.setLineWidth(epaisseur);
            cs.moveTo(x1, yy);
            cs.lineTo(x2, yy);
            cs.stroke();
        }

        void cercle(float cx, float cy, float r, Color couleur, float epaisseur)
                throws IOException {
            float k = 0.5523f * r;
            cs.setStrokingColor(couleur);
            cs.setLineWidth(epaisseur);
            cs.moveTo(cx + r, cy);
            cs.curveTo(cx + r, cy + k, cx + k, cy + r, cx, cy + r);
            cs.curveTo(cx - k, cy + r, cx - r, cy + k, cx - r, cy);
            cs.curveTo(cx - r, cy - k, cx - k, cy - r, cx, cy - r);
            cs.curveTo(cx + k, cy - r, cx + r, cy - k, cx + r, cy);
            cs.closePath();
            cs.stroke();
        }

        void asterisque(float cx, float cy, float rayon, Color couleur, float epaisseur)
                throws IOException {
            cs.setStrokingColor(couleur);
            cs.setLineWidth(epaisseur);
            for (int i = 0; i < 3; i++) {
                double angle = Math.toRadians(90 + i * 60);
                float dx = (float) (Math.cos(angle) * rayon);
                float dy = (float) (Math.sin(angle) * rayon);
                cs.moveTo(cx - dx, cy - dy);
                cs.lineTo(cx + dx, cy + dy);
                cs.stroke();
            }
        }
    }
}