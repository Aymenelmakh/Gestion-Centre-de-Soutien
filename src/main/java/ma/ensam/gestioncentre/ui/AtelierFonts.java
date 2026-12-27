package ma.ensam.gestioncentre.ui;

import javafx.scene.text.Font;
import java.io.IOException;
import java.io.UncheckedIOException;

public final class AtelierFonts {
    private AtelierFonts() {}
    static {
        for (String face : new String[]{"WorkSans-Regular", "WorkSans-Bold", "Fraunces-Regular",
                "Fraunces-Bold", "FrauncesDisplay-Regular"}) {
            try (var input = AtelierFonts.class.getResourceAsStream("/fonts/" + face + ".ttf")) {
                Font.loadFont(input, 12);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
    }
    /** Class initialization registers the bundled faces once per application. */
    public static void load() {}
}
