package pos;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import pos.database.DatabaseManager;

import java.io.IOException;

/**
 * JavaFX App
 */
public class App extends Application {

    private static Scene scene;

    @Override
    public void start(Stage stage) throws IOException {
        DatabaseManager.initialize();
        scene = new Scene(loadFXML("primary"), 1180, 720);
        scene.getStylesheets().add(App.class.getResource("/pos/styles.css").toExternalForm());
        stage.setTitle("demo - POS");
        stage.setScene(scene);
        stage.show();
    }

    static void setRoot(String fxml) throws IOException {
        scene.setRoot(loadFXML(fxml));
    }

    static void showTicketPreview(long saleId) throws IOException {
        FXMLLoader loader = new FXMLLoader(App.class.getResource("ticket-preview.fxml"));
        Parent root = loader.load();
        TicketPreviewController controller = loader.getController();
        controller.loadTicket(saleId);
        scene.setRoot(root);
    }

    private static Parent loadFXML(String fxml) throws IOException {
        FXMLLoader fxmlLoader = new FXMLLoader(App.class.getResource(fxml + ".fxml"));
        return fxmlLoader.load();
    }

    public static void main(String[] args) {
        launch();
    }

}