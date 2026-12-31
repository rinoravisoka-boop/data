package provimet.logic;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.Semaphore;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

import provimet.db.Exam;
import provimet.db.ExamRepository;
import provimet.db.Term;

/**
 * Rregullat e biznesit dhe sinkronizimi. Metodat thirren njëkohësisht nga thread-et e serverit.
 *
 * Kyçet merren gjithmonë në këtë renditje, prandaj nuk ka deadlock:
 * <ol>
 *   <li>{@code rules}: regjistrimet marrin kyçin e leximit (shumë njëkohësisht), administrata
 *       kyçin e shkrimit (vetëm një). Kështu afati nuk mbyllet në mes të një regjistrimi.</li>
 *   <li>{@code studentLocks}: dy kërkesa të të njëjtit student kryhen njëra pas tjetrës.</li>
 *   <li>Semaphore i provimit: merret me tryAcquire(), pra pa pritur.</li>
 *   <li>Transaksioni në databazë.</li>
 * </ol>
 */
public class ExamService {

    private static final int STUDENT_LOCKS = 64;
    private static final int MAX_CAPACITY = 1000;

    private final ExamRepository repository;
    private final SeatSemaphores seats;
    private final ReentrantReadWriteLock rules = new ReentrantReadWriteLock(true);
    private final Lock[] studentLocks = new Lock[STUDENT_LOCKS];

    public ExamService(ExamRepository repository) {
        this.repository = repository;
        this.seats = new SeatSemaphores(repository);
        for (int i = 0; i < STUDENT_LOCKS; i++) {
            studentLocks[i] = new ReentrantLock();
        }
    }

    private Lock lockOf(long studentId) {
        return studentLocks[(int) (studentId % STUDENT_LOCKS)];
    }

    // ---------- Regjistrimi dhe çregjistrimi ----------

    public Exam register(long studentId, String username, long examId) throws ServiceException, SQLException {
        rules.readLock().lock();
        try {
            Lock studentLock = lockOf(studentId);
            studentLock.lock();
            try {
                Exam exam = openExam(examId);
                if (repository.isRegistered(studentId, examId)) {
                    throw new ServiceException("ALREADY_REGISTERED", "Je i regjistruar tashmë në këtë provim");
                }
                Exam conflict = repository.findStudentConflict(studentId, exam);
                if (conflict != null) {
                    throw new ServiceException("TIME_CONFLICT",
                            "Në të njëjtën kohë ke provimin \"" + conflict.subject() + "\"");
                }
                takeSeat(studentId, username, exam);
                return exam;
            } finally {
                studentLock.unlock();
            }
        } finally {
            rules.readLock().unlock();
        }
    }

    /** Vendi rezervohet në Semaphore, pastaj ruhet në databazë. Nëse ruajtja dështon, leja kthehet. */
    private void takeSeat(long studentId, String username, Exam exam) throws ServiceException, SQLException {
        Semaphore freeSeats = seats.of(exam.id());
        if (!freeSeats.tryAcquire()) {
            throw noSeats();
        }
        boolean saved = false;
        try {
            saved = repository.insertRegistration(studentId, exam, username);
        } finally {
            if (!saved) {
                freeSeats.release();
            }
        }
        if (!saved) {
            throw noSeats();
        }
    }

    private static ServiceException noSeats() {
        return new ServiceException("EXAM_FULL", "Nuk ka më vende të lira në këtë provim");
    }

    public Exam unregister(long studentId, String username, long examId) throws ServiceException, SQLException {
        rules.readLock().lock();
        try {
            Lock studentLock = lockOf(studentId);
            studentLock.lock();
            try {
                Exam exam = openExam(examId);
                Semaphore freeSeats = seats.of(examId);
                if (!repository.deleteRegistration(studentId, exam, username)) {
                    throw new ServiceException("NOT_REGISTERED", "Nuk je i regjistruar në këtë provim");
                }
                freeSeats.release();
                return exam;
            } finally {
                studentLock.unlock();
            }
        } finally {
            rules.readLock().unlock();
        }
    }

