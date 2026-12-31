package provimet.gui;

import java.time.LocalDateTime;
import java.util.List;

/** Një rresht i përgjigjes LIST_EXAMS. Renditja e kolonave përshkruhet te RequestRouter.examRows. */
record ExamRow(String id, String termId, String term, String subject, String professor, String room,
               LocalDateTime start, String minutes, int capacity, int registered, boolean mine, String termStatus) {

    static ExamRow of(List<String> r) {
        return new ExamRow(r.get(0), r.get(1), r.get(2), r.get(3), r.get(4), r.get(5), LocalDateTime.parse(r.get(6)),
                r.get(7), Integer.parseInt(r.get(8)), Integer.parseInt(r.get(9)), r.get(10).equals("1"), r.get(11));
    }

    int free() {
        return capacity - registered;
    }

    boolean isFull() {
        return free() <= 0;
    }

    /** Gati plot: mbetet vendi i fundit ose më së shumti 20% e vendeve. */
    boolean isAlmostFull() {
        return registered > 0 && (free() <= 1 || free() * 5 <= capacity);
    }

    /** "Profesori 1" shkruhet "Prof. 1", si në dizajn; titujt e shkruar nga administrata nuk preken. */
    String place() {
        String name = professor.replaceFirst("^Profesori\\s+", "");
        boolean titled = name.matches("(?i)^(prof|dr|msc|ass|doc)\\b.*");
        return (titled ? name : "Prof. " + name) + " · " + room;
    }

    boolean matches(String query) {
        return Widgets.searchable(subject + " " + place() + " " + professor).contains(Widgets.searchable(query.trim()));
    }
}
