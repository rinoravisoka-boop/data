package provimet.gui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.VBox;

/**
 * Listë kartelash me zgjedhje. Kartelat ripërdoren sipas ID-së, prandaj rifreskimi nga serveri
 * nuk e humb zgjedhjen, fokusin ose vendin e rrëshqitjes.
 *
 * @param <T> e dhëna që shfaq një kartelë
 * @param <C> lloji i kartelës
 */
class CardList<T, C extends SelectableCard> extends ScrollPane {

    private final VBox box = new VBox(13);
    private final Map<String, C> cards = new HashMap<>();
    private final Function<T, String> idOf;
    private final Supplier<C> create;
    private final BiConsumer<C, T> update;
    private List<String> order = List.of();
    private String selected;
    private Consumer<String> onSelect = id -> { };

    CardList(Function<T, String> idOf, Supplier<C> create, BiConsumer<C, T> update) {
        this.idOf = idOf;
        this.create = create;
        this.update = update;
        box.setPadding(new Insets(5, 27, 16, 27)); // Hapësirë që hija e kartelës aktive të mos pritet.
        setContent(box);
        setFitToWidth(true);
        setHbarPolicy(ScrollBarPolicy.NEVER);
        setFocusTraversable(false);
    }

    void setSidePadding(double left, double right) {
        box.setPadding(new Insets(5, right, 16, left));
    }

    void onSelect(Consumer<String> listener) {
        onSelect = listener;
    }

    /** {@code headings} jep titullin para një elementi, ose null; {@code empty} shfaqet kur lista është bosh. */
    void setItems(List<T> items, Function<T, String> headings, String empty) {
        List<Node> nodes = new ArrayList<>();
        List<String> ids = new ArrayList<>();
        for (T item : items) {
            String heading = headings.apply(item);
            if (heading != null) {
                Node label = Widgets.label(heading, "section-title");
                VBox.setMargin(label, new Insets(nodes.isEmpty() ? 0 : 10, 0, 0, 0));
                nodes.add(label);
            }
            String id = idOf.apply(item);
            C card = cards.computeIfAbsent(id, this::newCard);
            update.accept(card, item);
            ids.add(id);
            nodes.add(card);
        }
        if (items.isEmpty()) {
            nodes.add(Widgets.label(empty, "muted"));
        }
        order = ids;
        cards.keySet().retainAll(ids);
        if (!nodes.equals(box.getChildren())) {
            Node focused = getScene() == null ? null : getScene().getFocusOwner();
            box.getChildren().setAll(nodes);
            if (focused != null && nodes.contains(focused)) {
                focused.requestFocus();
            }
        }
        if (selected != null && !ids.contains(selected)) {
            select(null);
        }
    }

    private C newCard(String id) {
        C card = create.get();
        card.setSelected(id.equals(selected));
        card.focusedProperty().addListener((o, was, focused) -> {
            if (focused) {
                select(id);
                scrollTo(card);
            }
        });
        card.addEventHandler(KeyEvent.KEY_PRESSED, e -> {
            int step = e.getCode() == KeyCode.DOWN ? 1 : e.getCode() == KeyCode.UP ? -1 : 0;
            int next = order.indexOf(id) + step;
            if (step != 0) {
                e.consume();
                if (next >= 0 && next < order.size()) {
                    cards.get(order.get(next)).requestFocus();
                }
            }
        });
        return card;
    }

    void select(String id) {
        if (java.util.Objects.equals(id, selected)) {
            return;
        }
        if (cards.containsKey(selected)) {
            cards.get(selected).setSelected(false);
        }
        selected = id;
        if (cards.containsKey(id)) {
            cards.get(id).setSelected(true);
        }
        onSelect.accept(id);
    }

    String selected() {
        return selected;
    }

    private void scrollTo(Node card) {
        Bounds bounds = card.getBoundsInParent();
        double view = getViewportBounds().getHeight();
        double hidden = box.getHeight() - view;
        if (hidden <= 0 || view <= 0) {
            return;
        }
        double top = getVvalue() * hidden;
        if (bounds.getMinY() < top) {
            setVvalue(Math.max(0, bounds.getMinY() - 6) / hidden);
        } else if (bounds.getMaxY() > top + view) {
            setVvalue(Math.min(hidden, bounds.getMaxY() + 6 - view) / hidden);
        }
    }
}
