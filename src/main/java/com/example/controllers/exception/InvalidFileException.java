package com.example.controllers.exception;

// El fichero subido no es valido (vacio, no es imagen...)
public class InvalidFileException extends RuntimeException {
    public InvalidFileException(String msg) {
        super(msg);
    }
}
