package com.example.controllers.exception;

public class CsvException extends RuntimeException {
    public CsvException(String msg) {
        super(msg);
    }
}
