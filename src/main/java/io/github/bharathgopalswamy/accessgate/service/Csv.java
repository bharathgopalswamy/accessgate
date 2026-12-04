package io.github.bharathgopalswamy.accessgate.service;

import java.util.List;
import java.util.stream.Collectors;

/** Minimal CSV writer (RFC 4180) that also stops spreadsheet formula injection. */
public final class Csv {

    private Csv() {
    }

    public static String row(List<?> cells) {
        return cells.stream().map(Csv::cell).collect(Collectors.joining(",")) + "\r\n";
    }

    static String cell(Object value) {
        if (value == null) {
            return "";
        }
        String s = value.toString();
        // A cell starting with one of these can run as a formula when the file is opened in Excel.
        if (!s.isEmpty() && "=+-@\t\r".indexOf(s.charAt(0)) >= 0) {
            s = "'" + s;
        }
        if (s.contains(",") || s.contains("\"") || s.contains("\n") || s.contains("\r")) {
            s = "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }
}
