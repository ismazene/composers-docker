package com.example.controllers.exception;

// Excepcion comprobada (checked) para probar el ControllerAdvice
public class CustomException extends Exception {
    public CustomException(String msg) {
        super(msg);
    }
}
