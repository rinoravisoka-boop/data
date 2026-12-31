package provimet.logic;

import java.util.HashMap;
import java.util.Map;

/**
 * Bllokon përkohësisht një përdorues pas disa tentimeve të gabuara.
 * Shembull i {@code synchronized}: HashMap-i i zakonshëm mbrohet nga monitori i objektit.
 */
public class LoginGuard {

    private static final int MAX_FAILURES = 5;
    private static final long BLOCK_MS = 60_000;
    private static final int MAX_ENTRIES = 10_000;

    private record Attempts(int failures, long lastFailure) {
    }

    private final Map<String, Attempts> attempts = new HashMap<>();

    public synchronized boolean isBlocked(String username) {
        Attempts current = attempts.get(username);
        return current != null && current.failures() >= MAX_FAILURES && !expired(current);
    }

    public synchronized void failed(String username) {
        if (attempts.size() >= MAX_ENTRIES) {
            attempts.values().removeIf(LoginGuard::expired);
        }
        Attempts current = attempts.get(username);
        int failures = current == null || expired(current) ? 1 : current.failures() + 1;
        attempts.put(username, new Attempts(failures, System.currentTimeMillis()));
    }

    public synchronized void succeeded(String username) {
        attempts.remove(username);
    }

    private static boolean expired(Attempts a) {
        return System.currentTimeMillis() - a.lastFailure() > BLOCK_MS;
    }
}
