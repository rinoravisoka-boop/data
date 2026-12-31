package provimet.app;

/** Komandat e protokollit: kush ka të drejtë t'i thërrasë dhe sa argumente kërkojnë. */
enum Command {
    PING(Access.PUBLIC, 0),
    LOGIN(Access.PUBLIC, 2),              // përdoruesi, fjalëkalimi
    LOGOUT(Access.LOGGED_IN, 0),
    CHANGE_PASSWORD(Access.LOGGED_IN, 2), // i vjetri, i riu
    LIST_TERMS(Access.LOGGED_IN, 0),
    LIST_EXAMS(Access.LOGGED_IN, 1),      // ID e afatit, 0 = të gjitha
    REGISTER(Access.STUDENT, 1),          // ID e provimit
    UNREGISTER(Access.STUDENT, 1),        // ID e provimit
    CREATE_TERM(Access.ADMIN, 3),         // emri, hapja, mbyllja
    UPDATE_TERM(Access.ADMIN, 4),         // ID, emri, hapja, mbyllja
    OPEN_TERM(Access.ADMIN, 1),
    CLOSE_TERM(Access.ADMIN, 1),
    CREATE_EXAM(Access.ADMIN, 7),         // afati, lënda, profesori, salla, fillimi, minutat, kapaciteti
    UPDATE_EXAM(Access.ADMIN, 7),         // ID, lënda, profesori, salla, fillimi, minutat, kapaciteti
    DELETE_EXAM(Access.ADMIN, 1),
    EXAM_LIST(Access.ADMIN, 1),
    TERM_REPORT(Access.ADMIN, 1),
    LIST_STUDENTS(Access.ADMIN, 0),
    CREATE_STUDENT(Access.ADMIN, 4),      // përdoruesi, emri, indeksi, fjalëkalimi
    AUDIT_LOG(Access.ADMIN, 0),
    SERVER_STATUS(Access.ADMIN, 0);

    enum Access { PUBLIC, LOGGED_IN, STUDENT, ADMIN }

    final Access access;
    final int argCount;

    Command(Access access, int argCount) {
        this.access = access;
        this.argCount = argCount;
    }

    /** Kthen null për komandë të panjohur. */
    static Command parse(String name) {
        for (Command command : values()) {
            if (command.name().equals(name)) {
                return command;
            }
        }
        return null;
    }
}
