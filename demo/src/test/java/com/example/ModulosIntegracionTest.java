package com.example;

import com.example.model.*;
import com.example.service.*;
import com.example.dao.IngresoDAO;
import java.sql.*;
import java.time.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;

/** Escrituras reales exclusivamente en el esquema aislado creado por IntegracionDB. */
public class ModulosIntegracionTest {
    static void exigir(boolean ok,String mensaje) { if(!ok) throw new AssertionError(mensaje); }
    static void rechazar(Runnable r,String mensaje) {
        try { r.run(); } catch(IllegalArgumentException | IllegalStateException esperado) { return; }
        throw new AssertionError("Debía rechazar: " + mensaje);
    }
    static Connection conectar() throws SQLException {
        Connection c=IntegracionDB.conectar();
        if(!IntegracionDB.PRUEBAS.equals(c.getCatalog())) { c.close(); throw new IllegalStateException("PROHIBIDO probar escrituras fuera del esquema de pruebas"); }
        return c;
    }
    static String dato(String sql) throws Exception {
        try(Connection c=conectar();Statement s=c.createStatement();ResultSet r=s.executeQuery(sql)) { exigir(r.next(),"Consulta sin fila");return r.getString(1); }
    }
    static Cliente cliente(String documento) {
        Cliente c=new Cliente(); c.setNombre("Cliente ficticio");c.setDocumento(documento);c.setTelefono("3000000000");c.setCorreo("prueba@example.com");return c;
    }
    static Vehiculo vehiculo(String placa,int cliente) {
        Vehiculo v=new Vehiculo();v.setPlaca(placa);v.setIdCliente(cliente);v.setIdTipo(1);v.setIdMarca(1);v.setIdColor(1);v.setIdEstado(1);return v;
    }
    static Ingreso ingreso(int vehiculo,int espacio) {
        Ingreso i=new Ingreso();i.setIdVehiculo(vehiculo);i.setIdEspacio(espacio);i.setIdUsuario(1);
        i.setFechaEntrada(LocalDateTime.now().minusMinutes(210).withNano(0));return i;
    }
    static Tarifa tarifa(String tipo,int idTipo,String estado) {
        Tarifa t=new Tarifa();t.setAnio(2026);t.setIdTipo(idTipo);t.setTipoCobro(tipo);t.setHorasBase(2);
        t.setValorBase(5000.50);t.setValorHoraAdicional(2000);t.setEstado(estado);t.setDescripcion("Tarifa ficticia");return t;
    }
    static int competir(Callable<Boolean> a,Callable<Boolean> b) throws Exception {
        try(ExecutorService pool=Executors.newFixedThreadPool(2)) {
            CountDownLatch inicio=new CountDownLatch(1);
            List<Future<Boolean>> futuros=new ArrayList<>();
            for(Callable<Boolean> accion:List.of(a,b)) futuros.add(pool.submit(() -> {
                inicio.await();try { return accion.call(); } catch(IllegalStateException esperado) { return false; }
            }));
            inicio.countDown(); int exitos=0;
            for(Future<Boolean> f:futuros) if(f.get(20,TimeUnit.SECONDS)) exitos++;
            return exitos;
        }
    }
    public static void main(String[] args) throws Exception {
        System.setProperty("parqueadero.jdbc.url","jdbc:mysql://localhost:3306/"+IntegracionDB.PRUEBAS);
        Files.deleteIfExists(Path.of("target/integracion-modulos-ok.txt"));
        try(Connection c=conectar();Statement s=c.createStatement()) {
            // Solo este esquema de pruebas, sin copiar registros habituales.
            s.execute("SET FOREIGN_KEY_CHECKS=0");
            try { for(String tabla:IntegracionDB.tablas(c)) s.executeUpdate("DELETE FROM `"+tabla+"`"); }
            finally { s.execute("SET FOREIGN_KEY_CHECKS=1"); }
            s.executeUpdate("INSERT INTO rol(id_rol,nombre) VALUES(1,'Pruebas')");
            s.executeUpdate("INSERT INTO usuario(id_usuario,nombre,usuario,contrasena,id_rol) VALUES(1,'Responsable ficticio','pruebas','sin_acceso_real',1)");
            s.executeUpdate("INSERT INTO tipo_vehiculo(id_tipo,nombre) VALUES(1,'Carro prueba'),(2,'Moto prueba')");
            s.executeUpdate("INSERT INTO marca(id_marca,nombre) VALUES(1,'Marca prueba'),(2,'Otra marca')");
            s.executeUpdate("INSERT INTO color(id_color,nombre) VALUES(1,'Azul prueba'),(2,'Rojo prueba')");
            s.executeUpdate("INSERT INTO estado_vehiculo(id_estado,nombre) VALUES(1,'Activo prueba'),(2,'Otro estado')");
            s.executeUpdate("INSERT INTO metodo_pago(id_metodo,nombre,activo) VALUES(1,'Efectivo prueba',1),(2,'Tarjeta prueba',1),(3,'Inactivo prueba',0)");
            s.executeUpdate("INSERT INTO espacio(id_espacio,numero,tipo,estado) VALUES(1,101,'Carro prueba','Libre'),(2,102,'Carro prueba','Disponible'),(3,103,'Carro prueba','Mantenimiento')");
        }
        IntegracionDB.iniciarSesionPruebas();
        ClienteService clientes=new ClienteService(); VehiculoService vehiculos=new VehiculoService();
        TarifaService tarifas=new TarifaService(); IngresoService ingresos=new IngresoService();
        Cliente c=cliente("PRUEBA-001");exigir(clientes.registrar(c),"Crear cliente");
        c=clientes.listar().get(0); c.setNombre("Cliente actualizado");exigir(clientes.actualizar(c),"Actualizar cliente");
        exigir(clientes.listar().get(0).getNombre().equals("Cliente actualizado"),"Persistir cliente");
        rechazar(() -> clientes.registrar(cliente("PRUEBA-001")),"Documento duplicado");
        Cliente invalido=cliente("");rechazar(() -> clientes.registrar(invalido),"Documento vacío");
        final int idCliente=c.getIdCliente();
        Vehiculo v=vehiculo("TEST001",idCliente); exigir(vehiculos.registrar(v),"Crear vehículo");
        v=vehiculos.listar().get(0); v.setIdMarca(2);v.setIdColor(2);v.setIdEstado(2);
        exigir(vehiculos.actualizar(v),"Actualizar relaciones vehículo");
        v=vehiculos.listar().get(0);exigir(v.getIdMarca()==2 && v.getIdColor()==2 && v.getIdEstado()==2,"Persistencia de relaciones");
        rechazar(() -> vehiculos.registrar(vehiculo("TEST001",idCliente)),"Placa duplicada");
        rechazar(() -> clientes.eliminar(idCliente),"Cliente referenciado");
        Tarifa hora=tarifa("HORA",1,"VIGENTE"); exigir(tarifas.crear(hora),"Crear tarifa automática");
        exigir(hora.getCodigoTarifa().matches("TAR-[0-9A-F]{16}"),"Formato de código");
        Tarifa dia=tarifa("DIA",1,"VIGENTE"), mes=tarifa("MES",1,"VIGENTE"), caducada=tarifa("HORA",1,"CADUCADA"), otroTipo=tarifa("HORA",2,"VIGENTE");
        for(Tarifa t:List.of(dia,mes,caducada,otroTipo)) exigir(tarifas.crear(t),"Crear otras tarifas");
        List<Tarifa> listado=tarifas.listar(); exigir(listado.size()==5,"Listar vigentes y caducadas");
        exigir(listado.stream().map(Tarifa::getCodigoTarifa).distinct().count()==5,"Códigos distintos");
        for(Tarifa t:List.of(hora,dia,mes,caducada,otroTipo)) t.setIdTarifa(listado.stream().filter(x->x.getCodigoTarifa().equals(t.getCodigoTarifa())).findFirst().orElseThrow().getIdTarifa());
        Tarifa mala=tarifa("HORA",1,"VIGENTE");mala.setValorBase(Double.NaN);rechazar(()->tarifas.crear(mala),"NaN");
        mala.setValorBase(-1);rechazar(()->tarifas.crear(mala),"Importe negativo");
        final int idVehiculo=v.getIdVehiculo();
        Ingreso entrada=ingreso(idVehiculo,1); exigir(ingresos.registrarIngreso(entrada),"Registrar ingreso");
        Ingreso activo=ingresos.obtenerIngresoActivo(idVehiculo);int idIngreso=activo.getIdIngreso();
        exigir(dato("SELECT estado FROM espacio WHERE id_espacio=1").equals("Ocupado"),"Ocupar espacio");
        exigir(new CatalogoIngresoService().espaciosDisponibles().stream().noneMatch(o->o.id()==1 || o.id()==3),"Excluir ocupado/mantenimiento");
        rechazar(()->ingresos.registrarIngreso(ingreso(idVehiculo,2)),"Ingreso duplicado del vehículo");
        exigir(dato("SELECT estado FROM espacio WHERE id_espacio=2").equals("Disponible"),"Rollback no ocupa espacio");
        rechazar(()->ingresos.registrarSalida(idIngreso,LocalDateTime.now().withNano(0),caducada.getIdTarifa(),1),"Tarifa caducada");
        rechazar(()->ingresos.registrarSalida(idIngreso,LocalDateTime.now().withNano(0),otroTipo.getIdTarifa(),1),"Tipo incompatible");
        rechazar(()->ingresos.registrarSalida(idIngreso,entrada.getFechaEntrada().minusMinutes(1),hora.getIdTarifa(),1),"Fecha inválida");
        LocalDateTime salida=entrada.getFechaEntrada().plusMinutes(210);
        exigir(ingresos.registrarSalida(idIngreso,salida,hora.getIdTarifa(),1),"Salida real con tarifa");
        Ingreso cerrado=ingresos.obtener(idIngreso);
        exigir(cerrado.getTotal()==8000.50 && cerrado.getTiempoHoras()==3.5 && cerrado.getIdTarifa()==hora.getIdTarifa(),"Cobro proporcional y tarifa persistidos");
        exigir(dato("SELECT estado FROM espacio WHERE id_espacio=1").equals("Libre"),"Liberar espacio");
        rechazar(()->ingresos.registrarSalida(idIngreso,salida,hora.getIdTarifa(),1),"Salida duplicada");
        rechazar(()->vehiculos.eliminar(idVehiculo),"Conservar historial de movimientos");
        for(Tarifa t:List.of(dia,mes)) {
            Ingreso i=ingreso(idVehiculo,1); exigir(ingresos.registrarIngreso(i),"Reutilizar espacio liberado");
            int id=ingresos.obtenerIngresoActivo(idVehiculo).getIdIngreso();
            exigir(ingresos.registrarSalida(id,i.getFechaEntrada().plusMinutes(210),t.getIdTarifa(),1),"Salida día/mes");
            exigir(ingresos.obtener(id).getTotal()==5000.50,"Día/mes conserva precio fijo");
        }
        exigir(vehiculos.registrar(vehiculo("TEST002",idCliente)),"Segundo vehículo");
        int segundo=vehiculos.listar().stream().filter(x->x.getPlaca().equals("TEST002")).findFirst().orElseThrow().getIdVehiculo();
        exigir(competir(()->ingresos.registrarIngreso(ingreso(idVehiculo,1)),()->ingresos.registrarIngreso(ingreso(segundo,1)))==1,"Un único ingreso concurrente por espacio");
        Ingreso concurrente=ingresos.listarIngresos().stream().filter(x->x.getFechaSalida()==null).findFirst().orElseThrow();
        exigir(competir(()->ingresos.registrarSalida(concurrente.getIdIngreso(),LocalDateTime.now().withNano(0),hora.getIdTarifa(),1),
                ()->ingresos.registrarSalida(concurrente.getIdIngreso(),LocalDateTime.now().withNano(0),hora.getIdTarifa(),1))==1,"Una única salida concurrente");
        exigir(competir(()->ingresos.registrarIngreso(ingreso(idVehiculo,1)),()->ingresos.registrarIngreso(ingreso(idVehiculo,2)))==1,"Un único ingreso concurrente por vehículo");
        Ingreso ultimo=ingresos.obtenerIngresoActivo(idVehiculo);
        ingresos.registrarSalida(ultimo.getIdIngreso(),LocalDateTime.now().withNano(0),hora.getIdTarifa(),1);
        Cliente borrable=cliente("PRUEBA-BORRAR");exigir(clientes.registrar(borrable),"Crear cliente eliminable");
        int idBorrable=clientes.listar().stream().filter(x->x.getDocumento().equals("PRUEBA-BORRAR")).findFirst().orElseThrow().getIdCliente();
        exigir(vehiculos.registrar(vehiculo("BORRAR",idBorrable)),"Crear vehículo eliminable");
        int vBorrable=vehiculos.listar().stream().filter(x->x.getPlaca().equals("BORRAR")).findFirst().orElseThrow().getIdVehiculo();
        exigir(vehiculos.eliminar(vBorrable) && clientes.eliminar(idBorrable),"Eliminar sin referencias");
        exigir(dato("SELECT COUNT(*) FROM ingreso WHERE fecha_salida IS NULL").equals("0"),"Sin ingresos abiertos tras las pruebas");
        Files.writeString(Path.of("target/integracion-modulos-ok.txt"),"CRUD, tarifas, entradas, salidas, rollback y concurrencia verificados en "+IntegracionDB.PRUEBAS+"\nSQL SHA-256: "+IntegracionDB.huellaSQL());
        System.out.println("OK: módulos completos con MySQL aislado, importes, relaciones, restricciones y concurrencia. Datos habituales intactos.");
    }
}
