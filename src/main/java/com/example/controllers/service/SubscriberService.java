package com.example.controllers.service;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.example.controllers.config.MessagesConfig;
import com.example.controllers.domain.Subscriber;
import com.example.controllers.dto.SubscriberDto;
import com.example.controllers.exception.DuplicateSubscriberException;
import com.example.controllers.exception.SubscriberNotFoundException;
import com.example.controllers.repository.SubscriberRepository;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class SubscriberService {
    private final SubscriberRepository repository;
    private final MessagesConfig messages;

    public SubscriberService(SubscriberRepository repository, MessagesConfig messages) {
        this.repository = repository;
        this.messages = messages;
    }

    public List<Subscriber> findByComposer(String stageName) {
        return repository.findBy(s -> s.getComposerStageName().equalsIgnoreCase(stageName));
    }

    public Subscriber getByToken(String token) {
        return repository.findById(token)
                .orElseThrow(() -> new SubscriberNotFoundException(messages.get("error.subscriptionNotFound")));
    }

    public Subscriber subscribe(String stageName, SubscriberDto dto) {
        boolean repeated = findByComposer(stageName).stream().anyMatch(o -> o.getEmail().equalsIgnoreCase(dto.email()));
        if (repeated) throw new DuplicateSubscriberException(messages.get("error.duplicateSubscriber", dto.email(), stageName));
        Subscriber s = new Subscriber(UUID.randomUUID().toString(), stageName, dto.username(), dto.email(), LocalDate.now());
        repository.add(s);
        log.info("Nueva suscripción de {} a {}", s.getEmail(), stageName);
        return s;
    }

    public Subscriber unsubscribe(String token) {
        Subscriber s = getByToken(token);
        repository.deleteById(token);
        log.info("Suscripción anulada: {} de {}", s.getEmail(), s.getComposerStageName());
        return s;
    }

    public void renameComposer(String oldName, String newName) {
        findByComposer(oldName).forEach(s -> {
            s.setComposerStageName(newName);
            repository.update(s.getToken(), s);
        });
    }

    public void deleteByComposer(String stageName) {
        findByComposer(stageName).forEach(s -> repository.deleteById(s.getToken()));
    }
}