    private Exam openExam(long examId) throws ServiceException, SQLException {
        Exam exam = requireExam(examId);
        Term term = requireTerm(exam.termId());
        LocalDateTime now = LocalDateTime.now();
        if (!term.status().equals(Term.OPEN) || now.isBefore(term.regOpen()) || now.isAfter(term.regClose())) {
            throw new ServiceException("TERM_CLOSED", "Regjistrimi për këtë afat nuk është i hapur");
        }
        return exam;
    }

    // ---------- Administrimi i afateve ----------

    public long createTerm(String name, LocalDateTime open, LocalDateTime close, String user)
            throws ServiceException, SQLException {
        checkWindow(open, close);
        rules.writeLock().lock();
        try {
            checkTermName(0, name);
            return repository.insertTerm(name, open, close, user);
        } finally {
            rules.writeLock().unlock();
        }
    }

    public void updateTerm(long id, String name, LocalDateTime open, LocalDateTime close, String user)
            throws ServiceException, SQLException {
        checkWindow(open, close);
        rules.writeLock().lock();
        try {
            requireNotClosed(requireTerm(id));
            checkTermName(id, name);
            for (Exam exam : repository.examsOfTerm(id)) {
                if (!exam.start().isAfter(close)) {
                    throw new ServiceException("INVALID_DATA",
                            "Regjistrimi duhet të mbyllet para provimit \"" + exam.subject() + "\"");
                }
            }
            repository.updateTerm(id, name, open, close, user);
        } finally {
            rules.writeLock().unlock();
        }
    }

    public void openTerm(long id, String user) throws ServiceException, SQLException {
        rules.writeLock().lock();
        try {
            Term term = requireTerm(id);
            if (!term.status().equals(Term.PLANNED)) {
                throw new ServiceException("INVALID_STATE", "Hapet vetëm një afat i planifikuar");
            }
            if (!term.regClose().isAfter(LocalDateTime.now())) {
                throw new ServiceException("INVALID_STATE", "Data e mbylljes ka kaluar; ndryshoje afatin para hapjes");
            }
            repository.setTermStatus(term, Term.OPEN, user);
        } finally {
            rules.writeLock().unlock();
        }
    }

    /** Mbyllja i bën listat përfundimtare: pas saj nuk lejohet asnjë ndryshim. */
    public void closeTerm(long id, String user) throws ServiceException, SQLException {
        rules.writeLock().lock();
        try {
            Term term = requireTerm(id);
            if (!term.status().equals(Term.OPEN)) {
                throw new ServiceException("INVALID_STATE", "Mbyllet vetëm një afat i hapur");
            }
            repository.setTermStatus(term, Term.CLOSED, user);
        } finally {
            rules.writeLock().unlock();
        }
    }

    /** Mbyll afatet e skaduara. @return true nëse u mbyll të paktën një */
    public boolean closeExpiredTerms() throws SQLException {
        rules.writeLock().lock();
        try {
            boolean changed = false;
            for (Term term : repository.terms()) {
                if (term.status().equals(Term.OPEN) && term.regClose().isBefore(LocalDateTime.now())) {
                    repository.setTermStatus(term, Term.CLOSED, "sistemi");
                    changed = true;
                }
            }
            return changed;
        } finally {
            rules.writeLock().unlock();
        }
    }

    // ---------- Administrimi i provimeve ----------

    public long createExam(Exam exam, String user) throws ServiceException, SQLException {
        rules.writeLock().lock();
        try {
            checkExam(exam);
            return repository.insertExam(exam, user);
        } finally {
            rules.writeLock().unlock();
        }
    }

