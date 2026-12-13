package com.example.controllers.repository;

import java.nio.file.Path;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import com.example.controllers.domain.MusicalPiece;

@Repository
public class MusicalPieceRepository extends CsvBackedRepository<MusicalPiece, Integer> {

    public MusicalPieceRepository(@Value("${app.data-dir:data}") String dataDir) {
        super(Path.of(dataDir, "musicalPieces.csv"));
    }

    @Override
    protected Integer idOf(MusicalPiece p) {
        return p.getId();
    }

    @Override
    protected String header() {
        return MusicalPiece.CSV_HEADER;
    }

    @Override
    protected String[] toRow(MusicalPiece p) {
        return p.toCsv();
    }

    @Override
    protected MusicalPiece fromRow(String[] row) {
        return MusicalPiece.fromCsv(row);
    }

    public synchronized int nextId() {
        return repository.stream().mapToInt(MusicalPiece::getId).max().orElse(0) + 1;
    }
}
