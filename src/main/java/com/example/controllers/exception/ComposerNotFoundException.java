package com.example.controllers.exception;

public class ComposerNotFoundException extends RuntimeException {
    public ComposerNotFoundException(String msg) {
        super(msg);
    }
}
