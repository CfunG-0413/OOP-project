package edu.sit.tutoring;

import edu.sit.tutoring.data.DataManager;
import edu.sit.tutoring.ui.SceneNavigator;
import edu.sit.tutoring.ui.SessionContext;
import javafx.application.Application;
import javafx.stage.Stage;

/**
 * JavaFX entry point. It owns the window and nothing else: every screen is loaded
 * through {@link SceneNavigator}, which is the only class allowed to touch FXML.
 */
public class MainApp extends Application {

    /**
     * Owned here, so it lasts exactly as long as the window. Logging out clears this one
     * instance; there is no other copy of "who is signed in" for the guard to be fooled by.
     */
    private final SessionContext session = new SessionContext();

    private edu.sit.tutoring.data.StoreLock storeLock;

    @Override
    public void start(Stage stage) {
        stage.setMinWidth(900);
        stage.setMinHeight(580);
        DataManager manager = DataManager.getInstance();
        try {
            storeLock = edu.sit.tutoring.data.StoreLock.acquire(manager.getPaths());
            manager.getPaths().installSampleCatalog();
            int skipped = manager.loadAll();
            if (skipped > 0) {
                new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.WARNING,
                        "Skipped " + skipped + " unreadable CSV rows. Check data/ and its backups.").showAndWait();
            }
        } catch (java.io.IOException | RuntimeException failure) {
            new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.ERROR,
                    failure.getMessage()).showAndWait();
            javafx.application.Platform.exit();
            return;
        }
        new SceneNavigator(stage, session).goTo(SceneNavigator.LOGIN, SceneNavigator.APP_TITLE);
    }

    @Override
    public void stop() throws java.io.IOException {
        if (storeLock != null) storeLock.close();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
