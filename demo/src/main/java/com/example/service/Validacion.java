package com.example.service;

final class Validacion {
    private Validacion() {}
    static String texto(String valor, String campo, int maximo, boolean obligatorio) {
        String texto=valor==null ? "" : valor.trim();
        if(obligatorio && texto.isEmpty()) throw new IllegalArgumentException(campo + " es obligatorio.");
        if(texto.length()>maximo) throw new IllegalArgumentException(campo + ": máximo " + maximo + " caracteres.");
        return texto;
    }
}
