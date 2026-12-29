package ma.ensam.gestioncentre;

import javafx.application.Application;
import ma.ensam.gestioncentre.ui.AtelierFonts;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import ma.ensam.gestioncentre.dao.UserDAO;

import java.io.IOException;
import java.sql.SQLException;

public class Main extends Application {

    private String initialScreen;

    // Application.init runs on the launcher thread, before FX scene construction.
    @Override public void init() throws SQLException {
        initialScreen = new UserDAO().adminExists() ? "/fxml/login.fxml" : "/fxml/admin-setup.fxml";
    }

    @Override public void start(Stage stage) throws IOException {
        AtelierFonts.load();
        FXMLLoader loader = new FXMLLoader(getClass().getResource(initialScreen));
        stage.setTitle("Gestion Centre de Soutien");
        stage.setScene(new Scene(loader.load()));
        stage.setMinWidth(1000);
        stage.setMinHeight(650);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
