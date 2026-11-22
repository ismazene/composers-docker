package com.example.controllers.service;

/**
 * Operaciones CRUD sobre un origen de datos (de momento ficheros csv, mas adelante la base de datos).
 * Los elementos se pasan como una linea csv y la clave es siempre el primer campo.
 * No lleva @Service porque es una interfaz; la anotacion va en la clase que la implementa.
 */
public interface CrudOperator {

    /** Crea el origen (con la cabecera) si no existe. Devuelve true si lo ha creado. */
    boolean createSource(String headerAsCsv, String source);

    void create(String elementAsCsv, String source);

    /** Todas las filas (sin la cabecera), cada una como linea csv. */
    String[] read(String source);

    /** La fila cuya clave es key, o null si no hay ninguna. */
    String readOne(String key, String source);

    void update(String key, String elementAsCsv, String source);

    void delete(String key, String source);
}
