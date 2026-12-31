package provimet.gui;

import java.util.List;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;

/** Tabelë vetëm për lexim, për listat e gjata (kartelat përdoren për provimet dhe afatet). */
class DataTable extends TableView<List<String>> {

    DataTable(String empty, String... columns) {
        for (int i = 0; i < columns.length; i++) {
            int index = i;
            TableColumn<List<String>, String> column = new TableColumn<>(columns[i]);
            column.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().get(index)));
            column.setSortable(false);
            column.setReorderable(false);
            getColumns().add(column);
        }
        setColumnResizePolicy(CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        setPlaceholder(Widgets.label(empty, "muted"));
    }

    DataTable widths(double... widths) {
        for (int i = 0; i < widths.length; i++) {
            getColumns().get(i).setPrefWidth(widths[i]);
        }
        return this;
    }

    DataTable numbers(int... columns) {
        for (int column : columns) {
            getColumns().get(column).getStyleClass().add("number");
        }
        return this;
    }

    /** Kolona e përqindjes shfaqet si shirit, me të njëjtat ngjyra si te kartelat. */
    DataTable percentBar(int column) {
        percentColumn(column).setCellFactory(c -> new TableCell<>() {
            private final Widgets.CapacityBar bar = new Widgets.CapacityBar();
            private final Label text = new Label();
            private final HBox box = new HBox(10, bar, text);

            {
                bar.setPrefWidth(90);
                box.setAlignment(Pos.CENTER_LEFT);
            }

            @Override
            protected void updateItem(String value, boolean isEmpty) {
                super.updateItem(value, isEmpty);
                setGraphic(isEmpty ? null : box);
                if (!isEmpty) {
                    double percent = Double.parseDouble(value.replace("%", ""));
                    bar.set(percent / 100, percent >= 80);
                    text.setText(value);
                }
            }
        });
        return this;
    }

    @SuppressWarnings("unchecked")
    private TableColumn<List<String>, String> percentColumn(int column) {
        return (TableColumn<List<String>, String>) getColumns().get(column);
    }

    List<String> headers() {
        return getColumns().stream().map(TableColumn::getText).toList();
    }
}
