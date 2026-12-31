package provimet.app;

import java.sql.SQLException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;

import provimet.db.Exam;
import provimet.db.ExamRepository;
import provimet.db.PasswordHasher;
import provimet.db.Term;
import provimet.db.UserRepository;
import provimet.logic.ExamService;
import provimet.logic.LoginGuard;
import provimet.logic.ServiceException;
import provimet.net.Log;
import provimet.net.Request;
import provimet.net.RequestHandler;
import provimet.net.Response;
import provimet.net.Session;

/**
 * Integrimi: merr kërkesën nga rrjeti, kontrollon autorizimin, validon të dhënat dhe thërret logjikën.
 * Autorizimi bëhet këtu, në server; fshehja e butonave në GUI nuk është masë sigurie.
 */
public class RequestRouter implements RequestHandler {

    private static final int MIN_PASSWORD = 8;
    private static final String UNIQUE_VIOLATION = "23505";

    private final ExamService service;
    private final ExamRepository repository;
    private final UserRepository users;
    private final LoginGuard loginGuard = new LoginGuard();
    private volatile Consumer<String> events = code -> { };
    private volatile Supplier<String> status = () -> "";

    public RequestRouter(ExamService service, ExamRepository repository, UserRepository users) {
        this.service = service;
        this.repository = repository;
        this.users = users;
    }

    public void setEventPublisher(Consumer<String> publisher) {
        this.events = publisher;
    }

    public void setStatusSupplier(Supplier<String> supplier) {
        this.status = supplier;
    }

    @Override
    public Response handle(Session session, Request request) {
        try {
            Command command = Command.parse(request.command());
            if (command == null) {
                throw new ServiceException("UNKNOWN_COMMAND", "Komandë e panjohur");
            }
            authorize(session, command);
            if (request.args().size() != command.argCount) {
                throw new ServiceException("INVALID_DATA", command + " kërkon " + command.argCount + " argumente");
            }
            Response response = execute(session, command, request);
            if (command != Command.PING) {
                Log.info(session + " " + command + " -> OK");
            }
            return response;
        } catch (ServiceException e) {
            Log.info(session + " " + request.command() + " -> " + e.code());
            return Response.error(e.code(), e.getMessage());
        } catch (SQLException e) {
            Log.error(session + " " + request.command(), e);
            return Response.error("DATABASE_ERROR", "Gabim në databazë. Asnjë ndryshim nuk u ruajt.");
        }
    }

    private static void authorize(Session session, Command command) throws ServiceException {
        Session.User user = session.user();
        if (command.access == Command.Access.PUBLIC) {
            return;
        }
        if (user == null) {
            throw new ServiceException("NOT_LOGGED_IN", "Duhet të kyçesh së pari");
        }
        boolean allowed = switch (command.access) {
            case ADMIN -> user.isAdmin();
            case STUDENT -> !user.isAdmin();
            default -> true;
        };
        if (!allowed) {
            throw new ServiceException("FORBIDDEN", "Nuk ke të drejtë për këtë veprim");
        }
    }

    private Response execute(Session session, Command command, Request r) throws ServiceException, SQLException {
        Session.User user = session.user();
        return switch (command) {
            case PING -> Response.ok("PONG");
            case LOGIN -> login(session, r);
            case LOGOUT -> {
                session.logout();
                yield Response.ok("U çkyçe");
            }
            case CHANGE_PASSWORD -> changePassword(user, r.arg(0), r.arg(1));
            case LIST_TERMS -> Response.ok("", visibleTerms(user).stream().map(RequestRouter::termRow).toList());
            case LIST_EXAMS -> Response.ok("", examRows(user, id(r.arg(0))));
            case REGISTER -> {
                Exam exam = service.register(user.id(), user.username(), id(r.arg(0)));
                yield changed("U regjistrove në \"" + exam.subject() + "\"");
            }
            case UNREGISTER -> {
                Exam exam = service.unregister(user.id(), user.username(), id(r.arg(0)));
                yield changed("U çregjistrove nga \"" + exam.subject() + "\"");
            }
            case CREATE_TERM -> created("Afati u krijua", service.createTerm(
                    text(r.arg(0), "Emri", 100), date(r.arg(1)), date(r.arg(2)), user.username()));
            case UPDATE_TERM -> {
                service.updateTerm(id(r.arg(0)), text(r.arg(1), "Emri", 100), date(r.arg(2)), date(r.arg(3)),
                        user.username());
                yield changed("Afati u ndryshua");
            }
            case OPEN_TERM -> {
                service.openTerm(id(r.arg(0)), user.username());
                yield changed("Afati u hap për regjistrim");
            }
            case CLOSE_TERM -> {
                service.closeTerm(id(r.arg(0)), user.username());
                yield changed("Afati u mbyll. Listat janë përfundimtare.");
            }
            case CREATE_EXAM -> created("Provimi u krijua",
                    service.createExam(exam(0, id(r.arg(0)), r), user.username()));
            case UPDATE_EXAM -> {
                service.updateExam(exam(id(r.arg(0)), 0, r), user.username());
                yield changed("Provimi u ndryshua");
            }
            case DELETE_EXAM -> {
                service.deleteExam(id(r.arg(0)), user.username());
                yield changed("Provimi u fshi");
            }
            case EXAM_LIST -> examList(id(r.arg(0)));
            case TERM_REPORT -> termReport(id(r.arg(0)));
            case LIST_STUDENTS -> Response.ok("", users.students());
            case CREATE_STUDENT -> createStudent(r, user);
            case AUDIT_LOG -> Response.ok("", repository.auditLog());
            case SERVER_STATUS -> Response.ok(status.get());
        };
    }

