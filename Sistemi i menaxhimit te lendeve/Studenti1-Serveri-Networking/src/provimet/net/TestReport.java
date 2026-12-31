package provimet.net;

/** Ndihmës i vogël për testet: shtyp KALOI/DËSHTOI dhe numëron rezultatet. */
public class TestReport {
    private int passed;
    private int failed;

    public void check(String name, boolean condition) {
        if (condition) {
            passed++;
        } else {
            failed++;
        }
        System.out.println((condition ? "  [KALOI]   " : "  [DËSHTOI] ") + name);
    }

    public void expect(String name, String expectedCode, Response actual) {
        boolean same = expectedCode.equals(actual.code());
        check(name + (same ? "" : " (pritej " + expectedCode + ", erdhi " + actual.code()
                + ": " + actual.message() + ")"), same);
    }

    /** Shtyp përmbledhjen dhe kthen kodin e daljes së programit. */
    public int finish() {
        System.out.println();
        System.out.println((failed == 0 ? "REZULTATI: KALOI" : "REZULTATI: DËSHTOI")
                + " (" + passed + " kaluan, " + failed + " dështuan)");
        return failed == 0 ? 0 : 1;
    }
}
