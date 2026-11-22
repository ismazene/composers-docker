package com.example.controllers.model;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import com.example.controllers.exception.CsvException;

/**
 * Lector/escritor CSV mínimo (RFC 4180). Distingue null de cadena vacía:
 * null se escribe como campo vacío sin comillas y "" como campo vacío entre comillas.
 */
public final class Csv {
    private Csv() { }

    public static void write(Path file, List<String[]> rows) {
        StringBuilder sb = new StringBuilder();
        for (String[] row : rows) {
            sb.append(toLine(row)).append('\n');
        }
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
            Files.writeString(file, sb.toString(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new CsvException("No se ha podido escribir el fichero " + file.getFileName());
        }
    }

    /** Une los campos en una línea csv (escapa comas, comillas y saltos de línea). */
    public static String toLine(String[] fields) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < fields.length; i++) {
            if (i > 0) sb.append(',');
            sb.append(escape(fields[i]));
        }
        return sb.toString();
    }

    /** Lo contrario de toLine: separa una línea csv en sus campos. */
    public static String[] parseLine(String line) {
        List<String[]> rows = parse(line);
        return rows.isEmpty() ? new String[0] : rows.get(0);
    }

    private static String escape(String s) {
        if (s == null) return "";
        if (s.isEmpty() || s.matches("(?s).*[,\"\\r\\n].*")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }

    public static List<String[]> read(Path file) {
        try {
            return parse(Files.readString(file, StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new CsvException("No se ha podido leer el fichero " + file.getFileName());
        }
    }

    public static List<String[]> parse(String text) {
        List<String[]> rows = new ArrayList<>();
        List<String> row = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean quoted = false, inQuotes = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (inQuotes) {
                if (c != '"') {
                    field.append(c);
                } else if (i + 1 < text.length() && text.charAt(i + 1) == '"') {
                    field.append('"');
                    i++;
                } else {
                    inQuotes = false;
                }
            } else if (c == '"' && field.length() == 0) {
                inQuotes = quoted = true;
            } else if (c == ',') {
                row.add(value(field, quoted));
                field.setLength(0);
                quoted = false;
            } else if (c == '\n') {
                row.add(value(field, quoted));
                field.setLength(0);
                quoted = false;
                if (!(row.size() == 1 && row.get(0) == null)) rows.add(row.toArray(new String[0])); // ignora líneas en blanco
                row = new ArrayList<>();
            } else if (c != '\r') {
                field.append(c);
            }
        }
        if (field.length() > 0 || quoted || !row.isEmpty()) {
            row.add(value(field, quoted));
            rows.add(row.toArray(new String[0]));
        }
        return rows;
    }

    private static String value(StringBuilder field, boolean quoted) {
        return field.length() == 0 && !quoted ? null : field.toString();
    }
}