    private Response changed(String message) {
        events.accept("CHANGED");
        return Response.ok(message);
    }

    private Response created(String message, long id) {
        events.accept("CHANGED");
        return Response.ok(message, List.of(List.of(String.valueOf(id))));
    }

    // ---------- Llogaritë ----------

    private Response login(Session session, Request r) throws ServiceException, SQLException {
        String username = r.arg(0).trim().toLowerCase();
        if (username.isEmpty() || username.length() > 40) {
            throw new ServiceException("LOGIN_FAILED", "Përdoruesi ose fjalëkalimi është i gabuar");
        }
        if (loginGuard.isBlocked(username)) {
            throw new ServiceException("LOGIN_BLOCKED", "Shumë tentime të gabuara. Provo përsëri pas një minute.");
        }
        UserRepository.Account account = users.findByUsername(username);
        if (!PasswordHasher.verify(r.arg(1), account == null ? null : account.passwordHash())) {
            loginGuard.failed(username);
            repository.audit(username, "KYÇJE_E_DËSHTUAR", session.address());
            throw new ServiceException("LOGIN_FAILED", "Përdoruesi ose fjalëkalimi është i gabuar");
        }
        loginGuard.succeeded(username);
        session.login(new Session.User(account.id(), account.username(), account.fullName(), account.role()));
        return Response.ok("Mirë se erdhe, " + account.fullName(), List.of(List.of(
                String.valueOf(account.id()), account.username(), account.fullName(), account.role())));
    }

    private Response changePassword(Session.User user, String oldPassword, String newPassword)
            throws ServiceException, SQLException {
        if (!PasswordHasher.verify(oldPassword, users.findByUsername(user.username()).passwordHash())) {
            throw new ServiceException("LOGIN_FAILED", "Fjalëkalimi aktual është i gabuar");
        }
        users.updatePassword(user.id(), PasswordHasher.hash(password(newPassword)));
        repository.audit(user.username(), "NDRYSHIM_FJALËKALIMI", "");
        return Response.ok("Fjalëkalimi u ndryshua");
    }

    private Response createStudent(Request r, Session.User admin) throws ServiceException, SQLException {
        String username = r.arg(0).trim().toLowerCase();
        if (!username.matches("[a-z0-9._-]{3,40}")) {
            throw new ServiceException("INVALID_DATA",
                    "Përdoruesi duhet të ketë 3-40 shenja: shkronja pa ë/ç, numra, pikë ose vizë");
        }
        String fullName = text(r.arg(1), "Emri", 100);
        String indexNo = text(r.arg(2), "Numri i indeksit", 20);
        try {
            users.insert(username, fullName, indexNo, "STUDENT", PasswordHasher.hash(password(r.arg(3))));
        } catch (SQLException e) {
            if (UNIQUE_VIOLATION.equals(e.getSQLState())) {
                throw new ServiceException("INVALID_DATA", "Përdoruesi ose numri i indeksit ekziston");
            }
            throw e;
        }
        repository.audit(admin.username(), "KRIJIM_STUDENTI", username);
        return changed("Studenti u shtua");
    }

    // ---------- Listat dhe raportet ----------

    /** Studentët nuk i shohin afatet që administrata ende po i përgatit. */
    private List<Term> visibleTerms(Session.User user) throws SQLException {
        return service.terms().stream()
                .filter(term -> user.isAdmin() || !term.status().equals(Term.PLANNED)).toList();
    }

    private static List<String> termRow(Term t) {
        return List.of(String.valueOf(t.id()), t.name(), t.regOpen().toString(), t.regClose().toString(), t.status());
    }