    /** Afati i provimit nuk ndryshohet; {@code changed.termId()} dhe {@code registered()} injorohen. */
    public void updateExam(Exam changed, String user) throws ServiceException, SQLException {
        rules.writeLock().lock();
        try {
            Exam old = requireExam(changed.id());
            Exam exam = new Exam(old.id(), old.termId(), changed.subject(), changed.professor(), changed.room(),
                    changed.start(), changed.end(), changed.capacity(), old.registered());
            checkExam(exam);
            if (exam.capacity() < old.registered()) {
                throw new ServiceException("INVALID_DATA",
                        "Janë regjistruar " + old.registered() + " studentë; kapaciteti nuk mund të jetë më i vogël");
            }
            boolean moved = !exam.start().equals(old.start()) || !exam.end().equals(old.end());
            if (moved && old.registered() > 0) {
                throw new ServiceException("INVALID_STATE", "Orari nuk ndryshohet kur ka studentë të regjistruar");
            }
            repository.updateExam(exam, user);
            seats.reset(exam.id());
        } finally {
            rules.writeLock().unlock();
        }
    }

    public void deleteExam(long id, String user) throws ServiceException, SQLException {
        rules.writeLock().lock();
        try {
            Exam exam = requireExam(id);
            requireNotClosed(requireTerm(exam.termId()));
            if (exam.registered() > 0) {
                throw new ServiceException("INVALID_STATE", "Provimi ka studentë të regjistruar dhe nuk fshihet");
            }
            repository.deleteExam(exam, user);
            seats.reset(id);
        } finally {
            rules.writeLock().unlock();
        }
    }

    // ---------- Leximet ----------

    public List<Term> terms() throws SQLException {
        return repository.terms();
    }

    public List<Exam> examsOfTerm(long termId) throws SQLException {
        return repository.examsOfTerm(termId);
    }

    public Exam requireExam(long id) throws ServiceException, SQLException {
        Exam exam = repository.findExam(id);
        if (exam == null) {
            throw new ServiceException("NOT_FOUND", "Provimi nuk ekziston");
        }
        return exam;
    }

    public Term requireTerm(long id) throws ServiceException, SQLException {
        Term term = repository.findTerm(id);
        if (term == null) {
            throw new ServiceException("NOT_FOUND", "Afati nuk ekziston");
        }
        return term;
    }

    // ---------- Kontrollet ----------

    private static void checkWindow(LocalDateTime open, LocalDateTime close) throws ServiceException {
        if (!open.isBefore(close)) {
            throw new ServiceException("INVALID_DATA", "Hapja duhet të jetë para mbylljes");
        }
    }

    private void checkTermName(long id, String name) throws ServiceException, SQLException {
        for (Term term : repository.terms()) {
            if (term.id() != id && term.name().equalsIgnoreCase(name)) {
                throw new ServiceException("INVALID_DATA", "Ekziston një afat me këtë emër");
            }
        }
    }

    private static void requireNotClosed(Term term) throws ServiceException {
        if (term.status().equals(Term.CLOSED)) {
            throw new ServiceException("INVALID_STATE", "Afati është mbyllur dhe listat janë përfundimtare");
        }
    }

    private void checkExam(Exam exam) throws ServiceException, SQLException {
        Term term = requireTerm(exam.termId());
        requireNotClosed(term);
        if (exam.capacity() < 1 || exam.capacity() > MAX_CAPACITY) {
            throw new ServiceException("INVALID_DATA", "Kapaciteti duhet të jetë nga 1 deri në " + MAX_CAPACITY);
        }
        if (!exam.start().isBefore(exam.end())) {
            throw new ServiceException("INVALID_DATA", "Kohëzgjatja duhet të jetë pozitive");
        }
        if (!exam.start().isAfter(term.regClose())) {
            throw new ServiceException("INVALID_DATA", "Provimi duhet të mbahet pas mbylljes së regjistrimit");
        }
        Exam conflict = repository.findRoomConflict(exam);
        if (conflict != null) {
            throw new ServiceException("ROOM_CONFLICT",
                    exam.room() + " është e zënë nga \"" + conflict.subject() + "\" në këtë kohë");
        }
    }
}
