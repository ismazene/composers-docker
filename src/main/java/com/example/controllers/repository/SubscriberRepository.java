package com.example.controllers.repository;

import java.nio.file.Path;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import com.example.controllers.domain.Subscriber;

@Repository
public class SubscriberRepository extends CsvBackedRepository<Subscriber, String> {

    public SubscriberRepository(@Value("${app.data-dir:data}") String dataDir) {
        super(Path.of(dataDir, "subscribers.csv"));
    }

    @Override
    protected String idOf(Subscriber s) {
        return s.getToken();
    }

    @Override
    protected String header() {
        return Subscriber.CSV_HEADER;
    }

    @Override
    protected String[] toRow(Subscriber s) {
        return s.toCsv();
    }

    @Override
    protected Subscriber fromRow(String[] row) {
        return Subscriber.fromCsv(row);
    }
}
