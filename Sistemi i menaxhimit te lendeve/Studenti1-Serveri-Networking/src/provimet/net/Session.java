package provimet.net;

/** Gjendja e një klienti të lidhur. Përdoret vetëm nga thread-i që i shërben atij klienti. */
public class Session {

    /** Përdoruesi i kyçur; roli është "ADMIN" ose "STUDENT". */
    public record User(long id, String username, String fullName, String role) {
        public boolean isAdmin() {
            return "ADMIN".equals(role);
        }
    }

    private final int clientNumber;
    private final String address;
    private volatile User user;

    public Session(int clientNumber, String address) {
        this.clientNumber = clientNumber;
        this.address = address;
    }

    public User user() {
        return user;
    }

    public void login(User newUser) {
        this.user = newUser;
    }

    public void logout() {
        this.user = null;
    }

    public String address() {
        return address;
    }

    @Override
    public String toString() {
        User current = user;
        return "Klienti #" + clientNumber + " [" + address + (current == null ? "" : ", " + current.username()) + "]";
    }
}
