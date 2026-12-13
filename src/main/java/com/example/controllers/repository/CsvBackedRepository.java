package com.example.controllers.repository;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

import com.example.controllers.util.Csv;

public abstract class CsvBackedRepository<T, K> {
    protected final List<T> repository = new ArrayList<>();
    private final Path file;

    protected CsvBackedRepository(Path file) {
        this.file = file;
    }

    protected abstract K idOf(T element);
    protected abstract String header();
    protected abstract String[] toRow(T element);
    protected abstract T fromRow(String[] row);

    protected boolean sameId(K a, K b) {
        return a.equals(b);
    }

    public Path getFile() {
        return file;
    }


    public synchronized int loadFromCsv() {
        repository.clear();
        if (Files.exists(file)) {
            Csv.read(file).stream().skip(1).map(this::fromRow).forEach(repository::add);
        }
        return repository.size();
    }

    private void saveToCsv() {
        List<String[]> rows = new ArrayList<>();
        rows.add(Csv.parse(header()).get(0));
        repository.forEach(e -> rows.add(toRow(e)));
        Csv.write(file, rows);
    }


    public synchronized List<T> findAll() {
        return List.copyOf(repository);
    }

    public synchronized List<T> findBy(Predicate<T> filter) {
        return repository.stream().filter(filter).toList();
    }

    public synchronized Optional<T> findById(K id) {
        return repository.stream().filter(e -> sameId(idOf(e), id)).findFirst();
    }

    public boolean existsById(K id) {
        return findById(id).isPresent();
    }

    public synchronized T add(T element) {
        repository.add(element);
        saveToCsv();
        return element;
    }

    public synchronized T update(K id, T element) {
        for (int i = 0; i < repository.size(); i++) {
            if (sameId(idOf(repository.get(i)), id)) {
                repository.set(i, element);
                saveToCsv();
                return element;
            }
        }
        return null;
    }

    public synchronized boolean deleteById(K id) {
        boolean removed = repository.removeIf(e -> sameId(idOf(e), id));
        if (removed) saveToCsv();
        return removed;
    }

    public synchronized int count() {
        return repository.size();
    }
}
