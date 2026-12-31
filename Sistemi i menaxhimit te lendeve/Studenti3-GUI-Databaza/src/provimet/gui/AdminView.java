package provimet.gui;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import provimet.net.ServerConnection;

/** Paneli i administratës: afatet dhe orari, listat, raporti, studentët dhe auditimi. */
class AdminView extends ServerView {

    private final CardList<TermRow, TermCard> terms = new CardList<>(TermRow::id,
            () -> new TermCard(this::editTerm, this::openTerm, this::closeTerm), TermCard::update);
    private final CardList<ExamRow, ExamCard> exams =
            new CardList<>(ExamRow::id, () -> new ExamCard(true), ExamCard::update);
    private final Label examsTerm = Widgets.badge("", "neutral");

    private final ComboBox<TermRow> termChoice = new ComboBox<>();
    private final ComboBox<ExamRow> examChoice = new ComboBox<>();
    private final ComboBox<TermRow> reportTerm = new ComboBox<>();
    private boolean updatingChoices;

    private final Label listBadge = Widgets.badge("", "amber");
    private final Label reportText = Widgets.label("", "muted");
    private final HBox tiles = new HBox(14);
    private String listTitle = "";

    private final DataTable list = new DataTable("Ende nuk ka studentë të regjistruar.",
            "Nr.", "Indeksi", "Studenti", "Koha e regjistrimit").widths(60, 200, 520, 300).numbers(0);
    private final DataTable report = new DataTable("Afati nuk ka provime.",
            "Lënda", "Profesori", "Salla", "Data dhe ora", "Kapaciteti", "Të regjistruar", "Të lira", "Plotësimi")
            .widths(310, 150, 140, 160, 100, 120, 80, 180).numbers(4, 5, 6).percentBar(7);
    private final DataTable students = new DataTable("Ende nuk ka studentë.",
            "Indeksi", "Studenti", "Përdoruesi", "Provime").widths(200, 480, 300, 120).numbers(3);
    private final DataTable audit = new DataTable("Ende nuk ka veprime.",
            "Koha", "Përdoruesi", "Veprimi", "Detajet").widths(170, 160, 260, 600);

    private final ToggleGroup tabs = new ToggleGroup();
    private final HBox tabBar = new HBox();
    private final StackPane pages = new StackPane();
    private final Label serverStatus = Widgets.label("", "summary");
    private final Button newExam = Widgets.button("Provim i ri", "primary", Icons.PLUS, () -> editExam(null));
    private final Button editExam = Widgets.button("Ndrysho", "outline", () -> editExam(selectedExam()));
    private final Button deleteExam = Widgets.button("Fshi", "danger", this::deleteExam);
    private final Button showList = Widgets.button("Shfaq listën", "outline", () -> selectTab(1));

    private List<TermRow> termRows = List.of();
    private List<ExamRow> examRows = List.of();

    AdminView(ServerConnection connection, Layers layers) {
        super(connection, layers);
        tabBar.getStyleClass().add("tabs");
        addTab("Afatet dhe orari", schedulePage());
        addTab("Lista e provimit", listPage());
        addTab("Raporti i afatit", reportPage());
        addTab("Studentët", studentsPage());
        addTab("Auditimi", page(titleRow("Auditimi", Widgets.badge("500 veprimet e fundit", "neutral")), audit));
        tabs.selectedToggleProperty().addListener((o, old, now) -> {
            if (now == null) {
                old.setSelected(true);
            } else {
                showTab(tabs.getToggles().indexOf(now));
            }
        });

        serverStatus.setGraphic(Icons.icon(Icons.CHECK_CIRCLE, 18));
        serverStatus.setVisible(false);
        HBox bottom = new HBox(serverStatus, Widgets.spacer(), deleteExam, showList, editExam, newExam);
        bottom.getStyleClass().add("bottom-bar");
        setTop(tabBar);
        setCenter(pages);
        setBottom(bottom);

        terms.onSelect(id -> loadTerm());
        exams.onSelect(id -> loadExam());
        connectChoice(termChoice, terms, TermRow::name, TermRow::id);
        connectChoice(reportTerm, terms, TermRow::name, TermRow::id);
        connectChoice(examChoice, exams, ExamRow::subject, ExamRow::id);
        selectTab(0);
        updateButtons();
    }

    // ---------- Ndërtimi i faqeve ----------

    private void addTab(String text, Node page) {
        ToggleButton tab = new ToggleButton(text);
        tab.getStyleClass().setAll("tab-item");
        tab.setToggleGroup(tabs);
        tabBar.getChildren().add(tab);
        page.setVisible(false);
        pages.getChildren().add(page);
    }

