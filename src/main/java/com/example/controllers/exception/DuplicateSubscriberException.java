package com.example.controllers.exception;

// Ese email ya esta suscrito a ese compositor
public class DuplicateSubscriberException extends RuntimeException {
    public DuplicateSubscriberException(String msg) {
        super(msg);
    }
}
