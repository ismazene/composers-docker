package com.example.controllers.exception;

// Se lanza cuando se busca una obra que no existe
public class PieceNotFoundException extends RuntimeException {
    public PieceNotFoundException(String msg) {
        super(msg);
    }
}
