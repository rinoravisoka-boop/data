package provimet.logic;

import java.sql.SQLException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.Semaphore;

import provimet.db.Exam;
import provimet.db.ExamRepository;

/**
 * Një Semaphore për çdo provim: numri i lejeve = numri i vendeve të lira.
 *
 * Kush do të ndryshojë regjistrimet e një provimi e merr Semaphore-in PARA transaksionit.
 * Prandaj kur Semaphore-i krijohet, asnjë ndryshim tjetër nuk është në vijim dhe numri
 * i lexuar nga databaza është i saktë. computeIfAbsent garanton që krijohet vetëm një herë.
 */
class SeatSemaphores {

    private final ExamRepository repository;
    private final ConcurrentMap<Long, Semaphore> byExam = new ConcurrentHashMap<>();

    SeatSemaphores(ExamRepository repository) {
        this.repository = repository;
    }

    Semaphore of(long examId) throws SQLException {
        try {
            return byExam.computeIfAbsent(examId, id -> new Semaphore(readFreeSeats(id)));
        } catch (UncheckedSqlException e) {
            throw e.sqlException;
        }
    }

    /** Pas ndryshimit të kapacitetit Semaphore-i rikrijohet. Thirret vetëm nën kyçin e shkrimit. */
    void reset(long examId) {
        byExam.remove(examId);
    }

    private int readFreeSeats(long examId) {
        try {
            Exam exam = repository.findExam(examId);
            return exam == null ? 0 : exam.freeSeats();
        } catch (SQLException e) {
            throw new UncheckedSqlException(e);
        }
    }

    /** Funksioni i computeIfAbsent nuk lejon SQLException. */
    private static class UncheckedSqlException extends RuntimeException {
        private static final long serialVersionUID = 1L;
        private final transient SQLException sqlException;

        UncheckedSqlException(SQLException e) {
            super(e);
            sqlException = e;
        }
    }
}
