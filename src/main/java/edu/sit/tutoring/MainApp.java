package edu.sit.tutoring;

import edu.sit.tutoring.data.DataManager;
import edu.sit.tutoring.ui.SceneNavigator;
import edu.sit.tutoring.ui.SessionContext;
import javafx.application.Application;
import javafx.stage.Stage;

/** JavaFX entry point: load data, then show the login screen. */
public class MainApp extends Application {

    private final SessionContext session = new SessionContext();

    @Override
    public void start(Stage stage) {
        stage.setMinWidth(1024);
        stage.setMinHeight(720);

        DataManager manager = DataManager.getInstance();
        int skippedRows = manager.loadAll();
        manager.seedIfEmpty();
        manager.ensureAdministrator();

        new SceneNavigator(stage, session).goTo(SceneNavigator.LOGIN, SceneNavigator.APP_TITLE);
        if (skippedRows > 0) {
            session.noteSkippedRows(skippedRows);
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
