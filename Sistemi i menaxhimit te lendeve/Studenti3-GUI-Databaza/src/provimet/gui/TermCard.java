package provimet.gui;

import java.util.function.Consumer;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;

/** Kartela e afatit. Kur zgjidhet, tregon veprimet që i lejon gjendja e tij. */
class TermCard extends SelectableCard {

    private final Label name = DialogCard.wrapped("", "item-title-small");
    private final Label status = Widgets.badge("", "neutral");
    private final Label opens = Widgets.label("", "muted");
    private final Label closes = Widgets.label("", "muted");
    private final HBox actions = new HBox(8);
    private final Button edit;
    private final Button open;
    private final Button close;
    private TermRow term;
    private boolean selected;

    TermCard(Consumer<TermRow> onEdit, Consumer<TermRow> onOpen, Consumer<TermRow> onClose) {
        super("term-card");
        edit = Widgets.button("Ndrysho", "outline", () -> onEdit.accept(term));
        open = Widgets.button("Hap regjistrimin", "primary", () -> onOpen.accept(term));
        close = Widgets.button("Mbyll afatin", "danger", () -> onClose.accept(term));
        for (Button button : new Button[] {edit, open, close}) {
            button.getStyleClass().add("small");
        }
        HBox top = new HBox(10, name, status);
        top.setAlignment(Pos.TOP_LEFT);
        name.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(name, Priority.ALWAYS);
        getChildren().addAll(top, opens, closes);
    }

    void update(TermRow newTerm) {
        term = newTerm;
        name.setText(term.name());
        Widgets.setStatusBadge(status, term.status());
        opens.setText("Hapja: " + term.open().format(Widgets.DATE));
        closes.setText("Mbyllja: " + term.close().format(Widgets.DATE));
        setAccessibleText(term.name() + ", " + status.getText() + ", " + opens.getText() + ", " + closes.getText());
        showActions();
    }

    @Override
    void setSelected(boolean isSelected) {
        super.setSelected(isSelected);
        selected = isSelected;
        showActions();
    }

    private void showActions() {
        getChildren().remove(actions);
        if (!selected || term == null || term.status().equals("MBYLLUR")) {
            return;
        }
        actions.getChildren().setAll(edit, term.status().equals("HAPUR") ? close : open);
        getChildren().add(actions);
    }
}
