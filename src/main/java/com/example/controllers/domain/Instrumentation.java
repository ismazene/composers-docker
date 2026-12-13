package com.example.controllers.domain;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum Instrumentation {
    PIANO("Piano"),
    SOLO("Solo (un instrumento que no es piano)"),
    CHAMBER("Cámara"),
    ORCHESTRA("Orquesta"),
    VOCAL("Vocal (solo voces)"),
    STAGE("Escénica (ópera: voces y orquesta)"),
    OTHER("Otra");

    private final String label;
}
