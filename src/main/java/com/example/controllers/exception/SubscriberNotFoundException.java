package com.example.controllers.exception;

public class SubscriberNotFoundException extends RuntimeException {
    public SubscriberNotFoundException(String msg) {
        super(msg);
    }
}
