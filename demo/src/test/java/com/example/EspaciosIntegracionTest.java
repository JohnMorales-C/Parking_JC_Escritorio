package com.example;

import com.example.model.*;
import com.example.service.*;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.concurrent.*;

/** Prueba real de espacios, exclusivamente sobre el esquema aislado. */
public class EspaciosIntegracionTest {
    static void exigir(boolean ok,String mensaje) {if(!ok) throw new AssertionError(mensaje);}
    static void rechazar(Runnable accion) {
        try {accion.run();} catch(IllegalArgumentException | IllegalStateException esperado) {return;}
        throw new AssertionError("La operación debía rechazarse");
    }
    static Espacio espacio(int numero,String tipo) {Espacio e=new Espacio();e.setNumero(numero);e.setTipo(tipo);return e;}
    static void rechazarSQL(String sql,Object... valores) throws Exception {
        try(Connection c=IntegracionDB.conectar();CallableStatement s=c.prepareCall(sql)) {
            for(int i=0;i<valores.length;i++) s.setObject(i+1,valores[i]);
            try {s.execute();} catch(SQLException esperado) {
                exigir("45000".equals(esperado.getSQLState()),"Rechazo por regla del procedimiento");return;
            }
            throw new AssertionError("El procedimiento debia rechazar la operacion");
        }
    }
    public static void main(String[] args) throws Exception {
        IntegracionDB.iniciarSesionPruebas();
        System.setProperty("parqueadero.jdbc.url","jdbc:mysql://localhost:3306/"+IntegracionDB.PRUEBAS);
        try(Connection c=IntegracionDB.conectar()) {
            exigir(IntegracionDB.PRUEBAS.equals(c.getCatalog()),"Solo base aislada");
        }
        EspacioService espacios=new EspacioService();CatalogoIngresoService catalogos=new CatalogoIngresoService();
        String tipo=new TipoVehiculoService().listar().get(0).getNombre();
        int numero=espacios.listar().stream().mapToInt(Espacio::getNumero).max().orElse(0)+10;
        rechazar(()->espacios.crear(espacio(0,tipo)));
        rechazar(()->espacios.crear(espacio(numero,"Tipo inexistente")));
        espacios.crear(espacio(numero,tipo));
        Espacio e=espacios.listar().stream().filter(x->x.getNumero()==numero).findFirst().orElseThrow();
        int id=e.getIdEspacio();exigir(e.getEstado().equals("Libre"),"Crear libre");
        rechazarSQL("{CALL sp_insertar_espacio(?,?)}",0,tipo);
        rechazarSQL("{CALL sp_insertar_espacio(?,?)}",numero+100,"Tipo inexistente");
        rechazarSQL("{CALL sp_cambiar_estado_espacio(?,?)}",id,"Ocupado");
        rechazar(()->espacios.crear(espacio(numero,tipo)));
        e.setNumero(numero+1);espacios.actualizar(e);
        exigir(espacios.listar().stream().anyMatch(x->x.getIdEspacio()==id && x.getNumero()==numero+1),"Actualizar número");
        espacios.cambiarEstado(id,true);
        exigir(catalogos.espaciosDisponibles().stream().noneMatch(x->x.id()==id),"Mantenimiento no disponible");
        rechazar(()->espacios.actualizar(e));

        // Usa catálogos ficticios preparados por ModulosIntegracionTest.
        int cliente=new ClienteService().listar().get(0).getIdCliente();
        Vehiculo v=ModulosIntegracionTest.vehiculo("E"+Long.toString(System.nanoTime(),36).substring(0,8),cliente);
        new VehiculoService().registrar(v);
        int vehiculo=new VehiculoService().listar().stream().filter(x->x.getPlaca().equalsIgnoreCase(v.getPlaca())).findFirst().orElseThrow().getIdVehiculo();
        IngresoService ingresos=new IngresoService();
        rechazar(()->ingresos.registrarIngreso(ModulosIntegracionTest.ingreso(vehiculo,id)));
        espacios.cambiarEstado(id,false);
        exigir(catalogos.espaciosDisponibles().stream().anyMatch(x->x.id()==id),"Habilitar disponible");
        ingresos.registrarIngreso(ModulosIntegracionTest.ingreso(vehiculo,id));
        rechazar(()->espacios.actualizar(e));rechazar(()->espacios.cambiarEstado(id,true));
        rechazar(()->espacios.cambiarEstado(id,false));rechazar(()->espacios.eliminar(id));
        int movimiento=ingresos.obtenerIngresoActivo(vehiculo).getIdIngreso();
        int tarifa=ingresos.tarifasParaSalida(movimiento).get(0).getIdTarifa();
        ingresos.registrarSalida(movimiento,LocalDateTime.now().withNano(0),tarifa,1);
        rechazar(()->espacios.eliminar(id)); // Conserva historial aun libre.
        espacios.cambiarEstado(id,true);espacios.cambiarEstado(id,false);
        e.setNumero(numero+2);espacios.actualizar(e);
        espacios.crear(espacio(numero+3,tipo));
        int idBorrable=espacios.listar().stream().filter(x->x.getNumero()==numero+3).findFirst().orElseThrow().getIdEspacio();
        e.setNumero(numero+3);rechazar(()->espacios.actualizar(e));
        exigir(espacios.listar().stream().anyMatch(x->x.getIdEspacio()==id && x.getNumero()==numero+2),"Rollback de número duplicado");
        espacios.eliminar(idBorrable);
        exigir(espacios.listar().stream().noneMatch(x->x.getIdEspacio()==idBorrable),"Eliminar sin movimientos");

        // Si mantenimiento gana, entrada falla; si entrada gana, mantenimiento falla.
        try(ExecutorService pool=Executors.newFixedThreadPool(2)) {
            CountDownLatch salida=new CountDownLatch(1);
            Future<Boolean> entrada=pool.submit(()->{salida.await();try {return ingresos.registrarIngreso(ModulosIntegracionTest.ingreso(vehiculo,id));}catch(IllegalStateException esperado){return false;}});
            Future<Boolean> mantenimiento=pool.submit(()->{salida.await();try {espacios.cambiarEstado(id,true);return true;}catch(IllegalStateException esperado){return false;}});
            salida.countDown();boolean entro=entrada.get(20,TimeUnit.SECONDS),mant=mantenimiento.get(20,TimeUnit.SECONDS);
            exigir(entro != mant,"Entrada y mantenimiento no pueden ganar simultáneamente");
            if(entro) {
                int abierto=ingresos.obtenerIngresoActivo(vehiculo).getIdIngreso();
                ingresos.registrarSalida(abierto,LocalDateTime.now().withNano(0),tarifa,1);
            } else espacios.cambiarEstado(id,false);
        }
        System.out.println("OK: espacios CRUD, duplicados, mantenimiento, ocupación, historial, rollback y concurrencia. Solo base de pruebas.");
    }
}
