package com.example.controllers.service;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import com.example.controllers.exception.ComposerNotFoundException;
import com.example.controllers.exception.DuplicateComposerException;
import com.example.controllers.exception.DuplicatePieceException;
import com.example.controllers.exception.PieceNotFoundException;
import com.example.controllers.model.Composer;
import com.example.controllers.model.Csv;
import com.example.controllers.model.MusicalPiece;
import com.example.controllers.model.SeedData;

import jakarta.annotation.PostConstruct;

/**
 * Sustituye al Manager. Ya no guarda listas en memoria: cada metodo lee o escribe en el csv
 * a traves del CrudOperator (asi luego solo habra que cambiar la implementacion por la de la base de datos).
 */
@Service
public class ComposerService {
    public static final String COMPOSERS = "composers.csv";
    public static final String PIECES = "musicalPieces.csv";

    private static final Comparator<Composer> BY_STAGE_NAME = Comparator.comparing(Composer::getStageName, String.CASE_INSENSITIVE_ORDER);
    private static final Comparator<MusicalPiece> BY_TITLE = Comparator.comparing(MusicalPiece::getTitle, String.CASE_INSENSITIVE_ORDER);

    private final CrudOperator crud;

    public ComposerService(@Qualifier("csv") CrudOperator crud) {
        this.crud = crud;
    }

    /** Si no existen los csv los crea con los datos iniciales. */
    @PostConstruct
    public void initData() {
        if (crud.createSource(Composer.CSV_HEADER, COMPOSERS)) {
            SeedData.composers().forEach(c -> crud.create(c.toCsv(), COMPOSERS));
        }
        if (crud.createSource(MusicalPiece.CSV_HEADER, PIECES)) {
            SeedData.pieces().forEach(p -> crud.create(p.toCsv(), PIECES));
        }
    }

    private Stream<Composer> composers() {
        return Arrays.stream(crud.read(COMPOSERS)).map(line -> new Composer(Csv.parseLine(line)));
    }

    private Stream<MusicalPiece> pieces() {
        return Arrays.stream(crud.read(PIECES)).map(line -> new MusicalPiece(Csv.parseLine(line)));
    }

    // ---- consultas ----

    public List<Composer> findAll() {
        return composers().sorted(BY_STAGE_NAME).toList();
    }

    /** Devuelve null si no existe (para las validaciones). */
    public Composer findByStageName(String stageName) {
        String line = stageName == null ? null : crud.readOne(stageName, COMPOSERS);
        return line == null ? null : new Composer(Csv.parseLine(line));
    }

    /** Igual que findByStageName pero lanza una excepcion si no existe. */
    public Composer getComposer(String stageName) {
        Composer c = findByStageName(stageName);
        if (c == null) throw new ComposerNotFoundException("No existe el compositor '" + stageName + "'");
        return c;
    }

    public List<Composer> findByNationality(String nationality) {
        return filterComposers(c -> c.getNationality() != null && c.getNationality().equalsIgnoreCase(nationality));
    }

