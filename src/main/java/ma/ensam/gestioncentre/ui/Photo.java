package ma.ensam.gestioncentre.ui;

import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Region;
import javafx.scene.shape.Ellipse;

/** Cropped photographic window. Only decode the pixels needed at desktop scale. */
public final class Photo extends Region {
    private final ImageView view = new ImageView();
    private final Ellipse frame = new Ellipse();
    private String source;

    public Photo() {
        setMinSize(0, 0);
        setMouseTransparent(true);
        view.setManaged(false);
        view.setPreserveRatio(true);
        setClip(frame);
        getChildren().add(view);
    }

    public void setSource(String source) {
        this.source = source;
        int size = source.equals("img") ? 1200 : 760;
        view.setImage(new Image(getClass().getResource("/assets/images/" + source + ".png").toExternalForm(),
                size, size, true, true, true));
        view.getImage().progressProperty().addListener(o -> requestLayout());
    }
    public String getSource() { return source; }

    @Override protected void layoutChildren() {
        double w = getWidth(), h = getHeight(), side = Math.max(w, h);
        view.setFitWidth(side);
        view.relocate((w - side) / 2, (h - side) / 2);
        boolean login = "img".equals(source);
        frame.setCenterX(login ? 0 : w);
        frame.setCenterY(login ? h * .32 : h);
        frame.setRadiusX(w);
        frame.setRadiusY(login ? 1.25 * h : h);
    }
}
