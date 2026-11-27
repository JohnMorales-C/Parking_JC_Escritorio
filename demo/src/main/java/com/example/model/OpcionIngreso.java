package com.example.model;

/** Identidad interna y texto visible de una opción del formulario. */
public record OpcionIngreso(int id, String etiqueta) {
    @Override public String toString() { return etiqueta; }
}
