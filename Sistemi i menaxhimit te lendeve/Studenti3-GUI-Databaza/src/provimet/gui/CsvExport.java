package provimet.gui;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;

/** Ruan një tabelë si CSV që hapet drejtpërdrejt në Excel. */
final class CsvExport {

    private CsvExport() {
    }

    static void write(Path file, String title, List<String> headers, List<List<String>> rows) throws IOException {
        try (BufferedWriter out = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            out.write('\uFEFF'); // BOM: Excel e njeh UTF-8 dhe i shfaq saktë ë dhe ç.
            out.write(cell(title) + "\r\n" + line(headers));
            for (List<String> row : rows) {
                out.write(line(row));
            }
        }
    }

    private static String line(List<String> cells) {
        return cells.stream().map(CsvExport::cell).collect(Collectors.joining(";")) + "\r\n";
    }

    /** Thonjëzat dyfishohen; apostrofi pengon Excel-in ta ekzekutojë tekstin si formulë. */
    private static String cell(String value) {
        String safe = !value.isEmpty() && "=+-@".indexOf(value.charAt(0)) >= 0 ? "'" + value : value;
        return "\"" + safe.replace("\"", "\"\"") + "\"";
    }
}
