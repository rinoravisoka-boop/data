package provimet.gui;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/** Dialog brenda dritares, me të njëjtin stil për gabime, pyetje dhe formularë. Esc e mbyll, Enter e pranon. */
class DialogCard extends VBox {

    private Runnable onClose = () -> { };
    private Button accept;
    private Node first;

    DialogCard(double width) {
        getStyleClass().add("dialog-card");
        setMinWidth(width);
        setMaxWidth(width);
        setMaxHeight(Region.USE_PREF_SIZE);
        addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.ESCAPE) {
                e.consume();
                close();
            } else if (e.getCode() == KeyCode.ENTER) {
                e.consume();
                (e.getTarget() instanceof Button focused ? focused : accept).fire();
            }
        });
    }

    static DialogCard status(StatusInfo info, String message) {
        DialogCard card = new DialogCard(430);
        card.addMessage(info.tone(), info.icon(), info.title(), message, info.advice());
        card.addButtons(Widgets.button("Në rregull", "primary", card::close),
                Widgets.label(info.code(), "code"), Widgets.spacer());
        return card;
    }

    static DialogCard confirm(String title, String question, String action, Runnable onYes) {
        DialogCard card = new DialogCard(430);
        card.addMessage("amber", Icons.WARNING, title, question, "");
        Button yes = Widgets.button(action, "danger", () -> {
            card.close();
            onYes.run();
        });
        card.addButtons(yes, Widgets.spacer(), Widgets.button("Anulo", "outline", card::close));
        return card;
    }

    private void addMessage(String tone, String icon, String title, String message, String advice) {
        StackPane circle = new StackPane(Icons.icon(icon, 23));
        circle.getStyleClass().addAll("status-icon", tone);
        VBox texts = new VBox(7, wrapped(title, "section-title"), wrapped(message, "body"));
        if (!advice.isEmpty()) {
            texts.getChildren().add(wrapped(advice, "muted"));
        }
        HBox.setHgrow(texts, Priority.ALWAYS);
        getChildren().add(new HBox(16, circle, texts));
    }

    static Label wrapped(String text, String style) {
        Label label = Widgets.label(text, style);
        label.setWrapText(true);
        label.setMinHeight(Region.USE_PREF_SIZE);
        return label;
    }

    /** Butoni kryesor vendoset i fundit, djathtas. */
    void addButtons(Button main, Node... before) {
        accept = main;
        if (first == null) {
            first = main;
        }
        HBox row = new HBox(10, before);
        row.getChildren().add(main);
        row.setAlignment(Pos.CENTER_LEFT);
        getChildren().add(row);
    }

    void setFirst(Node node) {
        first = node;
    }

    void focusFirst() {
        first.requestFocus();
    }

    void onClose(Runnable action) {
        onClose = action;
    }

    void close() {
        onClose.run();
    }
}
