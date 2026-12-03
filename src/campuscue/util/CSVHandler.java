package campuscue.util;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * RFC-4180 style CSV reader/writer.
 * <p>
 * Handles commas, double quotes and line breaks inside fields, which a naive
 * {@code line.split(",")} cannot. Fields containing a special character are
 * wrapped in quotes and embedded quotes are doubled ({@code "} becomes {@code ""}).
 */
public final class CSVHandler {

    private CSVHandler() {
        // utility class
    }

    /** Escapes one field for writing. {@code null} is written as an empty field. */
    public static String escape(String field) {
        if (field == null) {
            return "";
        }
        boolean mustQuote = field.contains(",") || field.contains("\"")
                || field.contains("\n") || field.contains("\r")
                || (!field.isEmpty() && (Character.isWhitespace(field.charAt(0))
                || Character.isWhitespace(field.charAt(field.length() - 1))));
        if (!mustQuote) {
            return field;
        }
        return "\"" + field.replace("\"", "\"\"") + "\"";
    }

    /** Builds one CSV line (without the trailing line separator). */
    public static String toLine(List<String> fields) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < fields.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(escape(fields.get(i)));
        }
        return sb.toString();
    }

    public static String toLine(String... fields) {
        return toLine(Arrays.asList(fields));
    }

    /** Builds the full text of a CSV file, header first, using CRLF line endings. */
    public static String toCsv(String[] header, List<List<String>> records) {
        StringBuilder sb = new StringBuilder();
        sb.append(toLine(header)).append("\r\n");
        for (List<String> record : records) {
            sb.append(toLine(record)).append("\r\n");
        }
        return sb.toString();
    }

    /**
     * Parses all records from the reader. Blank lines are skipped. A leading
     * UTF-8 byte order mark (added by Excel) is ignored. The parser is lenient:
     * an unterminated quote consumes the rest of the input as one field, and the
     * repository's column-count validation then rejects that record.
     */
    public static List<List<String>> parse(Reader reader) throws IOException {
        List<List<String>> records = new ArrayList<>();
        List<String> current = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean inQuotes = false;
        boolean fieldStarted = false;
        boolean first = true;

        int c;
        while ((c = reader.read()) != -1) {
            char ch = (char) c;
            if (first) {
                first = false;
                if (ch == '﻿') {
                    continue;
                }
            }
            if (inQuotes) {
                if (ch == '"') {
                    reader.mark(1);
                    int next = reader.read();
                    if (next == '"') {
                        field.append('"');
                    } else {
                        inQuotes = false;
                        if (next != -1) {
                            reader.reset();
                        }
                    }
                } else {
                    field.append(ch);
                }
                continue;
            }
            switch (ch) {
                case '"':
                    if (!fieldStarted && field.length() == 0) {
                        inQuotes = true;
                        fieldStarted = true;
                    } else {
                        field.append(ch); // stray quote inside an unquoted field
                    }
                    break;
                case ',':
                    current.add(field.toString());
                    field.setLength(0);
                    fieldStarted = false;
                    break;
                case '\r':
                    reader.mark(1);
                    int next = reader.read();
                    if (next != '\n' && next != -1) {
                        reader.reset();
                    }
                    endRecord(records, current, field);
                    current = new ArrayList<>();
                    fieldStarted = false;
                    break;
                case '\n':
                    endRecord(records, current, field);
                    current = new ArrayList<>();
                    fieldStarted = false;
                    break;
                default:
                    field.append(ch);
                    fieldStarted = true;
            }
        }
        if (field.length() > 0 || !current.isEmpty() || fieldStarted) {
            endRecord(records, current, field);
        }
        return records;
    }

    private static void endRecord(List<List<String>> records, List<String> current, StringBuilder field) {
        current.add(field.toString());
        field.setLength(0);
        boolean blank = current.size() == 1 && current.get(0).trim().isEmpty();
        if (!blank) {
            records.add(current);
        }
    }

    /** Reads every record of a CSV file through the {@link FileManager}. */
    public static List<List<String>> readRecords(FileManager fileManager, Path path) throws IOException {
        try (BufferedReader reader = fileManager.openReader(path)) {
            return parse(reader);
        }
    }

    /** Writes a full CSV file using the safe temp-file-then-replace strategy. */
    public static void writeRecords(FileManager fileManager, Path path, String[] header,
                                    List<List<String>> records) throws IOException {
        fileManager.safeWrite(path, toCsv(header, records));
    }
}
