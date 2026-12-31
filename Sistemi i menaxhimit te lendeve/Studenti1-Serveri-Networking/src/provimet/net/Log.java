package provimet.net;

import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/** Regjistri në konsolë. Emri i thread-it shfaqet që paralelizmi të duket gjatë demonstrimit. */
public final class Log {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss.SSS");

    private Log() {
    }

    /** Konsola e Windows-it nuk përdor gjithmonë UTF-8; kjo i ruan shkronjat ë dhe ç. */
    public static void useUtf8() {
        System.setOut(new PrintStream(new FileOutputStream(FileDescriptor.out), true, StandardCharsets.UTF_8));
        System.setErr(new PrintStream(new FileOutputStream(FileDescriptor.err), true, StandardCharsets.UTF_8));
    }

    public static void info(String message) {
        System.out.println(LocalTime.now().format(TIME) + " [" + Thread.currentThread().getName() + "] " + message);
    }

    public static void error(String message, Throwable cause) {
        info("GABIM: " + message + " (" + cause + ")");
    }
}
