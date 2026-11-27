package com.example.dao;

import com.example.config.ConexionDB;
import com.example.model.*;
import java.sql.*;
import java.util.*;

public class IncidenteDAO {
    private Connection conectar() throws SQLException {
        Connection c=ConexionDB.conectar();if(c==null) throw new SQLException("Sin conexion");return c;
    }
    public List<OpcionIngreso> movimientos() {
        try(Connection c=conectar();CallableStatement s=c.prepareCall("{CALL sp_listar_movimientos_incidente()}");ResultSet r=s.executeQuery()) {
            List<OpcionIngreso> lista=new ArrayList<>();while(r.next()) lista.add(new OpcionIngreso(r.getInt("id_ingreso"),r.getString("etiqueta")));return lista;
        } catch(SQLException e) {throw ErrorDatos.convertir(e);}
    }
    public List<Incidente> listar(Integer ingreso) {
        try(Connection c=conectar();CallableStatement s=c.prepareCall("{CALL sp_listar_incidentes(?)}")) {
            if(ingreso==null) s.setNull(1,Types.INTEGER);else s.setInt(1,ingreso);
            try(ResultSet r=s.executeQuery()) {
                List<Incidente> lista=new ArrayList<>();
                while(r.next()) {
                    Incidente i=new Incidente();i.setIdIncidente(r.getInt("id_incidente"));i.setIdIngreso(r.getInt("id_ingreso"));
                    i.setTipo(r.getString("tipo"));i.setDescripcion(r.getString("descripcion"));
                    Timestamp fecha=r.getTimestamp("fecha");if(fecha!=null) i.setFecha(fecha.toLocalDateTime());
                    i.setPlaca(r.getString("placa"));i.setFechaEntrada(r.getTimestamp("fecha_entrada").toLocalDateTime());lista.add(i);
                }
                return lista;
            }
        } catch(SQLException e) {throw ErrorDatos.convertir(e);}
    }
    public void registrar(Incidente incidente) {
        try(Connection c=conectar();CallableStatement s=c.prepareCall("{CALL sp_insertar_incidente(?,?,?)}")) {
            s.setInt(1,incidente.getIdIngreso());s.setString(2,incidente.getTipo());s.setString(3,incidente.getDescripcion());s.execute();
        } catch(SQLException e) {throw ErrorDatos.convertir(e);}
    }
}
