package com.example.service;

import com.example.dao.IngresoDAO;
import com.example.model.Ingreso;

import java.time.LocalDateTime;
import java.util.List;

/**
 * IngresoService - Capa de servicio para la entidad Ingreso.
 * Orquesta la lógica de negocio entre el Controller y el DAO.
 */
public class IngresoService {

    private IngresoDAO ingresoDAO = new IngresoDAO();

    /**
     * Registra un nuevo ingreso.
     *
     * @param ingreso Ingreso a registrar
     * @return true si la operación fue exitosa
     */
    public boolean registrarIngreso(Ingreso ingreso) { ingreso.setIdUsuario(com.example.security.Sesion.exigir().id());
        return ingresoDAO.registrarIngreso(ingreso);
    }

    /**
     * Registra la salida de un vehículo.
     *
     * @param idIngreso ID del ingreso
     * @param fechaSalida Fecha y hora de salida
     * @param idTarifa Tarifa seleccionada para el cálculo de salida
     * @return true si la operación fue exitosa
     */
    public boolean registrarSalida(int idIngreso, LocalDateTime fechaSalida, int idTarifa,int idMetodo) { com.example.security.Sesion.exigir();
        if(idMetodo<1) throw new IllegalArgumentException("Selecciona un método de pago activo.");
        return ingresoDAO.registrarSalida(idIngreso, fechaSalida, idTarifa,idMetodo);
    }
    public boolean registrarSalida(int idIngreso, LocalDateTime fechaSalida, int idTarifa,int idMetodo,double totalEsperado) {
        com.example.security.Sesion.exigir();
        if(idMetodo<1||!Double.isFinite(totalEsperado)||totalEsperado<0)throw new IllegalArgumentException("Revisa el método y el importe del cobro.");
        return ingresoDAO.registrarSalida(idIngreso,fechaSalida,idTarifa,idMetodo,totalEsperado);
    }

    /**
     * Lista todos los ingresos.
     *
     * @return Lista de ingresos
     */
    public List<Ingreso> listarIngresos() { com.example.security.Sesion.exigir();
        return ingresoDAO.listar();
    }

    /**
     * Obtiene un ingreso activo por ID de vehículo.
     *
     * @param idVehiculo ID del vehículo
     * @return Ingreso activo o null
     */
    public Ingreso obtenerIngresoActivo(int idVehiculo) { com.example.security.Sesion.exigir();
        return ingresoDAO.obtenerIngresoActivo(idVehiculo);
    }
    public java.util.List<com.example.model.Tarifa> tarifasParaSalida(int idIngreso) { com.example.security.Sesion.exigir(); return ingresoDAO.tarifasParaSalida(idIngreso); }
    public Ingreso obtener(int idIngreso) { com.example.security.Sesion.exigir(); return ingresoDAO.obtener(idIngreso); }
}
