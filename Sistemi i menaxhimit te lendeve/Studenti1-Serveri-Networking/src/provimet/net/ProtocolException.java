package provimet.net;

import java.io.IOException;

/**
 * Mesazh që nuk e respekton protokollin.
 * Kur {@code fatal} është true, kufijtë e mesazheve kanë humbur dhe lidhja duhet mbyllur;
 * përndryshe vetëm mesazhi refuzohet dhe lidhja vazhdon.
 */
public class ProtocolException extends IOException {
    private static final long serialVersionUID = 1L;
    private final boolean fatal;

    public ProtocolException(String message, boolean fatal) {
        super(message);
        this.fatal = fatal;
    }

    public boolean isFatal() {
        return fatal;
    }
}
