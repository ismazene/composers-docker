package com.example.controllers.exception;

// El compositor ya tiene una obra con ese titulo
public class DuplicatePieceException extends RuntimeException {
    public DuplicatePieceException(String msg) {
        super(msg);
    }
}
