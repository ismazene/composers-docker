package com.example.controllers.exception;

// Error al leer o escribir un fichero csv
public class CsvException extends RuntimeException {
    public CsvException(String msg) {
        super(msg);
    }
}
