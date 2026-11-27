package com.example.view;

import com.example.dao.*;
import com.example.model.Tarifa;
import com.example.security.AccesoService;
import com.example.service.TarifaService;

public final class TarifaAutomaticaIntegracionTest {
    public static void main(String[] args)throws Exception {
        if(!System.getProperty("parqueadero.jdbc.url","").matches("jdbc:mysql://localhost:3306/parqueadero_tarifas_qa_[a-f0-9]{12}"))throw new IllegalStateException("Solo QA");
        new AccesoService().ingresar("qa_admin","TarifasQA2026!".toCharArray());
        int id=Integer.parseInt(args[0]),entry=Integer.parseInt(args[1]),type=Integer.parseInt(args[2]);
        TarifaService service=new TarifaService();Tarifa t=service.listar().stream().filter(r->r.getIdTarifa()==id).findFirst().orElseThrow();
        if(!t.isUtilizada())throw new AssertionError("Debe estar usada");
        var old=new IngresoDAO().obtener(entry);var snapshot=old.getCobroHistorico();
        t.setValorBase(12000);service.actualizar(t);
        if(service.obtenerTarifaVigente(type,"HORA").getValorBase()!=12000)throw new AssertionError("Precio Java no editado");
        var saved=new IngresoDAO().obtener(entry);
        if(saved.getTotal()!=13000||!saved.getCobroHistorico().equals(snapshot))throw new AssertionError("Java alteró el histórico");
        t.setEstado("CADUCADA");service.actualizar(t);
        if(service.obtenerTarifaVigente(type,"HORA")!=null)throw new AssertionError("Caducidad manual ignorada");
        Tarifa fresh=new Tarifa();fresh.setAnio(2028);fresh.setIdTipo(type);fresh.setTipoCobro("HORA");fresh.setHorasBase(2);fresh.setValorBase(15000);fresh.setValorHoraAdicional(5000);fresh.setEstado("CADUCADA");fresh.setDescripcion("QA creada Java");service.crear(fresh);
        if(!fresh.getEstado().equals("VIGENTE")||service.obtenerTarifaVigente(type,"HORA").getValorBase()!=15000)throw new AssertionError("Creación Java no automática");
        TarifaEdicionHistoricaTest.main(new String[0]);
    }
}
