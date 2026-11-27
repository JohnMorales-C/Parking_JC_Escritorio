package com.example.service;

import com.example.dao.EspacioDAO;
import com.example.model.Espacio;
import java.util.List;

public class EspacioService {
    private final EspacioDAO dao=new EspacioDAO();
    public List<Espacio> listar() { com.example.security.Sesion.administrador(); return dao.listar(); }
    public void crear(Espacio e) { com.example.security.Sesion.administrador(); validar(e);dao.crear(e); }
    public void actualizar(Espacio e) { com.example.security.Sesion.administrador(); validar(e);identidad(e.getIdEspacio());dao.actualizar(e); }
    public void cambiarEstado(int id,boolean mantenimiento) { com.example.security.Sesion.administrador(); identidad(id);dao.cambiarEstado(id,mantenimiento); }
    public void eliminar(int id) { com.example.security.Sesion.administrador(); identidad(id);dao.eliminar(id); }
    private void identidad(int id) { if(id<1) throw new IllegalArgumentException("Selecciona un espacio del listado."); }
    private void validar(Espacio e) {
        if(e.getNumero()<1) throw new IllegalArgumentException("El número del espacio debe ser mayor que cero.");
        e.setTipo(Validacion.texto(e.getTipo(),"Tipo de vehículo",50,true));
    }
}
