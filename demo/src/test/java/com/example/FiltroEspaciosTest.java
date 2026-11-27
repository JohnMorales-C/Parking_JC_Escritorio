package com.example;

import com.example.model.*;
import com.example.service.*;
import java.sql.*;

/** Verifica filtro y defensa SQL usando exclusivamente datos ficticios aislados. */
public class FiltroEspaciosTest {
    public static void main(String[] args) throws Exception {
        IntegracionDB.iniciarSesionPruebas();
        System.setProperty("parqueadero.jdbc.url","jdbc:mysql://localhost:3306/"+IntegracionDB.PRUEBAS);
        try(Connection c=ModulosIntegracionTest.conectar();Statement s=c.createStatement()) {
            s.executeUpdate("INSERT INTO espacio(numero,tipo,estado) VALUES(901,'Moto prueba','Libre'),(902,'Moto prueba','Mantenimiento'),(903,NULL,'Libre')");
        }
        VehiculoService vehiculos=new VehiculoService();
        int cliente=new ClienteService().listar().get(0).getIdCliente();
        Vehiculo moto=ModulosIntegracionTest.vehiculo("FILTROMOTO",cliente);moto.setIdTipo(2);
        vehiculos.registrar(moto);
        int idMoto=vehiculos.listar().stream().filter(v->v.getPlaca().equals("FILTROMOTO")).findFirst().orElseThrow().getIdVehiculo();
        int idCarro=vehiculos.listar().stream().filter(v->v.getIdTipo()==1).findFirst().orElseThrow().getIdVehiculo();
        CatalogoIngresoService opciones=new CatalogoIngresoService();
        var motos=opciones.espaciosDisponibles(idMoto);
        ModulosIntegracionTest.exigir(motos.size()==1 && motos.get(0).etiqueta().equals("Espacio 901 — Moto prueba"),"Solo moto libre, etiqueta legible");
        ModulosIntegracionTest.exigir(opciones.espaciosDisponibles(idCarro).stream().allMatch(o->o.etiqueta().contains("Carro prueba")),"Carros separados de motos");
        ModulosIntegracionTest.exigir(opciones.espaciosDisponibles(-1).isEmpty(),"Vehiculo inexistente sin opciones");
        int espacioMoto=motos.get(0).id();
        IngresoService ingresos=new IngresoService();
        ModulosIntegracionTest.rechazar(()->ingresos.registrarIngreso(ModulosIntegracionTest.ingreso(idCarro,espacioMoto)),"SQL rechaza carro en espacio moto");
        ModulosIntegracionTest.exigir(ingresos.obtenerIngresoActivo(idCarro)==null,"Rechazo no crea movimiento");
        ModulosIntegracionTest.exigir(opciones.espaciosDisponibles(idMoto).size()==1,"Rechazo no ocupa espacio");
        ingresos.registrarIngreso(ModulosIntegracionTest.ingreso(idMoto,espacioMoto));
        ModulosIntegracionTest.exigir(opciones.espaciosDisponibles(idMoto).isEmpty(),"Sin opciones al ocupar el unico espacio compatible");
        int movimiento=ingresos.obtenerIngresoActivo(idMoto).getIdIngreso();
        int tarifa=ingresos.tarifasParaSalida(movimiento).get(0).getIdTarifa();
        ingresos.registrarSalida(movimiento,java.time.LocalDateTime.now(),tarifa,1);
        ModulosIntegracionTest.exigir(opciones.espaciosDisponibles(idMoto).size()==1,"Salida recupera espacio compatible");
        System.out.println("OK: filtros por tipo, etiquetas, mantenimiento, tipo nulo, ocupacion, rechazo SQL sin efectos y liberacion.");
    }
}
