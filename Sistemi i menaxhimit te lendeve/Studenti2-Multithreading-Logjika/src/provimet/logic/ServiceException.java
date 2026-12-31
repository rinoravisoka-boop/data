package provimet.logic;

/** Shkelje e një rregulli të biznesit. Kodi përdoret nga programi, mesazhi i shfaqet përdoruesit. */
public class ServiceException extends Exception {
    private static final long serialVersionUID = 1L;
    private final String code;

    public ServiceException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
