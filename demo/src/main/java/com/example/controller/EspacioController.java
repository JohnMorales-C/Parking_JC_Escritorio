package com.example.controller;

import com.example.model.Espacio;
import com.example.service.EspacioService;
import java.util.List;

public class EspacioController {
    private final EspacioService service=new EspacioService();
    public List<Espacio> listar() { return service.listar(); }
    public void crear(Espacio e) { service.crear(e); }
    public void actualizar(Espacio e) { service.actualizar(e); }
    public void cambiarEstado(int id,boolean mantenimiento) { service.cambiarEstado(id,mantenimiento); }
    public void eliminar(int id) { service.eliminar(id); }
}
