package com.example.controllers.exception;

public class PieceNotFoundException extends RuntimeException {
    public PieceNotFoundException(String msg) {
        super(msg);
    }
}
