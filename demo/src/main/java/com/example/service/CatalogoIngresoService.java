package com.example.service;

import com.example.dao.CatalogoIngresoDAO;
import com.example.model.OpcionIngreso;
import java.util.List;

public class CatalogoIngresoService {
    private final CatalogoIngresoDAO dao = new CatalogoIngresoDAO();
    public List<OpcionIngreso> vehiculos() { com.example.security.Sesion.exigir(); return dao.vehiculos(); }
    public List<OpcionIngreso> espaciosDisponibles() { com.example.security.Sesion.exigir(); return dao.espaciosDisponibles(); }
    public List<OpcionIngreso> espaciosDisponibles(int idVehiculo) { com.example.security.Sesion.exigir(); return dao.espaciosDisponibles(idVehiculo); }
    public List<OpcionIngreso> usuarios() {
        var cuenta=com.example.security.Sesion.exigir();
        return List.of(new OpcionIngreso(cuenta.id(),cuenta.nombre()));
    }
}
