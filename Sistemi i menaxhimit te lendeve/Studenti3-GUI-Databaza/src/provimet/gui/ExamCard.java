package provimet.gui;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/** Kartela e provimit, e njëjtë te studenti dhe te administrata (më e ngushtë). */
class ExamCard extends SelectableCard {

    private final boolean admin;
    private final Label subject = Widgets.label("", "item-title");
    private final Label place = Widgets.label("", "place");
    private final Label when = Widgets.label("", "when");
    private final Label minutes = Widgets.label("", "minutes");
    private final Label seats = Widgets.label("", "seats");
    private final Widgets.CapacityBar bar = new Widgets.CapacityBar();
    private final Label status = Widgets.badge("", "teal");
    private final Label mine = Widgets.badge("I regjistruar", "green");

    ExamCard(boolean admin) {
        super("exam-card");
        this.admin = admin;
        when.setGraphic(Icons.icon(Icons.CALENDAR, 17));
        mine.setGraphic(Icons.icon(Icons.CHECK, 14));

        VBox name = new VBox(5, subject, place);
        name.setAlignment(Pos.CENTER_LEFT);
        name.setMinWidth(90);
        HBox.setHgrow(name, Priority.ALWAYS);
        VBox date = new VBox(when, minutes);
        date.getStyleClass().add("date-box");
        date.setMaxHeight(54);
        fix(date, 184);
        VBox capacity = new VBox(7, seats, bar);
        capacity.setAlignment(Pos.CENTER_LEFT);
        fix(capacity, admin ? 166 : 197);
        StackPane statusBox = new StackPane(status);
        statusBox.setAlignment(admin ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
        fix(statusBox, admin ? 124 : 110);

        HBox row = new HBox(admin ? 20 : 60, name, date, capacity, statusBox);
        row.setAlignment(Pos.CENTER_LEFT);
        if (!admin) {
            StackPane mineBox = new StackPane(mine);
            mineBox.setAlignment(Pos.CENTER_RIGHT);
            fix(mineBox, 124);
            row = new HBox(row, mineBox);
            row.setAlignment(Pos.CENTER_LEFT);
            HBox.setHgrow(row.getChildren().get(0), Priority.ALWAYS);
        }
        getChildren().add(row);
    }

    private static void fix(javafx.scene.layout.Region region, double width) {
        region.setMinWidth(width);
        region.setPrefWidth(width);
        region.setMaxWidth(width);
    }

    void update(ExamRow exam) {
        subject.setText(exam.subject());
        place.setText(exam.place());
        when.setText(Widgets.longDate(exam.start()));
        minutes.setText(exam.minutes() + " min");
        seats.setText(exam.free() + " / " + exam.capacity() + " vende të lira");
        bar.set((double) exam.free() / exam.capacity(), exam.isAlmostFull());
        if (admin) {
            Widgets.setBadge(status, exam.registered() + " të regjistruar", exam.isFull() ? "amber" : "teal");
        } else if (exam.isFull() && exam.termStatus().equals("HAPUR")) {
            Widgets.setBadge(status, "Plot", "amber");
        } else {
            Widgets.setStatusBadge(status, exam.termStatus());
        }
        mine.setVisible(exam.mine());
        setAccessibleText(exam.subject() + ", " + exam.place() + ", " + when.getText() + ", " + seats.getText()
                + ", " + status.getText() + (exam.mine() ? ", i regjistruar" : ""));
    }
}
