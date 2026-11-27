package com.example.dao;
import com.example.config.ConexionDB;
import com.example.model.EstadoVehiculo;
import java.sql.*;
import java.util.*;
public class EstadoVehiculoDAO {
    public List<EstadoVehiculo> listar() {
        try(Connection c=ConexionDB.conectar()) {
            if(c==null) throw new IllegalStateException("No se pudo consultar el catálogo.");
            try(CallableStatement s=c.prepareCall("{CALL sp_listar_estados_vehiculo()}");ResultSet r=s.executeQuery()) {
                List<EstadoVehiculo> lista=new ArrayList<>();
                while(r.next()) {
                    EstadoVehiculo item=new EstadoVehiculo();item.setIdEstado(r.getInt("id_estado"));item.setNombre(r.getString("nombre"));
                    
                    lista.add(item);
                }
                return lista;
            }
        } catch(SQLException e) {throw ErrorDatos.convertir(e);}
    }
}