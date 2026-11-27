package com.example.view;

import java.text.Normalizer;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Formato de lectura; conserva los DATETIME y cálculos originales. */
public final class FechaPresentacion {
    private static final DateTimeFormatter FORMATO=DateTimeFormatter.ofPattern("EEEE, dd/MM/yyyy HH:mm:ss",Locale.forLanguageTag("es-CO"));
    private FechaPresentacion(){}
    public static String mostrar(LocalDateTime fecha){return fecha==null?"—":FORMATO.format(fecha);}
    public static String buscar(Object valor){
        String texto=valor instanceof LocalDateTime fecha?mostrar(fecha)+" "+fecha:valor==null?"":valor.toString();
        return Normalizer.normalize(texto,Normalizer.Form.NFD).replaceAll("\\p{M}+","").toLowerCase(Locale.ROOT);
    }
}
