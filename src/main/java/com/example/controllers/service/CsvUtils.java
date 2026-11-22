package com.example.controllers.service;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.example.controllers.exception.CsvException;
import com.example.controllers.model.Csv;

/** Implementacion de CrudOperator con ficheros csv. El source es el nombre del fichero dentro de app.data-dir. */
@Service
@Qualifier("csv")
public class CsvUtils implements CrudOperator {
    private final Path dataDir;

    public CsvUtils(@Value("${app.data-dir:data}") String dataDir) {
        this.dataDir = Path.of(dataDir);
    }

    private Path file(String source) {
        return dataDir.resolve(source);
    }

    // synchronized: si dos peticiones escriben a la vez una podria pisar los cambios de la otra
    @Override
    public synchronized boolean createSource(String headerAsCsv, String source) {
        if (Files.exists(file(source))) return false;
        List<String[]> rows = new ArrayList<>();
        rows.add(Csv.parseLine(headerAsCsv));
        Csv.write(file(source), rows);
        return true;
    }

    @Override
    public synchronized void create(String elementAsCsv, String source) {
        List<String[]> rows = rows(source);
        rows.add(Csv.parseLine(elementAsCsv));
        Csv.write(file(source), rows);
    }

    @Override
    public synchronized String[] read(String source) {
        return rows(source).stream().skip(1).map(Csv::toLine).toArray(String[]::new);
    }

    @Override
    public synchronized String readOne(String key, String source) {
        return rows(source).stream().skip(1).filter(r -> sameKey(r, key)).map(Csv::toLine).findFirst().orElse(null);
    }

    @Override
    public synchronized void update(String key, String elementAsCsv, String source) {
        List<String[]> rows = rows(source);
        boolean found = false;
        for (int i = 1; i < rows.size(); i++) {
            if (sameKey(rows.get(i), key)) {
                rows.set(i, Csv.parseLine(elementAsCsv));
                found = true;
            }
        }
        if (!found) throw new CsvException("No existe '" + key + "' en " + source);
        Csv.write(file(source), rows);
    }

    @Override
    public synchronized void delete(String key, String source) {
        List<String[]> rows = rows(source);
        // la cabecera (posicion 0) no se toca
        boolean removed = rows.subList(1, rows.size()).removeIf(r -> sameKey(r, key));
        if (!removed) throw new CsvException("No existe '" + key + "' en " + source);
        Csv.write(file(source), rows);
    }

    private List<String[]> rows(String source) {
        if (!Files.exists(file(source))) throw new CsvException("No existe el fichero " + source);
        List<String[]> rows = new ArrayList<>(Csv.read(file(source)));
        if (rows.isEmpty()) throw new CsvException("El fichero " + source + " no tiene cabecera");
        return rows;
    }

    // Las claves no distinguen mayusculas (igual que antes con el Manager)
    private static boolean sameKey(String[] row, String key) {
        return row.length > 0 && row[0] != null && row[0].equalsIgnoreCase(key);
    }
}
