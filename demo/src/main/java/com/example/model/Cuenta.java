package com.example.model;

/** Datos públicos de una cuenta. No contiene contraseñas ni sus hashes. */
public record Cuenta(int id,String nombre,String usuario,int idRol,String rol,boolean claveConfigurada) {
    public boolean administrador() {return "Administrador".equalsIgnoreCase(rol);}
    public boolean habilitada() {return claveConfigurada && (administrador() || "Operador".equalsIgnoreCase(rol));}
}