    private void selectTab(int index) {
        tabs.selectToggle(tabs.getToggles().get(index));
    }

    private void showTab(int index) {
        for (int i = 0; i < pages.getChildren().size(); i++) {
            pages.getChildren().get(i).setVisible(i == index);
        }
        for (Button button : List.of(deleteExam, showList, editExam, newExam)) {
            button.setVisible(index == 0); // Veprimet e provimit i përkasin vetëm faqes së orarit.
        }
    }

    private Node schedulePage() {
        VBox left = new VBox(12, titleRow("Afatet", Widgets.spacer(),
                Widgets.button("Afat i ri", "outline", Icons.PLUS, () -> editTerm(null))), terms);
        left.setMinWidth(352);
        left.setPrefWidth(352);
        left.setPadding(new Insets(20, 0, 0, 27));
        terms.setSidePadding(5, 12);
        VBox right = new VBox(12, titleRow("Provimet", examsTerm), exams);
        right.setPadding(new Insets(20, 0, 0, 12));
        ((HBox) right.getChildren().get(0)).setPadding(new Insets(0, 27, 0, 5));
        exams.setSidePadding(5, 27);
        VBox.setVgrow(terms, Priority.ALWAYS);
        VBox.setVgrow(exams, Priority.ALWAYS);
        HBox.setHgrow(right, Priority.ALWAYS);
        examsTerm.setVisible(false);
        return new HBox(left, right);
    }

    private Node listPage() {
        termChoice.setPrefWidth(260);
        examChoice.setPrefWidth(320);
        listBadge.setVisible(false);
        return page(titleRow("Lista", listBadge, Widgets.spacer(), termChoice, examChoice,
                exportButton(list, () -> listTitle)), list);
    }

    private Node reportPage() {
        reportTerm.setPrefWidth(300);
        return page(titleRow("Raporti", Widgets.spacer(), reportTerm,
                exportButton(report, reportText::getText)), tiles, report);
    }

    private Node studentsPage() {
        return page(titleRow("Studentët", Widgets.spacer(), exportButton(students, () -> "Studentët"),
                Widgets.button("Shto student", "primary", Icons.PLUS, this::addStudent)), students);
    }

    private static HBox titleRow(String title, Node... others) {
        HBox row = new HBox(12, Widgets.label(title, "page-title"));
        ((Label) row.getChildren().get(0)).setMinWidth(USE_PREF_SIZE);
        row.getChildren().addAll(others);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setMinHeight(40);
        return row;
    }

    private static VBox page(Node... parts) {
        VBox page = new VBox(16, parts);
        page.setPadding(new Insets(20, 27, 20, 27));
        VBox.setVgrow(parts[parts.length - 1], Priority.ALWAYS);
        return page;
    }

