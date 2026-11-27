package com.example.dao;
import com.example.config.ConexionDB;
import com.example.model.TipoVehiculo;
import java.sql.*;
import java.util.*;
public class TipoVehiculoDAO {
    public List<TipoVehiculo> listar() {
        try(Connection c=ConexionDB.conectar()) {
            if(c==null) throw new IllegalStateException("No se pudo consultar el catálogo.");
            try(CallableStatement s=c.prepareCall("{CALL sp_listar_tipos_vehiculo()}");ResultSet r=s.executeQuery()) {
                List<TipoVehiculo> lista=new ArrayList<>();
                while(r.next()) {
                    TipoVehiculo item=new TipoVehiculo();item.setIdTipo(r.getInt("id_tipo"));item.setNombre(r.getString("nombre"));
                    item.setDescripcion(r.getString("descripcion"));
                    lista.add(item);
                }
                return lista;
            }
        } catch(SQLException e) {throw ErrorDatos.convertir(e);}
    }
}