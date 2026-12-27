package edu.sit.tutoring.util;

import java.util.ArrayList;
import java.util.List;

/** Turns a list of values into one CSV line, and a CSV line back into values. */
public final class CsvUtil {

    private static final char DELIMITER = ',';
    private static final char QUOTE = '"';

    private CsvUtil() {
    }

    public static String formatLine(List<String> fields) {
        StringBuilder line = new StringBuilder();
        for (int i = 0; i < fields.size(); i++) {
            if (i > 0) {
                line.append(DELIMITER);
            }
            line.append(escape(fields.get(i)));
        }
        return line.toString();
    }

    public static List<String> parseLine(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean insideQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char current = line.charAt(i);
            if (insideQuotes) {
                if (current != QUOTE) {
                    field.append(current);
                } else if (i + 1 < line.length() && line.charAt(i + 1) == QUOTE) {
                    field.append(QUOTE);
                    i++;
                } else {
                    insideQuotes = false;
                }
            } else if (current == QUOTE) {
                if (field.isEmpty()) {
                    insideQuotes = true;
                } else {
                    field.append(QUOTE);
                }
            } else if (current == DELIMITER) {
                fields.add(field.toString());
                field.setLength(0);
            } else {
                field.append(current);
            }
        }

        fields.add(field.toString());
        return fields;
    }

    private static String escape(String value) {
        String field = value == null ? "" : value;
        field = field.replace("\r\n", " ")
                .replace('\r', ' ')
                .replace('\n', ' ');

        boolean needsQuotes = field.indexOf(DELIMITER) >= 0 || field.indexOf(QUOTE) >= 0;
        if (!needsQuotes) {
            return field;
        }
        return QUOTE + field.replace("\"", "\"\"") + QUOTE;
    }
}
