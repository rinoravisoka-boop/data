package provimet.gui;

import java.util.ArrayDeque;
import java.util.Deque;

import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;

/** Shtresat e dritares: faqja poshtë, dialogët mbi të, njoftimi i shkurtër në krye. */
class Layers extends StackPane {

    private record Open(StackPane scrim, DialogCard card, Node previousFocus) {
    }

    private final Deque<Open> dialogs = new ArrayDeque<>();
    private final Label toast = Widgets.label("", "toast");
    private final PauseTransition toastTime = new PauseTransition(Duration.seconds(3.5));
    private Node content;

    Layers() {
        toast.setGraphic(Icons.icon(Icons.CHECK_CIRCLE, 18));
        toast.setMouseTransparent(true);
        StackPane.setAlignment(toast, Pos.BOTTOM_CENTER);
        StackPane.setMargin(toast, new Insets(0, 0, 90, 0));
        toastTime.setOnFinished(e -> getChildren().remove(toast));
        // Sa kohë është hapur një dialog, tastiera nuk del në faqen poshtë tij.
        sceneProperty().addListener((o, old, scene) -> {
            if (scene != null) {
                scene.focusOwnerProperty().addListener((p, before, now) -> keepFocusInDialog(now));
            }
        });
    }

    void setContent(Node node) {
        dialogs.clear();
        toastTime.stop();
        content = node;
        getChildren().setAll(node);
    }

    /** Një përgjigje e vonuar nuk duhet të hapë dialog mbi një faqe tjetër. */
    boolean isShowing(Node node) {
        return node != null && content == node;
    }

    void show(DialogCard card) {
        StackPane scrim = new StackPane(card);
        scrim.getStyleClass().add("scrim");
        scrim.setPadding(new Insets(16));
        dialogs.push(new Open(scrim, card, getScene().getFocusOwner()));
        getChildren().add(scrim);
        card.onClose(() -> close(card));
        card.focusFirst();
    }

    private void close(DialogCard card) {
        Open closed = dialogs.stream().filter(open -> open.card() == card).findFirst().orElse(null);
        if (closed == null) {
            return;
        }
        dialogs.remove(closed);
        getChildren().remove(closed.scrim());
        if (closed.previousFocus() != null) {
            closed.previousFocus().requestFocus();
        }
    }

    private void keepFocusInDialog(Node focused) {
        Open top = dialogs.peek();
        if (top == null || focused == null) {
            return;
        }
        for (Node node = focused; node != null; node = node.getParent()) {
            if (node == top.scrim()) {
                return;
            }
        }
        Platform.runLater(top.card()::focusFirst);
    }

    void showToast(String text) {
        toast.setText(text);
        getChildren().remove(toast);
        getChildren().add(toast);
        toastTime.playFromStart();
    }

    void showStatus(String code, String message) {
        show(DialogCard.status(StatusInfo.of(code), message));
    }
}
