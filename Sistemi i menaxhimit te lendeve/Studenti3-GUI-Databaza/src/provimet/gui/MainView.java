package provimet.gui;

import java.util.List;

import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.util.Duration;

import provimet.net.ServerConnection;

/** Faqja pas kyçjes: header-i i përbashkët dhe pamja sipas rolit. Të drejtat i kontrollon gjithmonë serveri. */
class MainView extends BorderPane {

    private final ServerView view;

    MainView(ServerConnection connection, User user, Layers layers, Runnable onLogout) {
        view = user.admin() ? new AdminView(connection, layers) : new StudentView(connection, layers);
        HBox header = Widgets.header(user.fullName(),
                user.admin() ? "Administratë" : "Student ID: " + user.username());
        header.getChildren().addAll(view.headerTools());
        header.getChildren().addAll(
                Widgets.button("Ndrysho fjalëkalimin", "on-header", this::changePassword),
                Widgets.button("Çkyçu", "on-header", Icons.LOGOUT, onLogout));
        setTop(header);
        setCenter(view);

        // Kur vijnë shumë njoftime njëherësh (30 regjistrime), pauza i bashkon në një rifreskim.
        PauseTransition pause = new PauseTransition(Duration.millis(300));
        boolean[] waiting = {false}; // Lexohet dhe shkruhet vetëm në JavaFX Application Thread.
        pause.setOnFinished(e -> {
            waiting[0] = false;
            view.refresh();
        });
        // Njoftimet vijnë nga thread-i i rrjetit, prandaj kalojnë në JavaFX Application Thread.
        connection.onEvent(code -> Platform.runLater(() -> {
            if (!waiting[0]) {
                waiting[0] = true;
                pause.playFromStart();
            }
        }));
        view.refresh();
    }

    private void changePassword() {
        Field current = Field.currentPassword("Fjalëkalimi aktual");
        Field next = Field.newPassword("Fjalëkalimi i ri");
        Field repeated = Field.password("Përsërite fjalëkalimin e ri",
                text -> text.equals(next.value()) ? null : "Fjalëkalimet nuk përputhen");
        FormDialog form = new FormDialog("Ndrysho fjalëkalimin", "Fjalëkalimi i ri duhet të ketë të paktën 8 shenja.",
                "Ruaj fjalëkalimin", 1, List.of(current, next, repeated));
        view.showForm(form, () -> new FormDialog.Request("CHANGE_PASSWORD", current.value(), next.value()));
    }
}
