package com.example.controllers.exception;

public class DuplicatePieceException extends RuntimeException {
    public DuplicatePieceException(String msg) {
        super(msg);
    }
}
