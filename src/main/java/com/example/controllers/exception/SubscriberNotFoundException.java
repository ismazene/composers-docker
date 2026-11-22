package com.example.controllers.exception;

// No existe la suscripcion (enlace de baja incorrecto o ya usado)
public class SubscriberNotFoundException extends RuntimeException {
    public SubscriberNotFoundException(String msg) {
        super(msg);
    }
}
