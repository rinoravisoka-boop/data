package provimet.gui;

import java.time.LocalDateTime;
import java.util.List;

/** Një rresht i përgjigjes LIST_TERMS. */
record TermRow(String id, String name, LocalDateTime open, LocalDateTime close, String status) {

    static TermRow of(List<String> r) {
        return new TermRow(r.get(0), r.get(1), LocalDateTime.parse(r.get(2)), LocalDateTime.parse(r.get(3)), r.get(4));
    }
}
