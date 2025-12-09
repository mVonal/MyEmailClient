package emailclient.app;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class EmailClientApp extends Application {

    @Override
    public void start(Stage stage) throws Exception {
        // Load the FXML file (The Design)
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/emailclient/app/EmailClientView.fxml"));
        Parent root = loader.load();

        Scene scene = new Scene(root);
        
        stage.setTitle("MyEmailClient");
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}