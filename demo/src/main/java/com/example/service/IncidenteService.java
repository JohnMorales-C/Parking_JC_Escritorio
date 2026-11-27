package com.example.service;

import com.example.dao.IncidenteDAO;
import com.example.model.*;
import com.example.security.Sesion;
import java.util.List;

public class IncidenteService {
    private final IncidenteDAO dao=new IncidenteDAO();
    public List<OpcionIngreso> movimientos() {Sesion.exigir();return dao.movimientos();}
    public List<Incidente> listar(Integer ingreso) {
        Sesion.exigir();if(ingreso!=null && ingreso<1) throw new IllegalArgumentException("Selecciona un movimiento válido.");return dao.listar(ingreso);
    }
    public void registrar(Incidente incidente) {
        Sesion.exigir();if(incidente.getIdIngreso()<1) throw new IllegalArgumentException("Selecciona el movimiento al que pertenece el incidente.");
        incidente.setTipo(Validacion.texto(incidente.getTipo(),"Tipo de incidente",100,true));
        incidente.setDescripcion(Validacion.texto(incidente.getDescripcion(),"Descripción",5000,true));
        dao.registrar(incidente);
    }
}
