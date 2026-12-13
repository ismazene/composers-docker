package com.example.controllers.exception;

public class DuplicateComposerException extends RuntimeException {
    public DuplicateComposerException(String msg) {
        super(msg);
    }
}