    /** Búsqueda parcial por expresión regular, sin distinguir mayúsculas. Lanza PatternSyntaxException si es inválida. */
    public List<Composer> searchComposers(String regex) {
        Pattern p = Pattern.compile(regex, Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
        return filterComposers(c -> Stream.of(c.getStageName(), c.getName()).anyMatch(n -> n != null && p.matcher(n).find()));
    }

    private List<Composer> filterComposers(Predicate<Composer> filter) {
        return composers().filter(filter).sorted(BY_STAGE_NAME).toList();
    }

    public List<MusicalPiece> findPiecesOf(String stageName) {
        return pieces().filter(p -> p.getComposerStageName().equalsIgnoreCase(stageName)).sorted(BY_TITLE).toList();
    }

    /** Todas las obras agrupadas por compositor (flatMap: compositor -> sus obras). */
    public List<MusicalPiece> findAllPieces() {
        List<MusicalPiece> all = pieces().toList();
        return findAll().stream()
                .flatMap(c -> all.stream().filter(p -> p.getComposerStageName().equalsIgnoreCase(c.getStageName())).sorted(BY_TITLE))
                .toList();
    }

    /** Búsqueda por regex en el título y en los títulos alternativos. */
    public List<MusicalPiece> searchPieces(String regex) {
        Pattern p = Pattern.compile(regex, Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
        return pieces().filter(m -> Stream.concat(Stream.of(m.getTitle()), m.getAlternativeTitles().stream()).anyMatch(t -> p.matcher(t).find()))
                .sorted(BY_TITLE).toList();
    }

    public MusicalPiece findPiece(int id) {
        String line = crud.readOne(String.valueOf(id), PIECES);
        return line == null ? null : new MusicalPiece(Csv.parseLine(line));
    }

    public MusicalPiece getPiece(int id) {
        MusicalPiece p = findPiece(id);
        if (p == null) throw new PieceNotFoundException("No existe la obra con id " + id);
        return p;
    }

    // ---- cambios ----

    public void addComposer(Composer c) {
        if (findByStageName(c.getStageName()) != null) {
            throw new DuplicateComposerException("Ya existe un compositor con el nombre artístico '" + c.getStageName() + "'");
        }
        crud.create(c.toCsv(), COMPOSERS);
    }

    /** Sustituye al compositor original; si cambia el nombre artístico, sus obras lo siguen. */
    public void updateComposer(String originalStageName, Composer updated) {
        Composer old = getComposer(originalStageName);
        Composer other = findByStageName(updated.getStageName());
        if (other != null && !other.getStageName().equalsIgnoreCase(old.getStageName())) {
            throw new DuplicateComposerException("Ya existe otro compositor con el nombre artístico '" + updated.getStageName() + "'");
        }
        crud.update(old.getStageName(), updated.toCsv(), COMPOSERS);
        findPiecesOf(old.getStageName()).forEach(p -> {
            p.setComposerStageName(updated.getStageName());
            crud.update(String.valueOf(p.getId()), p.toCsv(), PIECES);
        });
    }

    public void setImage(String stageName, String image) {
        Composer c = getComposer(stageName);
        c.setImage(image);
        crud.update(c.getStageName(), c.toCsv(), COMPOSERS);
    }

    /** Borra el compositor y todas sus obras; devuelve cuántas obras se borraron. */
    public int deleteComposer(String stageName) {
        Composer c = getComposer(stageName);
        List<MusicalPiece> pieces = findPiecesOf(c.getStageName());
        pieces.forEach(p -> crud.delete(String.valueOf(p.getId()), PIECES));
        crud.delete(c.getStageName(), COMPOSERS);
        return pieces.size();
    }

    public void addPiece(MusicalPiece p) {
        checkPiece(p, -1);
        p.setId(pieces().mapToInt(MusicalPiece::getId).max().orElse(0) + 1);
        crud.create(p.toCsv(), PIECES);
    }

    /** Reemplaza la obra con ese id (mismo id, así no se duplica aunque cambie de compositor). */
    public void updatePiece(int id, MusicalPiece updated) {
        getPiece(id);
        checkPiece(updated, id);
        updated.setId(id);
        crud.update(String.valueOf(id), updated.toCsv(), PIECES);
    }

    // El compositor tiene que existir y no puede tener dos obras con el mismo titulo
    private void checkPiece(MusicalPiece p, int id) {
        Composer c = getComposer(p.getComposerStageName());
        boolean repeated = findPiecesOf(c.getStageName()).stream()
                .anyMatch(o -> o.getId() != id && o.getTitle().equalsIgnoreCase(p.getTitle()));
        if (repeated) throw new DuplicatePieceException(c.getStageName() + " ya tiene una obra llamada '" + p.getTitle() + "'");
    }

    public boolean deletePiece(int id) {
        if (findPiece(id) == null) return false;
        crud.delete(String.valueOf(id), PIECES);
        return true;
    }
}
