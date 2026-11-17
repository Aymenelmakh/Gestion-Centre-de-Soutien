package ma.ensam.gestioncentre;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import ma.ensam.gestioncentre.dao.UserDAO;

import java.io.IOException;
import java.sql.SQLException;

public class Main extends Application {

    @Override
    public void start(Stage stage) throws IOException {

        try {
            UserDAO userDAO = new UserDAO();

            String initialScreen;

            if (userDAO.adminExists()) {
                initialScreen = "/fxml/login.fxml";
            } else {
                initialScreen = "/fxml/admin-setup.fxml";
            }

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(initialScreen)
            );

            Scene scene = new Scene(loader.load());

            stage.setTitle("Gestion Centre de Soutien");
            stage.setScene(scene);
            stage.setMinWidth(1000);
            stage.setMinHeight(650);
            stage.show();

        } catch (SQLException e) {
            throw new IOException(
                    "Unable to check administrator configuration.",
                    e
            );
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}