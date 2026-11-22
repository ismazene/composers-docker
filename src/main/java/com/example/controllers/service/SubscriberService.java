package com.example.controllers.service;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import com.example.controllers.exception.DuplicateSubscriberException;
import com.example.controllers.exception.SubscriberNotFoundException;
import com.example.controllers.model.Csv;
import com.example.controllers.model.Subscriber;

import jakarta.annotation.PostConstruct;

/** Suscripciones a compositores, guardadas en subscribers.csv con el mismo CrudOperator. */
@Service
public class SubscriberService {
    public static final String SUBSCRIBERS = "subscribers.csv";

    private final CrudOperator crud;

    public SubscriberService(@Qualifier("csv") CrudOperator crud) {
        this.crud = crud;
    }

    @PostConstruct
    public void initData() {
        crud.createSource(Subscriber.CSV_HEADER, SUBSCRIBERS);
    }

    private List<Subscriber> all() {
        return Arrays.stream(crud.read(SUBSCRIBERS)).map(l -> new Subscriber(Csv.parseLine(l))).toList();
    }

    public List<Subscriber> findByComposer(String stageName) {
        return all().stream().filter(s -> s.getComposerStageName().equalsIgnoreCase(stageName)).toList();
    }

    public Subscriber getByToken(String token) {
        String line = crud.readOne(token, SUBSCRIBERS);
        if (line == null) throw new SubscriberNotFoundException("La suscripción no existe o ya se ha anulado");
        return new Subscriber(Csv.parseLine(line));
    }

    /** Un mismo email no puede estar dos veces en el mismo compositor. */
    public void subscribe(String stageName, Subscriber s) {
        boolean repeated = findByComposer(stageName).stream().anyMatch(o -> o.getEmail().equalsIgnoreCase(s.getEmail()));
        if (repeated) throw new DuplicateSubscriberException("El email " + s.getEmail() + " ya está suscrito a " + stageName);
        s.setComposerStageName(stageName);
        s.setToken(UUID.randomUUID().toString()); // dificil de adivinar, asi nadie puede dar de baja a otro
        crud.create(s.toCsv(), SUBSCRIBERS);
    }

    public Subscriber unsubscribe(String token) {
        Subscriber s = getByToken(token);
        crud.delete(token, SUBSCRIBERS);
        return s;
    }

    /** Si se cambia el nombre artístico del compositor, las suscripciones lo siguen. */
    public void renameComposer(String oldName, String newName) {
        findByComposer(oldName).forEach(s -> {
            s.setComposerStageName(newName);
            crud.update(s.getToken(), s.toCsv(), SUBSCRIBERS);
        });
    }

    public void deleteByComposer(String stageName) {
        findByComposer(stageName).forEach(s -> crud.delete(s.getToken(), SUBSCRIBERS));
    }
}
