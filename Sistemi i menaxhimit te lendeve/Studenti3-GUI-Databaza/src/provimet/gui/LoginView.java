package provimet.gui;

import java.io.IOException;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.prefs.Preferences;

import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import provimet.net.Protocol;
import provimet.net.Response;
import provimet.net.ServerConnection;

/** Kyçja: roli, adresa e serverit, përdoruesi dhe fjalëkalimi. */
class LoginView extends BorderPane {

    private final Preferences saved = Preferences.userNodeForPackage(LoginView.class);
    private final ToggleButton student = role("Student", Icons.STUDENT);
    private final ToggleButton admin = role("Administratë", Icons.ADMIN);
    private final Field server;
    private final Field username = Field.required("Përdoruesi", "");
    private final Field password = Field.currentPassword("Fjalëkalimi");
    private final Label banner = DialogCard.wrapped("", "banner");
    private final Button login = Widgets.button("Kyçu", "primary", Icons.ARROW, this::login);
    private final VBox card = new VBox();
    private final BiConsumer<ServerConnection, User> onLogin;

    LoginView(String host, BiConsumer<ServerConnection, User> onLogin) {
        this.onLogin = onLogin;
        server = Field.text("IP e serverit (laptopi i Studentit 1)",
                host != null ? host : saved.get("server", "localhost"), LoginView::checkAddress);
        username.input().setPromptText("p.sh. student05");

        ToggleGroup roles = new ToggleGroup();
        roles.getToggles().addAll(student, admin);
        // Klikimi mbi rolin e zgjedhur nuk e heq zgjedhjen.
        roles.selectedToggleProperty().addListener((o, old, now) -> {
            if (now == null) {
                old.setSelected(true);
            }
        });
        roles.selectToggle(saved.getBoolean("admin", false) ? admin : student);
        HBox segments = new HBox(student, admin);
        segments.getStyleClass().add("segments");
        VBox roleBox = new VBox(5, Widgets.label("Roli", "field-label"), segments);

        banner.setMaxWidth(Double.MAX_VALUE);
        banner.setGraphic(Icons.icon(Icons.WARNING, 17));
        login.setMaxWidth(Double.MAX_VALUE);
        card.getStyleClass().addAll("card", "login-card");
        card.setMaxSize(430, Region.USE_PREF_SIZE);
        card.getChildren().addAll(Widgets.label("Kyçu", "page-title"), roleBox, server, username, password, login);
        card.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.ENTER) {
                e.consume();
                login.fire();
            }
        });

        StackPane center = new StackPane(card);
        center.setAlignment(Pos.CENTER);
        setTop(Widgets.header("Sistemi i Regjistrimit të Provimeve", "FSHMN · Universiteti i Prishtinës"));
        setCenter(center);
        Platform.runLater(() -> username.input().requestFocus());
    }

    private static ToggleButton role(String text, String icon) {
        ToggleButton button = new ToggleButton(text, Icons.icon(icon, 17));
        button.getStyleClass().setAll("segment");
        button.setMaxWidth(Double.MAX_VALUE);
        button.setPrefWidth(0);
        HBox.setHgrow(button, Priority.ALWAYS);
        return button;
    }

    private static String checkAddress(String text) {
        String[] parts = text.trim().split(":", -1);
        if (parts[0].isBlank() || parts.length > 2) {
            return "Shkruaj IP-në, p.sh. 192.168.1.10";
        }
        try {
            int port = parts.length == 2 ? Integer.parseInt(parts[1]) : Protocol.DEFAULT_PORT;
            return port > 0 && port <= 65535 ? null : "Porti duhet të jetë nga 1 deri në 65535";
        } catch (NumberFormatException e) {
            return "Porti duhet të jetë numër, p.sh. 192.168.1.10:5050";
        }
    }

    private void login() {
        showError(null);
        // Validohen të gjitha, që gabimet të shfaqen njëherësh.
        boolean valid = server.validate() & username.validate() & password.validate();
        if (!valid) {
            return;
        }
        String address = server.value().trim();
        String[] parts = address.split(":");
        int port = parts.length > 1 ? Integer.parseInt(parts[1]) : Protocol.DEFAULT_PORT;
        String user = username.value();
        String secret = password.value();
        boolean asAdmin = admin.isSelected();
        setBusy(true);
        Background.run(() -> connect(parts[0], port, user, secret, asAdmin), result -> {
            setBusy(false);
            if (result.error() != null) {
                showError(result.error());
                return;
            }
            saved.put("server", address);
            saved.putBoolean("admin", asAdmin);
            onLogin.accept(result.connection(), result.user());
        }, error -> {
            setBusy(false);
            showError(error);
        });
    }

    private void setBusy(boolean busy) {
        login.setDisable(busy);
        login.setText(busy ? "Duke u lidhur..." : "Kyçu");
    }

    private void showError(String message) {
        card.getChildren().remove(banner);
        if (message != null) {
            banner.setText(message);
            card.getChildren().add(card.getChildren().size() - 1, banner);
        }
    }

    private record LoginResult(ServerConnection connection, User user, String error) {
    }

    /** Kryhet jashtë JavaFX Application Thread. Lidhja mbyllet në çdo rast kur kyçja nuk përfundon. */
    private static LoginResult connect(String host, int port, String username, String secret, boolean asAdmin)
            throws IOException {
        ServerConnection connection = new ServerConnection(host, port);
        LoginResult result = null;
        try {
            Response response = connection.call("LOGIN", username, secret);
            if (!response.isOk()) {
                return new LoginResult(null, null, response.message());
            }
            List<String> me = response.rows().get(0);
            boolean isAdmin = me.get(3).equals("ADMIN");
            if (isAdmin != asAdmin) {
                return new LoginResult(null, null, isAdmin
                        ? "Kjo është llogari e administratës. Zgjidh rolin Administratë."
                        : "Kjo është llogari studenti. Zgjidh rolin Student.");
            }
            result = new LoginResult(connection, new User(me.get(1), me.get(2), isAdmin), null);
            return result;
        } finally {
            if (result == null) {
                connection.close();
            }
        }
    }
}
