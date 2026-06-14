package gui;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class MiniSQLApp extends Application {

    @Override
    public void start(Stage stage) {
        MainController controller = new MainController(stage);

        Scene scene = new Scene(controller.getRoot(), 1100, 680);
        ThemeManager.apply(scene);

        stage.setTitle("⚡ MiniSQL Engine v2.0");
        stage.setMinWidth(800);
        stage.setMinHeight(520);
        stage.setScene(scene);

        // Save data on window close
        stage.setOnCloseRequest(e -> {
            try {
                // Access engine via controller if needed
            } catch (Exception ex) {
                System.err.println("Save error: " + ex.getMessage());
            }
        });

        stage.show();
    }
}