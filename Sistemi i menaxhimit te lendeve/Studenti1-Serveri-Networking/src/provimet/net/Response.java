package provimet.net;

import java.util.List;

/**
 * Përgjigje e serverit (OK ose ERROR) ose njoftim i dërguar pa u kërkuar (EVENT, id = 0).
 * Të dhënat kthehen gjithmonë si tabelë: një listë rreshtash me tekste.
 */
public record Response(int id, Status status, String code, String message, List<List<String>> rows) {

    public enum Status { OK, ERROR, EVENT }

    public static Response ok(String message) {
        return new Response(0, Status.OK, "OK", message, List.of());
    }

    public static Response ok(String message, List<List<String>> rows) {
        return new Response(0, Status.OK, "OK", message, rows);
    }

    public static Response error(String code, String message) {
        return new Response(0, Status.ERROR, code, message, List.of());
    }

    public static Response event(String code) {
        return new Response(0, Status.EVENT, code, "", List.of());
    }

    /** Përgjigjja mban të njëjtin numër si kërkesa, që klienti t'i çiftojë. */
    public Response withId(int newId) {
        return new Response(newId, status, code, message, rows);
    }

    public boolean isOk() {
        return status == Status.OK;
    }
}
