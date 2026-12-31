package provimet.gui;

import java.util.List;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.SnapshotParameters;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.stage.Screen;
import javafx.stage.Stage;

import provimet.net.ServerConnection;

/** Dritarja e vetme e klientit. Kalon mes kyçjes dhe pamjes kryesore; stili vjen vetëm nga theme.css. */
public class ClientApp extends Application {

    private static final double WIDTH = 1344;
    private static final double HEIGHT = 712;

    private final Layers layers = new Layers();
    private ServerConnection connection;

    @Override
    public void start(Stage stage) {
        List<String> args = getParameters().getRaw();
        for (String weight : List.of("Regular", "Medium", "SemiBold", "Bold")) {
            Font.loadFont(ClientApp.class.getResourceAsStream("fonts/Inter-" + weight + ".ttf"), 14);
        }
        stage.setTitle("Sistemi i Regjistrimit të Provimeve");
        stage.setScene(styled(new Scene(layers, WIDTH, HEIGHT)));
        stage.setMinWidth(1180);
        stage.setMinHeight(620);
        addIcon(stage);
        Rectangle2D screen = Screen.getPrimary().getVisualBounds();
        if (screen.getWidth() < WIDTH || screen.getHeight() < HEIGHT + 40) {
            stage.setMaximized(true); // Laptopët me ekran të vogël ose me shkallëzim 150%.
        }
        showLogin(args.isEmpty() ? null : args.get(0));
        stage.show();
    }

    private static Scene styled(Scene scene) {
        scene.getStylesheets().add(ClientApp.class.getResource("theme.css").toExternalForm());
        return scene;
    }

    private static void addIcon(Stage stage) {
        StackPane tile = new StackPane(Widgets.logo());
        tile.getStyleClass().add("app-icon");
        styled(new Scene(new StackPane(tile), 38, 38));
        SnapshotParameters transparent = new SnapshotParameters();
        transparent.setFill(Color.TRANSPARENT);
        stage.getIcons().add(tile.snapshot(transparent, null));
    }

    /** @param host adresa e serverit, ose null për të fundit e përdorur */
    private void showLogin(String host) {
        layers.setContent(new LoginView(host, this::showMain));
    }

    private void showMain(ServerConnection newConnection, User user) {
        connection = newConnection;
        MainView view = new MainView(newConnection, user, layers, () -> leave(null));
        layers.setContent(view);
        view.requestFocus(); // Pa këtë, butoni i parë i header-it do të dukej i zgjedhur.
        // Njoftimi vjen nga thread-i i rrjetit, prandaj kalon në JavaFX Application Thread.
        newConnection.onDisconnect(reason -> Platform.runLater(() -> {
            if (connection == newConnection) {
                leave(reason);
            }
        }));
    }

    private void leave(String disconnectReason) {
        connection.close();
        connection = null;
        showLogin(null);
        if (disconnectReason != null) {
            layers.showStatus(StatusInfo.DISCONNECTED, disconnectReason);
        }
    }

    @Override
    public void stop() {
        if (connection != null) {
            connection.close();
        }
    }
}