    private Button exportButton(DataTable table, java.util.function.Supplier<String> title) {
        return Widgets.button("Ruaj si CSV", "outline", Icons.DOWNLOAD, () -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Ruaj si CSV");
            chooser.setInitialFileName("lista.csv");
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV", "*.csv"));
            File file = chooser.showSaveDialog(getScene().getWindow());
            if (file != null) {
                export(file.toPath(), title.get(), table);
            }
        });
    }

    private void export(Path file, String title, DataTable table) {
        List<List<String>> rows = List.copyOf(table.getItems());
        List<String> headers = table.headers();
        Background.run(() -> {
            CsvExport.write(file, title, headers, rows);
            return file;
        }, saved -> layers.showToast("U ruajt: " + saved.getFileName()),
                error -> layers.showStatus("FILE_ERROR", "Skedari nuk u ruajt: " + error));
    }

    /** Zgjedhja në listën rënëse dhe zgjedhja e kartelës janë e njëjta gjë. */
    private <T> void connectChoice(ComboBox<T> choice, CardList<T, ?> cards,
                                   java.util.function.Function<T, String> text,
                                   java.util.function.Function<T, String> id) {
        choice.setCellFactory(view -> choiceCell(text));
        choice.setButtonCell(choiceCell(text));
        choice.valueProperty().addListener((o, old, now) -> {
            if (now != null && !updatingChoices) {
                cards.select(id.apply(now));
            }
        });
    }

    private static <T> ListCell<T> choiceCell(java.util.function.Function<T, String> text) {
        return new ListCell<>() {
            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "" : text.apply(item));
            }
        };
    }

    private void updateChoices() {
        updatingChoices = true;
        for (ComboBox<TermRow> choice : List.of(termChoice, reportTerm)) {
            choice.setItems(FXCollections.observableArrayList(termRows));
            choice.setValue(selectedTerm());
        }
        examChoice.setItems(FXCollections.observableArrayList(examRows));
        examChoice.setValue(selectedExam());
        updatingChoices = false;
    }

    // ---------- Rifreskimi ----------

    @Override
    void refresh() {
        load(response -> {
            termRows = response.rows().stream().map(TermRow::of).toList();
            String before = terms.selected();
            terms.setItems(termRows, term -> null, "Ende nuk ka afate. Krijo të parin me \"Afat i ri\".");
            if (terms.selected() == null && !termRows.isEmpty()) {
                terms.select(termRows.stream().filter(t -> t.status().equals("HAPUR")).findFirst()
                        .orElse(termRows.get(0)).id());
            } else if (before != null) {
                loadTerm();
            }
            updateChoices();
            updateButtons();
        }, "LIST_TERMS");
        load(response -> students.getItems().setAll(response.rows()), "LIST_STUDENTS");
        load(response -> audit.getItems().setAll(response.rows().stream()
                .map(a -> List.of(Widgets.date(a.get(0)), a.get(1), a.get(2), a.get(3))).toList()), "AUDIT_LOG");
        load(response -> {
            serverStatus.setText(response.message());
            serverStatus.setVisible(true);
        }, "SERVER_STATUS");
    }

    private void loadTerm() {
        TermRow term = selectedTerm();
        updateChoices();
        updateButtons();
        examsTerm.setVisible(term != null);
        if (term == null) {
            return;
        }
        examsTerm.setText(term.name());
        load(response -> {
            examRows = response.rows().stream().map(ExamRow::of).toList();
            String before = exams.selected();
            exams.setItems(examRows, exam -> null, "Ky afat ende nuk ka provime. Shto të parin me \"Provim i ri\".");
            if (exams.selected() == null && !examRows.isEmpty()) {
                exams.select(examRows.get(0).id());
            } else if (before != null && before.equals(exams.selected())) {
                loadExam();
            } else {
                clearList();
            }
        }, "LIST_EXAMS", term.id());
        load(response -> showReport(response.message(), response.rows()), "TERM_REPORT", term.id());
    }

    private void loadExam() {
        updateChoices();
        updateButtons();
        ExamRow exam = selectedExam();
        if (exam == null) {
            clearList();
            return;
        }
        load(response -> {
            if (!exam.id().equals(exams.selected())) {
                return; // Ndërkohë u zgjodh provim tjetër.
            }
            int count = response.rows().size();
            String students = count + (count == 1 ? " student" : " studentë");
            listTitle = response.message() + " (" + students + ")";
            boolean isFinal = response.message().startsWith("LISTA PËRFUNDIMTARE");
            Widgets.setBadge(listBadge, (isFinal ? "Lista përfundimtare · " : "Lista e përkohshme · ") + students,
                    isFinal ? "green" : "amber");
            listBadge.setVisible(true);
            List<List<String>> rows = new ArrayList<>();
            for (List<String> s : response.rows()) {
                rows.add(List.of(String.valueOf(rows.size() + 1), s.get(0), s.get(1), Widgets.date(s.get(2))));
            }
            list.getItems().setAll(rows);
        }, "EXAM_LIST", exam.id());
    }

    private void clearList() {
        listBadge.setVisible(false);
        list.getItems().clear();
    }

    private void showReport(String title, List<List<String>> rows) {
        reportText.setText(title);
        int capacity = rows.stream().mapToInt(r -> Integer.parseInt(r.get(4))).sum();
        int registered = rows.stream().mapToInt(r -> Integer.parseInt(r.get(5))).sum();
        long percent = capacity == 0 ? 0 : Math.round(100.0 * registered / capacity);
        tiles.getChildren().setAll(tile("Provime", rows.size()), tile("Vende gjithsej", capacity),
                tile("Regjistrime", registered), tile("Plotësimi", percent + "%"));
        report.getItems().setAll(rows.stream().map(r -> List.of(r.get(0), r.get(1), r.get(2), Widgets.date(r.get(3)),
                r.get(4), r.get(5), r.get(6), r.get(7))).toList());
    }

    private static Node tile(String name, Object value) {
        VBox tile = new VBox(Widgets.label(name, "muted"), Widgets.label(String.valueOf(value), "tile-value"));
        tile.getStyleClass().addAll("card", "tile");
        HBox.setHgrow(tile, Priority.ALWAYS);
        tile.setPrefWidth(0);
        return tile;
    }

    private TermRow selectedTerm() {
        return termRows.stream().filter(t -> t.id().equals(terms.selected())).findFirst().orElse(null);
    }

    private ExamRow selectedExam() {
        return examRows.stream().filter(e -> e.id().equals(exams.selected())).findFirst().orElse(null);
    }

    private void updateButtons() {
        TermRow term = selectedTerm();
        boolean locked = term == null || term.status().equals("MBYLLUR");
        boolean none = selectedExam() == null;
        newExam.setDisable(locked);
        editExam.setDisable(locked || none);
        deleteExam.setDisable(locked || none);
        showList.setDisable(none);
    }

    // ---------- Veprimet ----------

    private void editTerm(TermRow term) {
        LocalDateTime now = LocalDateTime.now();
        Field name = Field.required("Emri", term == null ? "" : term.name());
        Field open = Field.date("Hapja e regjistrimit", term == null ? now : term.open());
        Field close = Field.date("Mbyllja e regjistrimit", term == null ? now.plusDays(14) : term.close());
        FormDialog form = new FormDialog(term == null ? "Afat i ri" : "Ndrysho afatin",
                term == null ? "Afati krijohet i planifikuar; studentët e shohin pasi ta hapësh." : "",
                term == null ? "Krijo afatin" : "Ruaj ndryshimet", 2, List.of(name, open, close));
        showForm(form, () -> term == null
                ? new FormDialog.Request("CREATE_TERM", name.value(), open.dateValue(), close.dateValue())
                : new FormDialog.Request("UPDATE_TERM", term.id(), name.value(), open.dateValue(), close.dateValue()));
    }

    private void openTerm(TermRow term) {
        perform(() -> { }, "OPEN_TERM", term.id());
    }

    private void closeTerm(TermRow term) {
        layers.show(DialogCard.confirm("Të mbyllet afati?",
                "\"" + term.name() + "\": listat bëhen përfundimtare dhe afati nuk rihapet.",
                "Mbyll afatin", () -> perform(() -> { }, "CLOSE_TERM", term.id())));
    }

    /** @param exam provimi që ndryshohet, ose null për provim të ri në afatin e zgjedhur */
    private void editExam(ExamRow exam) {
        TermRow term = selectedTerm();
        boolean isNew = exam == null;
        Field subject = Field.required("Lënda", isNew ? "" : exam.subject());
        Field professor = Field.required("Profesori", isNew ? "" : exam.professor());
        Field room = Field.required("Salla", isNew ? "" : exam.room());
        Field start = Field.date("Data dhe ora",
                isNew ? term.close().plusDays(3).withHour(9).withMinute(0) : exam.start());
        Field minutes = Field.number("Kohëzgjatja (min)", isNew ? "120" : exam.minutes(), 10, 600);
        Field capacity = Field.number("Kapaciteti", isNew ? "20" : String.valueOf(exam.capacity()), 1, 1000);
        FormDialog form = new FormDialog(isNew ? "Provim i ri" : "Ndrysho provimin", term.name(),
                isNew ? "Krijo provimin" : "Ruaj ndryshimet", 2,
                List.of(subject, professor, room, start, minutes, capacity));
        showForm(form, () -> new FormDialog.Request(isNew ? "CREATE_EXAM" : "UPDATE_EXAM",
                isNew ? term.id() : exam.id(), subject.value(), professor.value(), room.value(), start.dateValue(),
                minutes.value().trim(), capacity.value().trim()));
    }

    private void deleteExam() {
        ExamRow exam = selectedExam();
        layers.show(DialogCard.confirm("Të fshihet provimi?", "\"" + exam.subject() + "\" hiqet nga afati.",
                "Fshi provimin", () -> perform(() -> { }, "DELETE_EXAM", exam.id())));
    }

    private void addStudent() {
        Field username = Field.text("Përdoruesi", "", text -> text.trim().toLowerCase().matches("[a-z0-9._-]{3,40}")
                ? null : "3-40 shenja: shkronja pa ë/ç, numra, pikë ose vizë");
        Field fullName = Field.required("Emri dhe mbiemri", "");
        Field index = Field.required("Numri i indeksit", "");
        Field password = Field.newPassword("Fjalëkalimi fillestar (të paktën 8 shenja)");
        FormDialog form = new FormDialog("Shto student", "", "Shto studentin", 1,
                List.of(username, fullName, index, password));
        showForm(form, () -> new FormDialog.Request("CREATE_STUDENT", username.value(), fullName.value(),
                index.value(), password.value()));
    }
}
