package com.example.dao;

import com.example.config.ConexionDB;
import com.example.model.Ingreso;
import com.example.model.Tarifa;
import java.sql.*;
import java.time.LocalDateTime;
import java.time.Duration;
import java.util.*;

public class IngresoDAO {
    private final java.util.function.Supplier<Connection> conexiones;
    public IngresoDAO() { this(ConexionDB::conectar); }
    IngresoDAO(java.util.function.Supplier<Connection> conexiones) { this.conexiones = conexiones; }

    public boolean registrarIngreso(Ingreso i) {
        // La rutina controla la transacción y los bloqueos, incluso para clientes externos.
        try(Connection c=conexiones.get()) {
            if(c==null) throw new IllegalStateException("No se pudo conectar a la base de datos.");
            try(CallableStatement s=c.prepareCall("{CALL sp_registrar_ingreso(?,?,?,?)}")) {
                s.setInt(1,i.getIdVehiculo()); s.setInt(2,i.getIdEspacio()); s.setInt(3,i.getIdUsuario());
                s.setTimestamp(4,Timestamp.valueOf(i.getFechaEntrada().withNano(0))); s.execute(); return true;
            }
        } catch(SQLException e) { throw ErrorDatos.convertir(e); }
    }

    public boolean registrarSalida(int idIngreso, LocalDateTime fecha, int idTarifa, int idMetodo) {
        return registrarSalida(idIngreso,fecha,idTarifa,idMetodo,null);
    }
    public boolean registrarSalida(int idIngreso, LocalDateTime fecha, int idTarifa, int idMetodo,Double totalEsperado) {
        try(Connection c=conexiones.get()) {
            if(c==null) throw new IllegalStateException("No se pudo conectar a la base de datos.");
            try(CallableStatement s=c.prepareCall("{CALL sp_registrar_salida_cotizada(?,?,?,?,?)}")) {
                s.setInt(1,idIngreso); s.setTimestamp(2,Timestamp.valueOf(fecha)); s.setInt(3,idTarifa);
                s.setInt(4,idMetodo);
                if(totalEsperado==null)s.setNull(5,Types.DECIMAL);else s.setBigDecimal(5,java.math.BigDecimal.valueOf(totalEsperado).setScale(2,java.math.RoundingMode.HALF_UP));
                s.execute(); return true;
            }
        } catch(SQLException e) { throw ErrorDatos.convertir(e); }
    }

    public List<Ingreso> listar() {
        return consultar("{CALL sp_listar_ingresos()}", null);
    }
    public Ingreso obtener(int id) {
        return consultar("{CALL sp_obtener_ingreso(?)}",id).stream().findFirst().orElse(null);
    }
    public Ingreso obtenerIngresoActivo(int idVehiculo) {
        return consultar("{CALL sp_obtener_ingreso_activo(?)}",idVehiculo).stream().findFirst().orElse(null);
    }
    private List<Ingreso> consultar(String sql,Integer id) {
        try(Connection c=conexiones.get()) {
            if(c==null) throw new IllegalStateException("No se pudo consultar los movimientos.");
            try(CallableStatement s=c.prepareCall(sql)) {
                if(id!=null) s.setInt(1,id);
                try(ResultSet r=s.executeQuery()) {
                    List<Ingreso> lista=new ArrayList<>();
                    while(r.next()) {
                        Ingreso i=new Ingreso();
                        i.setIdIngreso(r.getInt("id_ingreso")); i.setIdVehiculo(r.getInt("id_vehiculo"));
                        i.setIdEspacio(r.getInt("id_espacio")); i.setIdUsuario(r.getInt("id_usuario"));
                        i.setFechaEntrada(r.getTimestamp("fecha_entrada").toLocalDateTime());
                        Timestamp salida=r.getTimestamp("fecha_salida");
                        if(salida!=null) i.setFechaSalida(salida.toLocalDateTime());
                        i.setTiempoHoras(salida==null ? Math.max(0,Duration.between(i.getFechaEntrada(),LocalDateTime.now()).toMinutes()/60.0) : r.getDouble("tiempo_horas"));
                        i.setTotal(r.getDouble("total")); i.setIdTarifa(r.getInt("id_tarifa"));
                        i.setIdMetodo(r.getInt("id_metodo"));i.setMetodoPago(r.getString("metodo_pago"));
                        if(r.getString("historico_codigo")!=null)i.setCobroHistorico(new com.example.model.CobroHistorico(r.getString("historico_codigo"),r.getInt("historico_anio"),r.getString("historico_tipo"),r.getInt("historico_horas_base"),r.getBigDecimal("historico_valor_base"),r.getBigDecimal("historico_adicional"),r.getLong("historico_minutos"),r.getString("historico_usuario"),r.getString("historico_placa"),r.getString("historico_vehiculo"),r.getString("historico_regla")));
                        lista.add(i);
                    }
                    return lista;
                }
            }
        } catch(SQLException e) { throw ErrorDatos.convertir(e); }
    }
    public List<Tarifa> tarifasParaSalida(int idIngreso) {
        try(Connection c=conexiones.get()) {
            if(c==null) throw new IllegalStateException("No se pudo consultar las tarifas.");
            try(CallableStatement s=c.prepareCall("{CALL sp_listar_tarifas_salida(?)}")) {
                s.setInt(1,idIngreso);
                try(ResultSet r=s.executeQuery()) {
                    List<Tarifa> lista=new ArrayList<>();
                    while(r.next()) {
                        Tarifa t=new Tarifa(); t.setIdTarifa(r.getInt("id_tarifa"));
                        t.setCodigoTarifa(r.getString("codigo_tarifa")); t.setAnio(r.getInt("anio"));
                        t.setIdTipo(r.getInt("id_tipo")); t.setTipoCobro(r.getString("tipo_cobro"));
                        t.setHorasBase(r.getInt("horas_base")); t.setValorBase(r.getDouble("valor_base"));
                        t.setValorHoraAdicional(r.getDouble("valor_hora_adicional")); t.setEstado(r.getString("estado"));
                        t.setDescripcion(r.getString("descripcion")); lista.add(t);
                    }
                    return lista;
                }
            }
        } catch(SQLException e) { throw ErrorDatos.convertir(e); }
    }
}
