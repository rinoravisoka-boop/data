package provimet.gui;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

import javafx.scene.Node;
import javafx.scene.layout.BorderPane;

import provimet.net.Response;
import provimet.net.ServerConnection;

/** Bazë për pamjen e studentit dhe të administratës: leximet, veprimet dhe rifreskimi. */
abstract class ServerView extends BorderPane {

    protected final ServerConnection connection;
    protected final Layers layers;
    private final Map<String, Integer> latest = new HashMap<>();

    ServerView(ServerConnection connection, Layers layers) {
        this.connection = connection;
        this.layers = layers;
    }

    /** Thirret në fillim dhe sa herë serveri njofton për një ndryshim. */
    abstract void refresh();

    /** Elementet që kjo pamje i shton në header. */
    Node[] headerTools() {
        return new Node[0];
    }

    private boolean isVisibleNow() {
        return getParent() != null && layers.isShowing(getParent());
    }

    /**
     * Lexim në prapavijë. Kërkesat shkojnë paralelisht dhe përgjigjet mund të vijnë jashtë radhe,
     * prandaj për çdo komandë merret parasysh vetëm kërkesa e fundit.
     */
    protected void load(Consumer<Response> onOk, String command, Object... args) {
        int number = latest.merge(command, 1, Integer::sum);
        Background.run(() -> connection.call(command, args), response -> {
            if (number != latest.get(command) || !isVisibleNow()) {
                return;
            }
            if (response.isOk()) {
                onOk.accept(response);
            } else {
                layers.showStatus(response.code(), response.message());
            }
        }, error -> { }); // Shkëputjen e trajton ClientApp.
    }

    /** Veprim: rezultati i shfaqet gjithmonë përdoruesit. {@code onDone} thirret edhe kur dështon. */
    protected void perform(Runnable onDone, String command, Object... args) {
        Background.run(() -> connection.call(command, args), response -> {
            onDone.run();
            if (!isVisibleNow()) {
                return;
            }
            refresh();
            if (response.isOk()) {
                layers.showToast(response.message());
            } else {
                layers.showStatus(response.code(), response.message());
            }
        }, error -> {
            onDone.run();
            if (isVisibleNow()) {
                layers.showStatus(StatusInfo.NO_REPLY, error);
            }
        });
    }

    /** Formular që dërgon një komandë; pas suksesit rifreskohet pamja. */
    protected void showForm(FormDialog form, java.util.function.Supplier<FormDialog.Request> request) {
        form.onSubmit(connection, request, response -> {
            if (isVisibleNow()) {
                refresh();
                layers.showToast(response.message());
            }
        });
        layers.show(form);
    }
}
