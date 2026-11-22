package com.example.controllers.model;

public enum Instrumentation {
    PIANO("Piano"),
    SOLO("Solo (un instrumento que no es piano)"),
    CHAMBER("Cámara"),
    ORCHESTRA("Orquesta"),
    VOCAL("Vocal (solo voces)"),
    STAGE("Escénica (ópera: voces y orquesta)"),
    OTHER("Otra");

    private final String label;

    Instrumentation(String label) { this.label = label; }

    public String getLabel() { return label; }
}
