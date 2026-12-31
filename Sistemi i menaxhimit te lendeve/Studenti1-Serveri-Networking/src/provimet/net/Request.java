package provimet.net;

import java.util.List;

/** Një kërkesë nga klienti: numri rendor, komanda dhe argumentet. */
public record Request(int id, String command, List<String> args) {

    public Request {
        args = List.copyOf(args);
    }

    public String arg(int index) {
        return args.get(index);
    }
}
