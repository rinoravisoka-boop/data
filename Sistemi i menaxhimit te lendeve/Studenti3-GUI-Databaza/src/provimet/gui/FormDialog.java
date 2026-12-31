package provimet.gui;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import provimet.net.Response;
import provimet.net.ServerConnection;

/** Dialog me fusha. Mbetet i hapur kur serveri refuzon, që të dhënat e shkruara të mos humbin. */
class FormDialog extends DialogCard {

    /** Një komandë e protokollit me argumentet e saj. */
    record Request(String command, Object... args) {
    }

    private final List<Field> fields;
    private final Label banner = wrapped("", "banner");
    private final VBox body = new VBox(12);
    private final Button submit;
    private final String submitText;

    /** @param columns sa fusha vendosen në një rresht; fusha e parë merr gjithmonë rreshtin e plotë */
    FormDialog(String title, String hint, String submitText, int columns, List<Field> fields) {
        super(470);
        this.fields = fields;
        this.submitText = submitText;
        VBox head = new VBox(5, Widgets.label(title, "section-title"));
        if (!hint.isEmpty()) {
            head.getChildren().add(wrapped(hint, "muted"));
        }
        body.getChildren().add(fields.get(0));
        for (int i = 1; i < fields.size(); i += columns) {
            HBox row = new HBox(12);
            for (Field field : fields.subList(i, Math.min(i + columns, fields.size()))) {
                field.setPrefWidth(0);
                HBox.setHgrow(field, Priority.ALWAYS);
                row.getChildren().add(field);
            }
            body.getChildren().add(row);
        }
        banner.setMaxWidth(Double.MAX_VALUE);
        banner.setGraphic(Icons.icon(Icons.WARNING, 17));
        submit = Widgets.button(submitText, "primary", () -> { });
        getChildren().addAll(head, body);
        setFirst(fields.get(0).input());
        addButtons(submit, Widgets.spacer(), Widgets.button("Anulo", "outline", this::close));
    }

    /** {@code onOk} thirret në JavaFX Application Thread pasi serveri ta pranojë kërkesën. */
    void onSubmit(ServerConnection connection, Supplier<Request> request, Consumer<Response> onOk) {
        submit.setOnAction(e -> {
            showError(null);
            Node invalid = null;
            for (Field field : fields) {
                if (!field.validate() && invalid == null) {
                    invalid = field.input();
                }
            }
            if (invalid != null) {
                invalid.requestFocus();
                return;
            }
            Request r = request.get();
            setBusy(true);
            Background.run(() -> connection.call(r.command(), r.args()), response -> {
                setBusy(false);
                if (response.isOk()) {
                    close();
                    onOk.accept(response);
                } else {
                    showError(response.message());
                }
            }, error -> {
                setBusy(false);
                showError(error);
            });
        });
    }

    private void setBusy(boolean busy) {
        submit.setDisable(busy);
        submit.setText(busy ? "Duke dërguar..." : submitText);
    }

    private void showError(String message) {
        body.getChildren().remove(banner);
        if (message != null) {
            banner.setText(message);
            body.getChildren().add(banner);
        }
    }
}
