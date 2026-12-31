package provimet.db;

import java.time.LocalDateTime;

/** Afati i provimeve. Gjendjet ndryshojnë vetëm në një drejtim: PLANIFIKUAR, HAPUR, MBYLLUR. */
public record Term(long id, String name, LocalDateTime regOpen, LocalDateTime regClose, String status) {
    public static final String PLANNED = "PLANIFIKUAR";
    public static final String OPEN = "HAPUR";
    public static final String CLOSED = "MBYLLUR";
}
