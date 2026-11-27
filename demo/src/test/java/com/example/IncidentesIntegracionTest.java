package com.example;

import com.example.dao.IncidenteDAO;
import com.example.model.*;
import com.example.service.*;
import com.example.security.*;
import java.sql.*;
import java.time.LocalDateTime;

/** Incidentes reales sobre visitas abiertas/cerradas; exclusivamente base aislada. */
public class IncidentesIntegracionTest {
    static void exigir(boolean ok,String mensaje) {ModulosIntegracionTest.exigir(ok,mensaje);}
    static void rechazar(Runnable accion) {ModulosIntegracionTest.rechazar(accion,"incidente invalido");}
    static Incidente incidente(int ingreso,String tipo,String descripcion) {
        Incidente i=new Incidente();i.setIdIngreso(ingreso);i.setTipo(tipo);i.setDescripcion(descripcion);i.setFecha(LocalDateTime.of(2000,1,1,0,0));return i;
    }
    public static void main(String[] args) throws Exception {
        IntegracionDB.iniciarSesionPruebas();IncidenteService servicio=new IncidenteService();IngresoService ingresos=new IngresoService();
        int cerrado=ingresos.listarIngresos().stream().filter(i->i.getFechaSalida()!=null).findFirst().orElseThrow().getIdIngreso();
        int vehiculo=new VehiculoService().listar().stream().filter(v->v.getIdTipo()==1).findFirst().orElseThrow().getIdVehiculo();
        int espacio=new CatalogoIngresoService().espaciosDisponibles(vehiculo).get(0).id();
        ingresos.registrarIngreso(ModulosIntegracionTest.ingreso(vehiculo,espacio));
        int abierto=ingresos.obtenerIngresoActivo(vehiculo).getIdIngreso();
        var opciones=servicio.movimientos();
        exigir(opciones.stream().anyMatch(o->o.id()==abierto && o.etiqueta().contains("En parqueadero") && o.etiqueta().contains("Espacio")),"Selector visita abierta legible");
        exigir(opciones.stream().anyMatch(o->o.id()==cerrado && o.etiqueta().contains("Salida registrada")),"Selector visita cerrada");
        java.util.Map<String,String> antes;
        try(Connection c=ModulosIntegracionTest.conectar()) {antes=IntegracionDB.huellasDatos(c);}
        int cantidad=servicio.listar(null).size();
        rechazar(()->servicio.registrar(incidente(abierto," ","Dato")));
        rechazar(()->servicio.registrar(incidente(abierto,"Daño"," ")));
        rechazar(()->servicio.registrar(incidente(abierto,"x".repeat(101),"Dato")));
        rechazar(()->servicio.registrar(incidente(abierto,"Daño","x".repeat(5001))));
        rechazar(()->new IncidenteDAO().registrar(incidente(Integer.MAX_VALUE,"Daño","Movimiento inexistente")));
        rechazar(()->new IncidenteDAO().registrar(incidente(abierto,"Daño","x".repeat(5001))));
        rechazar(()->new IncidenteDAO().registrar(incidente(abierto,"","Sin tipo")));
        exigir(servicio.listar(null).size()==cantidad,"Rechazos sin inserciones");
        String texto="Se reportó un rayón en la puerta.\nEl cliente indicó: 'revisar'. <texto literal>";
        servicio.registrar(incidente(abierto,"Daño reportado",texto));
        servicio.registrar(incidente(cerrado,"Objeto olvidado","Reporte posterior a la salida"));
        exigir(servicio.listar(null).size()==cantidad+2,"Crear dos reportes");
        var reporte=servicio.listar(abierto).stream().filter(i->texto.equals(i.getDescripcion())).findFirst().orElseThrow();
        exigir(reporte.getFecha()!=null && reporte.getFecha().getYear()!=2000,"Fecha asignada por MySQL");
        exigir(reporte.getPlaca()!=null && reporte.getFechaEntrada()!=null,"Relacion y datos humanos recuperados");
        exigir(servicio.listar(abierto).stream().allMatch(i->i.getIdIngreso()==abierto),"Filtrar por visita, no solo por placa");
        exigir(servicio.listar(Integer.MAX_VALUE).isEmpty(),"Consulta inexistente vacia");
        try(Connection c=ModulosIntegracionTest.conectar()) {
            var despues=IntegracionDB.huellasDatos(c);antes.remove("incidente");despues.remove("incidente");
            exigir(antes.equals(despues),"Registrar novedades no altera movimientos, cobros, usuarios ni espacios");
        }
        int tarifa=ingresos.tarifasParaSalida(abierto).get(0).getIdTarifa();ingresos.registrarSalida(abierto,LocalDateTime.now(),tarifa,1);
        exigir(servicio.listar(abierto).stream().anyMatch(i->i.getIdIncidente()==reporte.getIdIncidente()),"Salida conserva incidente");
        AccesoService acceso=new AccesoService();String cuenta="inc_op_"+Long.toString(System.nanoTime(),36);
        int rol=acceso.roles().stream().filter(r->r.etiqueta().equals("Operador")).findFirst().orElseThrow().id();
        acceso.guardar(0,"Operador incidentes",cuenta,rol,"Clave-prueba-incidentes!".toCharArray(),"Clave-prueba-incidentes!".toCharArray());
        acceso.ingresar(cuenta,"Clave-prueba-incidentes!".toCharArray());
        servicio.registrar(incidente(cerrado,"Reporte de operador","Puede reportar con sesion operativa"));
        exigir(!servicio.listar(cerrado).isEmpty(),"Operador consulta");
        Sesion.cerrar();rechazar(()->servicio.listar(null));rechazar(()->servicio.registrar(incidente(cerrado,"Sin sesion","No permitido")));
        IntegracionDB.iniciarSesionPruebas();
        System.out.println("OK: registro abierto/cerrado, validacion Java/SQL, filtro por visita, texto literal, fecha automatica, historial y permisos sin alterar otras tablas.");
    }
}
