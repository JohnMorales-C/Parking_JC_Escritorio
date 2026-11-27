package com.example.controller;

import com.example.model.*;
import com.example.service.IncidenteService;
import java.util.List;

public class IncidenteController {
    private final IncidenteService service=new IncidenteService();
    public List<OpcionIngreso> movimientos() {return service.movimientos();}
    public List<Incidente> listar(Integer ingreso) {return service.listar(ingreso);}
    public void registrar(Incidente incidente) {service.registrar(incidente);}
}
