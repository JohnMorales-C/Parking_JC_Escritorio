package com.example.service;

import com.example.dao.MetodoPagoDAO;
import com.example.model.MetodoPago;
import com.example.security.Sesion;
import java.util.List;

public class MetodoPagoService {
    private final MetodoPagoDAO dao=new MetodoPagoDAO();
    public List<MetodoPago> activos() {Sesion.exigir();return dao.activos();}
    public List<MetodoPago> listar() {return dao.listar(Sesion.administrador().id());}
    public void guardar(MetodoPago metodo) {
        int actor=Sesion.administrador().id();
        if(metodo.getIdMetodo()<0) throw new IllegalArgumentException("Selecciona un método válido.");
        metodo.setNombre(Validacion.texto(metodo.getNombre(),"Nombre",50,true));
        metodo.setDescripcion(Validacion.texto(metodo.getDescripcion(),"Descripción",150,false));
        dao.guardar(actor,metodo);
    }
}
