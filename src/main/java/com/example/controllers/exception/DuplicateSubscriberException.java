package com.example.controllers.exception;

public class DuplicateSubscriberException extends RuntimeException {
    public DuplicateSubscriberException(String msg) {
        super(msg);
    }
}