    /**
     * Kolonat: 0 ID, 1 ID e afatit, 2 afati, 3 lënda, 4 profesori, 5 salla, 6 fillimi, 7 minutat,
     * 8 kapaciteti, 9 të regjistruar, 10 "1" nëse studenti është i regjistruar, 11 gjendja e afatit.
     */
    private List<List<String>> examRows(Session.User user, long termId) throws SQLException {
        Set<Long> mine = new HashSet<>(repository.registeredExamIds(user.id()));
        List<List<String>> rows = new ArrayList<>();
        for (Term term : visibleTerms(user)) {
            if (termId != 0 && term.id() != termId) {
                continue;
            }
            for (Exam e : service.examsOfTerm(term.id())) {
                rows.add(List.of(String.valueOf(e.id()), String.valueOf(term.id()), term.name(), e.subject(),
                        e.professor(), e.room(), e.start().toString(), String.valueOf(minutes(e)),
                        String.valueOf(e.capacity()), String.valueOf(e.registered()),
                        mine.contains(e.id()) ? "1" : "0", term.status()));
            }
        }
        return rows;
    }

    private static long minutes(Exam e) {
        return Duration.between(e.start(), e.end()).toMinutes();
    }

    /** Mesazhi tregon nëse lista është përfundimtare; kolonat: indeksi, emri, koha e regjistrimit. */
    private Response examList(long examId) throws ServiceException, SQLException {
        Exam exam = service.requireExam(examId);
        Term term = service.requireTerm(exam.termId());
        String kind = term.status().equals(Term.CLOSED) ? "LISTA PËRFUNDIMTARE" : "LISTA E PËRKOHSHME";
        return Response.ok(kind + ": " + exam.subject(), repository.studentsOfExam(examId));
    }

    /** Kolonat: lënda, profesori, salla, fillimi, kapaciteti, të regjistruar, të lira, plotësimi në %. */
    private Response termReport(long termId) throws ServiceException, SQLException {
        Term term = service.requireTerm(termId);
        List<List<String>> rows = new ArrayList<>();
        int capacity = 0;
        int registered = 0;
        for (Exam e : service.examsOfTerm(termId)) {
            capacity += e.capacity();
            registered += e.registered();
            rows.add(List.of(e.subject(), e.professor(), e.room(), e.start().toString(),
                    String.valueOf(e.capacity()), String.valueOf(e.registered()),
                    String.valueOf(e.freeSeats()), percent(e.registered(), e.capacity())));
        }
        return Response.ok(term.name() + " (" + term.status() + "): " + rows.size() + " provime, " + capacity
                + " vende, " + registered + " regjistrime, plotësimi " + percent(registered, capacity), rows);
    }

    private static String percent(int part, int whole) {
        return (whole == 0 ? 0 : Math.round(100.0 * part / whole)) + "%";
    }

    // ---------- Validimi ----------

    private static Exam exam(long id, long termId, Request r) throws ServiceException {
        LocalDateTime start = date(r.arg(4));
        int minutes = number(r.arg(5), "Kohëzgjatja", 10, 600);
        return new Exam(id, termId, text(r.arg(1), "Lënda", 100), text(r.arg(2), "Profesori", 100),
                text(r.arg(3), "Salla", 40), start, start.plusMinutes(minutes),
                number(r.arg(6), "Kapaciteti", 1, 1000), 0);
    }

    private static long id(String value) throws ServiceException {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            throw new ServiceException("INVALID_DATA", "ID e pavlefshme");
        }
    }

    private static int number(String value, String field, int min, int max) throws ServiceException {
        try {
            int number = Integer.parseInt(value.trim());
            if (number >= min && number <= max) {
                return number;
            }
        } catch (NumberFormatException e) {
            // Trajtohet më poshtë njësoj si numri jashtë kufijve.
        }
        throw new ServiceException("INVALID_DATA", field + " duhet të jetë numër nga " + min + " deri në " + max);
    }

    private static String text(String value, String field, int maxLength) throws ServiceException {
        String text = value.trim();
        if (text.isEmpty() || text.length() > maxLength) {
            throw new ServiceException("INVALID_DATA", field + " duhet të ketë 1-" + maxLength + " shenja");
        }
        return text;
    }

    private static String password(String value) throws ServiceException {
        if (value.length() < MIN_PASSWORD || value.length() > 100) {
            throw new ServiceException("INVALID_DATA",
                    "Fjalëkalimi duhet të ketë të paktën " + MIN_PASSWORD + " shenja");
        }
        return value;
    }

    private static LocalDateTime date(String value) throws ServiceException {
        try {
            LocalDateTime date = LocalDateTime.parse(value.trim()).truncatedTo(ChronoUnit.MINUTES);
            if (date.getYear() >= 2000 && date.getYear() <= 2100) {
                return date;
            }
        } catch (DateTimeParseException e) {
            // Trajtohet më poshtë njësoj si viti jashtë kufijve.
        }
        throw new ServiceException("INVALID_DATA", "Datë e pavlefshme");
    }
}
