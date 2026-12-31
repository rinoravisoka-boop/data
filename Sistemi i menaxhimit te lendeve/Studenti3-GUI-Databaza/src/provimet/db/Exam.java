package provimet.db;

import java.time.LocalDateTime;

/** Një provim me orar, sallë dhe kapacitet. {@code registered} është numri aktual i regjistrimeve. */
public record Exam(long id, long termId, String subject, String professor, String room,
                   LocalDateTime start, LocalDateTime end, int capacity, int registered) {

    public int freeSeats() {
        return capacity - registered;
    }
}
