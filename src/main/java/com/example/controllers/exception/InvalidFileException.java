package com.example.controllers.exception;

public class InvalidFileException extends RuntimeException {
    public InvalidFileException(String msg) {
        super(msg);
    }
}
