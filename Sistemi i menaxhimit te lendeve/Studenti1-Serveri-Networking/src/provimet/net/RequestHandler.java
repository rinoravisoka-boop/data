package provimet.net;

/**
 * Kufiri mes rrjetit dhe logjikës. Shtresa e rrjetit nuk di asgjë për provimet:
 * ajo vetëm ia dorëzon kërkesën këtij objekti dhe ia kthen përgjigjen klientit.
 * Thirret njëkohësisht nga shumë thread-e.
 */
public interface RequestHandler {
    Response handle(Session session, Request request);
}
