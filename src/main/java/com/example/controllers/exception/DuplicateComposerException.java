package com.example.controllers.exception;

// Ya hay un compositor con ese nombre artistico
public class DuplicateComposerException extends RuntimeException {
    public DuplicateComposerException(String msg) {
        super(msg);
    }
}
