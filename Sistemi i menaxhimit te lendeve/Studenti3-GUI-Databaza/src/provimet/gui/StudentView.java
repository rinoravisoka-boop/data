package provimet.gui;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;

import provimet.net.ServerConnection;

/** Pamja e studentit: provimet si kartela, kërkimi, regjistrimi dhe çregjistrimi. */
class StudentView extends ServerView {

    private final CardList<ExamRow, ExamCard> list =
            new CardList<>(ExamRow::id, () -> new ExamCard(false), ExamCard::update);
    private final TextField search = new TextField();
    private final ToggleButton onlyMine = Widgets.toggleSwitch("Vetëm regjistrimet e mia");
    private final Label termBadge = Widgets.badge("", "neutral");
    private final Label summary = Widgets.label("", "summary");
    private final Button unregister = Widgets.button("Çregjistrohu", "danger", this::unregister);
    private final Button register = Widgets.button("Regjistrohu", "primary", Icons.ARROW, this::register);

    private List<ExamRow> exams;
    private boolean busy;

    StudentView(ServerConnection connection, Layers layers) {
        super(connection, layers);
        HBox title = new HBox(14, Widgets.label("Provimet", "page-title"), termBadge);
        title.setAlignment(Pos.CENTER_LEFT);
        title.setPadding(new Insets(26, 27, 21, 27));
        termBadge.setVisible(false);
        summary.setGraphic(Icons.icon(Icons.CHECK_CIRCLE, 18));
        summary.setVisible(false);
        HBox bottom = new HBox(summary, Widgets.spacer(), unregister, register);
        bottom.getStyleClass().add("bottom-bar");
        setTop(title);
        setCenter(list);
        setBottom(bottom);

        search.setPromptText("Kërko lëndën...");
        search.textProperty().addListener((o, old, text) -> render());
        onlyMine.setOnAction(e -> render());
        list.onSelect(id -> updateButtons());
        updateButtons();
    }

    @Override
    Node[] headerTools() {
        HBox box = new HBox(Icons.icon(Icons.SEARCH, 18), search);
        box.getStyleClass().add("search");
        box.setPrefWidth(239);
        box.setMinWidth(150);
        HBox.setHgrow(search, Priority.ALWAYS);
        HBox.setMargin(onlyMine, new Insets(0, 3, 0, 3));
        return new Node[] {box, onlyMine};
    }

    @Override
    void refresh() {
        load(response -> {
            // Afatet e hapura dalin të parat; brenda tyre mbetet renditja e serverit.
            exams = response.rows().stream().map(ExamRow::of)
                    .sorted((a, b) -> Boolean.compare(b.termStatus().equals("HAPUR"), a.termStatus().equals("HAPUR")))
                    .toList();
            render();
        }, "LIST_EXAMS", 0);
    }

    /** Kërkimi dhe filtri punojnë mbi të dhënat e marra, pa kërkesë të re në server. */
    private void render() {
        if (exams == null) {
            return;
        }
        List<String> terms = exams.stream().map(ExamRow::term).distinct().toList();
        boolean oneTerm = terms.size() == 1;
        termBadge.setVisible(!terms.isEmpty());
        termBadge.setText(oneTerm ? terms.get(0) : terms.size() + " afate");

        List<ExamRow> visible = exams.stream()
                .filter(exam -> !onlyMine.isSelected() || exam.mine())
                .filter(exam -> exam.matches(search.getText())).toList();
        String empty = exams.isEmpty() ? "Ende nuk ka provime të hapura."
                : !search.getText().isBlank() ? "Asnjë provim nuk përputhet me \"" + search.getText().trim() + "\"."
                : "Nuk je i regjistruar në asnjë provim.";
        // Me disa afate, secili ka titullin e vet në listë.
        Set<String> shown = new HashSet<>();
        list.setItems(visible, exam -> !oneTerm && shown.add(exam.termId()) ? exam.term() : null, empty);

        long mine = exams.stream().filter(ExamRow::mine).count();
        summary.setText(mine + (mine == 1 ? " provim i regjistruar" : " provime të regjistruara")
                + (oneTerm ? " këtë afat" : ""));
        summary.setVisible(true);
        updateButtons();
    }

    private void updateButtons() {
        register.setDisable(busy || list.selected() == null);
        unregister.setDisable(busy || list.selected() == null);
    }

    private void register() {
        send("REGISTER", list.selected());
    }

    private void unregister() {
        String exam = list.selected();
        layers.show(DialogCard.confirm("Të çregjistrohesh?", "Vendi yt i lirohet një studenti tjetër.",
                "Çregjistrohu", () -> send("UNREGISTER", exam)));
    }

    private void send(String command, String exam) {
        busy = true;
        updateButtons();
        perform(() -> {
            busy = false;
            updateButtons();
        }, command, exam);
    }
}
