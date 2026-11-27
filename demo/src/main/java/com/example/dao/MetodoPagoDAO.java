package com.example.dao;

import com.example.config.ConexionDB;
import com.example.model.MetodoPago;
import java.sql.*;
import java.util.*;

public class MetodoPagoDAO {
    public List<MetodoPago> activos() {return consultar("{CALL sp_listar_metodos_activos()}",null);}
    public List<MetodoPago> listar(int actor) {return consultar("{CALL sp_listar_metodos_pago(?)}",actor);}
    private List<MetodoPago> consultar(String llamada,Integer actor) {
        try(Connection c=ConexionDB.conectar()) {
            if(c==null) throw new SQLException("Sin conexion");
            try(CallableStatement s=c.prepareCall(llamada)) {
                if(actor!=null) s.setInt(1,actor);
                try(ResultSet r=s.executeQuery()) {
                    List<MetodoPago> lista=new ArrayList<>();
                    while(r.next()) {
                        MetodoPago m=new MetodoPago();m.setIdMetodo(r.getInt("id_metodo"));m.setNombre(r.getString("nombre"));
                        m.setDescripcion(r.getString("descripcion"));m.setActivo(r.getBoolean("activo"));lista.add(m);
                    }
                    return lista;
                }
            }
        } catch(SQLException e) {throw ErrorDatos.convertir(e);}
    }
    public void guardar(int actor,MetodoPago metodo) {
        try(Connection c=ConexionDB.conectar()) {
            if(c==null) throw new SQLException("Sin conexion");
            try(CallableStatement s=c.prepareCall("{CALL sp_guardar_metodo_pago(?,?,?,?,?)}")) {
                s.setInt(1,actor);s.setInt(2,metodo.getIdMetodo());s.setString(3,metodo.getNombre());
                s.setString(4,metodo.getDescripcion());s.setBoolean(5,metodo.isActivo());s.execute();
            }
        } catch(SQLException e) {
            if(e.getErrorCode()==1062) throw new IllegalArgumentException("Ya existe un método de pago con ese nombre.");
            throw ErrorDatos.convertir(e);
        }
    }
}
