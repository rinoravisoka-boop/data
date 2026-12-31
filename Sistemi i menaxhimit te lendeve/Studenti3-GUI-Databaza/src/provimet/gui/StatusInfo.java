package provimet.gui;

/** Pamja e dialogut për çdo kod gabimi të protokollit. Mesazhi kryesor vjen gjithmonë nga serveri. */
record StatusInfo(String code, String tone, String icon, String title, String advice) {

    static final String DISCONNECTED = "DISCONNECTED";
    static final String NO_REPLY = "NO_REPLY";

    static StatusInfo of(String code) {
        return switch (code) {
            case "EXAM_FULL" -> new StatusInfo(code, "amber", Icons.WARNING, "Provimi është plot",
                    "Nëse dikush çregjistrohet, vendi i lirë shfaqet këtu vetvetiu.");
            case "ALREADY_REGISTERED" -> new StatusInfo(code, "teal", Icons.INFO, "Regjistrim i dyfishtë",
                    "Regjistrimi yt i parë është i ruajtur dhe vlen.");
            case "NOT_REGISTERED" -> new StatusInfo(code, "teal", Icons.INFO, "Nuk ka çka të çregjistrohet", "");
            case "TIME_CONFLICT" -> new StatusInfo(code, "amber", Icons.CALENDAR, "Oraret përplasen",
                    "Për ta zgjedhur këtë provim, çregjistrohu së pari nga tjetri.");
            case "ROOM_CONFLICT" -> new StatusInfo(code, "amber", Icons.CALENDAR, "Salla është e zënë", "");
            case "TERM_CLOSED" -> new StatusInfo(code, "amber", Icons.LOCK, "Regjistrimi është i mbyllur", "");
            case "FORBIDDEN", "NOT_LOGGED_IN" -> new StatusInfo(code, "danger", Icons.LOCK, "Veprim i paautorizuar",
                    "Kyçu me një llogari që e ka këtë të drejtë.");
            case DISCONNECTED -> new StatusInfo(code, "danger", Icons.OFFLINE, "U shkëpute nga serveri",
                    "Kontrollo rrjetin dhe a është i ndezur serveri, pastaj kyçu përsëri.");
            case NO_REPLY -> new StatusInfo(code, "danger", Icons.OFFLINE, "Pa përgjigje nga serveri",
                    "Shiko gjendjen në listë para se ta përsëritësh veprimin.");
            default -> new StatusInfo(code, "amber", Icons.WARNING, "Veprimi nuk u krye", "");
        };
    }
}
