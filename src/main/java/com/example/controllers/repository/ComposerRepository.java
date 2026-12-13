package com.example.controllers.repository;

import java.nio.file.Path;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import com.example.controllers.domain.Composer;

@Repository
public class ComposerRepository extends CsvBackedRepository<Composer, String> {

    public ComposerRepository(@Value("${app.data-dir:data}") String dataDir) {
        super(Path.of(dataDir, "composers.csv"));
    }

    @Override
    protected String idOf(Composer c) {
        return c.getStageName();
    }

    @Override
    protected boolean sameId(String a, String b) {
        return a != null && a.equalsIgnoreCase(b);
    }

    @Override
    protected String header() {
        return Composer.CSV_HEADER;
    }

    @Override
    protected String[] toRow(Composer c) {
        return c.toCsv();
    }

    @Override
    protected Composer fromRow(String[] row) {
        return Composer.fromCsv(row);
    }
}
