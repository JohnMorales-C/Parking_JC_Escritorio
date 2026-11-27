package com.example.dao;

import java.sql.SQLException;

final class ErrorDatos {
    private ErrorDatos() {}
    static IllegalStateException convertir(SQLException e) {
        String mensaje = switch(e.getErrorCode()) {
            case 1062 -> "Ya existe un registro con ese documento, placa o código.";
            case 1451 -> "No se puede eliminar: el registro tiene datos relacionados. Conserva su historial.";
            case 1452 -> "Una de las opciones seleccionadas ya no existe. Recarga las opciones.";
            case 1213, 1205 -> "Otro registro está usando estos datos. Actualiza e inténtalo de nuevo.";
            default -> "45000".equals(e.getSQLState()) ? e.getMessage()
                    : "No se pudo completar la operación. Revisa la conexión y vuelve a intentarlo.";
        };
        return new IllegalStateException(mensaje, e);
    }
}
