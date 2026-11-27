package com.example;

import com.example.dao.MetodoPagoDAO;
import com.example.model.*;
import com.example.security.*;
import com.example.service.*;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.concurrent.*;

/** Cobros y catalogo exclusivamente sobre parqueadero_jc_pruebas_modulos. */
public class MetodosPagoIntegracionTest {
    static void exigir(boolean ok,String mensaje) {ModulosIntegracionTest.exigir(ok,mensaje);}
    static void rechazar(Runnable accion) {ModulosIntegracionTest.rechazar(accion,"pago invalido o permiso denegado");}
    static MetodoPago metodo(String nombre,boolean activo) {
        MetodoPago m=new MetodoPago();m.setNombre(nombre);m.setDescripcion("Prueba aislada");m.setActivo(activo);return m;
    }
    public static void main(String[] args) throws Exception {
        IntegracionDB.iniciarSesionPruebas();
        MetodoPagoService pagos=new MetodoPagoService();IngresoService ingresos=new IngresoService();
        String nombre="Transferencia "+Long.toString(System.nanoTime(),36);
        pagos.guardar(metodo(nombre,true));
        MetodoPago m=pagos.listar().stream().filter(x->x.getNombre().equals(nombre)).findFirst().orElseThrow();
        int idMetodo=m.getIdMetodo();exigir(pagos.activos().stream().anyMatch(x->x.getIdMetodo()==idMetodo),"Alta activa visible");
        rechazar(()->pagos.guardar(metodo(nombre,true)));rechazar(()->pagos.guardar(metodo(" ",true)));
        m.setDescripcion("Actualizada");pagos.guardar(m);
        exigir(pagos.listar().stream().anyMatch(x->x.getIdMetodo()==idMetodo && x.getDescripcion().equals("Actualizada")),"Edicion");
        int vehiculo=new VehiculoService().listar().stream().filter(x->x.getIdTipo()==1).findFirst().orElseThrow().getIdVehiculo();
        int espacio=new CatalogoIngresoService().espaciosDisponibles(vehiculo).get(0).id();
        ingresos.registrarIngreso(ModulosIntegracionTest.ingreso(vehiculo,espacio));
        int ingreso=ingresos.obtenerIngresoActivo(vehiculo).getIdIngreso();
        int tarifa=ingresos.tarifasParaSalida(ingreso).get(0).getIdTarifa();
        m.setActivo(false);pagos.guardar(m);
        exigir(pagos.activos().stream().noneMatch(x->x.getIdMetodo()==idMetodo),"Ocultar inactivo");
        rechazar(()->ingresos.registrarSalida(ingreso,LocalDateTime.now(),tarifa,idMetodo));
        rechazar(()->ingresos.registrarSalida(ingreso,LocalDateTime.now(),tarifa,Integer.MAX_VALUE));
        try(Connection c=ModulosIntegracionTest.conectar();CallableStatement s=c.prepareCall("{CALL sp_registrar_salida(?,?,?,?)}")) {
            s.setInt(1,ingreso);s.setTimestamp(2,Timestamp.valueOf(LocalDateTime.now()));s.setInt(3,tarifa);s.setNull(4,Types.INTEGER);
            try {s.execute();throw new AssertionError("NULL debe rechazarse en SQL");} catch(SQLException esperado) {exigir("45000".equals(esperado.getSQLState()),"Rechazo SQL explicito");}
        }
        exigir(ingresos.obtener(ingreso).getFechaSalida()==null && ingresos.obtener(ingreso).getIdMetodo()==0,"Rechazos no cierran ni guardan pago");
        exigir(ModulosIntegracionTest.dato("SELECT estado FROM espacio WHERE id_espacio="+espacio).equals("Ocupado"),"No liberar si pago invalido");
        m.setActivo(true);pagos.guardar(m);
        // Una desactivacion concurrente pendiente debe impedir que se confirme ese cobro.
        try(Connection c=ModulosIntegracionTest.conectar();Statement s=c.createStatement();ExecutorService pool=Executors.newSingleThreadExecutor()) {
            c.setAutoCommit(false);s.executeUpdate("UPDATE metodo_pago SET activo=0 WHERE id_metodo="+idMetodo);
            Future<Boolean> salida=pool.submit(()->{try {ingresos.registrarSalida(ingreso,LocalDateTime.now(),tarifa,idMetodo);return true;} catch(IllegalStateException esperado) {return false;}});
            c.commit();exigir(!salida.get(15,TimeUnit.SECONDS),"Desactivacion antes de validar cobro rechazada");
        }
        m.setActivo(true);pagos.guardar(m);
        ingresos.registrarSalida(ingreso,LocalDateTime.now(),tarifa,idMetodo);
        Ingreso cerrado=ingresos.obtener(ingreso);
        exigir(cerrado.getFechaSalida()!=null && cerrado.getIdMetodo()==idMetodo && cerrado.getMetodoPago().equals(nombre),"Metodo persistido y nombre recuperado");
        exigir(ModulosIntegracionTest.dato("SELECT estado FROM espacio WHERE id_espacio="+espacio).equals("Libre"),"Salida libera espacio");
        m.setActivo(false);pagos.guardar(m);
        exigir(ingresos.obtener(ingreso).getMetodoPago().equals(nombre),"Desactivar conserva consulta historica");
        // Simula un movimiento anterior al cambio; nunca se inventa un metodo retroactivo.
        try(Connection c=ModulosIntegracionTest.conectar();Statement s=c.createStatement()) {s.executeUpdate("UPDATE ingreso SET id_metodo=NULL WHERE id_ingreso="+ingreso);}
        exigir(ingresos.obtener(ingreso).getMetodoPago()==null,"Movimiento historico sin metodo tolerado");
        AccesoService acceso=new AccesoService();String cuenta="pago_op_"+Long.toString(System.nanoTime(),36);
        int rol=acceso.roles().stream().filter(r->r.etiqueta().equals("Operador")).findFirst().orElseThrow().id();
        acceso.guardar(0,"Operador pagos",cuenta,rol,"Clave-ficticia-pagos!".toCharArray(),"Clave-ficticia-pagos!".toCharArray());
        int operador=acceso.ingresar(cuenta,"Clave-ficticia-pagos!".toCharArray()).id();
        exigir(!pagos.activos().isEmpty(),"Operador consulta opciones de cobro");
        rechazar(pagos::listar);rechazar(()->pagos.guardar(m));rechazar(()->new MetodoPagoDAO().guardar(operador,m));
        IntegracionDB.iniciarSesionPruebas();
        System.out.println("OK: metodos CRUD sin borrado, duplicados, activos, SQL nulo/inactivo/inexistente, rollback, concurrencia, cobro/historial y permisos.");
    }
}
