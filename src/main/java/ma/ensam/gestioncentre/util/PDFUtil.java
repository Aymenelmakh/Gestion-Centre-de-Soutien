package ma.ensam.gestioncentre.util;

import ma.ensam.gestioncentre.model.Facture;
import ma.ensam.gestioncentre.model.FactureLigne;
import ma.ensam.gestioncentre.model.Paiement;
import ma.ensam.gestioncentre.model.Parent;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.List;

public final class PDFUtil {

    private static final String CENTRE = "Centre de Soutien";
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private static final PDType1Font NORMAL =
            new PDType1Font(Standard14Fonts.FontName.HELVETICA);
    private static final PDType1Font BOLD =
            new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);

    private PDFUtil() {}

    /** Reçu / situation de facture : lignes, paiements reçus et solde restant. */
    public static void genererRecu(Facture facture, List<Paiement> paiements,
                                   Parent payeur, File sortie) throws IOException {

        try (PDDocument document = new PDDocument()) {

            PDPage page = new PDPage();
            document.addPage(page);

            try (PDPageContentStream cs = new PDPageContentStream(document, page)) {

                float y = 780;

                y = ligne(cs, BOLD, 20, 50, y, CENTRE) - 6;
                y = ligne(cs, NORMAL, 10, 50, y, "Reçu de paiement") - 20;

                y = ligne(cs, BOLD, 12, 50, y, "Facture " + facture.getNumero());
                y = ligne(cs, NORMAL, 11, 50, y,
                        "Date d'émission : " + facture.getDateEmission().format(DATE));
                y = ligne(cs, NORMAL, 11, 50, y, "Élève : " + facture.getEleveNom());
                y = ligne(cs, NORMAL, 11, 50, y,
                        "Payeur : " + (payeur == null ? "non renseigné"
                                : payeur.getNom() + " (" + valeur(payeur.getTelephone()) + ")"));
                y -= 15;

                y = ligne(cs, BOLD, 12, 50, y, "Détail de la facture");
                for (FactureLigne l : facture.getLignes()) {
                    y = ligne(cs, NORMAL, 11, 60, y, l.getLibelle());
                    ligne(cs, NORMAL, 11, 450, y + 14, montant(l.getPrixUnitaire()));
                }
                y = ligne(cs, BOLD, 11, 60, y, "Total");
                ligne(cs, BOLD, 11, 450, y + 14, montant(facture.getMontantTotal()));
                y -= 15;

                y = ligne(cs, BOLD, 12, 50, y, "Paiements reçus");
                if (paiements.isEmpty()) {
                    y = ligne(cs, NORMAL, 11, 60, y, "Aucun paiement.");
                }
                for (Paiement p : paiements) {
                    y = ligne(cs, NORMAL, 11, 60, y,
                            p.getDatePaiement().format(DATE) + "  -  " + p.getMode().getLabel());
                    ligne(cs, NORMAL, 11, 450, y + 14, montant(p.getMontant()));
                }
                y -= 10;

                y = ligne(cs, BOLD, 11, 60, y, "Total payé");
                ligne(cs, BOLD, 11, 450, y + 14, montant(facture.getMontantPaye()));
                y = ligne(cs, BOLD, 12, 60, y, "Solde restant");
                ligne(cs, BOLD, 12, 450, y + 14, montant(facture.getSolde()));
                y -= 10;

                ligne(cs, NORMAL, 9, 50, 50,
                        "Statut : " + facture.getStatut().getLabel() + "  -  Document généré automatiquement");
            }

            document.save(sortie);
        }
    }

    /** Écrit une ligne et retourne la nouvelle position verticale. */
    private static float ligne(PDPageContentStream cs, PDType1Font font, float taille,
                               float x, float y, String texte) throws IOException {
        cs.beginText();
        cs.setFont(font, taille);
        cs.newLineAtOffset(x, y);
        cs.showText(nettoyer(texte));
        cs.endText();
        return y - (taille + 4);
    }

    /** Les polices standard n'acceptent que le Latin-1 : on remplace le reste. */
    private static String nettoyer(String texte) {
        StringBuilder sb = new StringBuilder();
        for (char c : texte.toCharArray()) {
            sb.append(c <= 255 && c >= 32 ? c : '?');
        }
        return sb.toString();
    }

    private static String montant(BigDecimal valeur) {
        return valeur.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString() + " MAD";
    }

    private static String valeur(String s) {
        return s == null || s.isBlank() ? "-" : s;
    }
}
