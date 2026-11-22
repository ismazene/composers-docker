package com.example.controllers.exception;

// Se lanza cuando se busca un compositor que no existe
public class ComposerNotFoundException extends RuntimeException {
    public ComposerNotFoundException(String msg) {
        super(msg);
    }
}
