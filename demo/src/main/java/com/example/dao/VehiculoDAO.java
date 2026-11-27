package com.example.dao;
import com.example.config.ConexionDB;
import com.example.model.Vehiculo;
import java.sql.*;
import java.util.*;

public class VehiculoDAO {
    private boolean guardar(Vehiculo v,boolean actualizar) {
        String sql="{CALL sp_guardar_vehiculo_catalogos(?,?,?,?,?,?,?,?,?)}";
        try(Connection c=ConexionDB.conectar()) {
            if(c==null) throw new IllegalStateException("No se pudo conectar a la base de datos.");
            try(CallableStatement s=c.prepareCall(sql)) {
                s.setInt(1,actualizar ? v.getIdVehiculo() : 0);
                s.setString(2,v.getPlaca()); s.setInt(3,v.getIdCliente()); s.setInt(4,v.getIdTipo());
                s.setInt(5,v.getIdMarca()); s.setInt(6,v.getIdColor()); s.setInt(7,v.getIdEstado());
                s.setString(8,v.getOtraMarca()); s.setString(9,v.getOtroColor());
                s.execute(); return true;
            }
        } catch(SQLException e) { throw ErrorDatos.convertir(e); }
    }
    public boolean insertar(Vehiculo v) { return guardar(v,false); }
    public boolean actualizar(Vehiculo v) { return guardar(v,true); }
    public boolean eliminar(int id) {
        try(Connection c=ConexionDB.conectar()) {
            if(c==null) throw new IllegalStateException("No se pudo conectar a la base de datos.");
            try(CallableStatement s=c.prepareCall("{CALL sp_eliminar_vehiculo(?)}")) {
                s.setInt(1,id); s.execute(); return true;
            }
        } catch(SQLException e) { throw ErrorDatos.convertir(e); }
    }
    public List<Vehiculo> listar() {
        try(Connection c=ConexionDB.conectar()) {
            if(c==null) throw new IllegalStateException("No se pudieron consultar los vehículos.");
            try(CallableStatement s=c.prepareCall("{CALL sp_listar_vehiculos()}");ResultSet r=s.executeQuery()) {
                List<Vehiculo> lista=new ArrayList<>();
                while(r.next()) {
                    Vehiculo v=new Vehiculo(); v.setIdVehiculo(r.getInt("id_vehiculo")); v.setPlaca(r.getString("placa"));
                    v.setIdCliente(r.getInt("id_cliente")); v.setIdTipo(r.getInt("id_tipo"));
                    v.setIdMarca(r.getInt("id_marca")); v.setIdColor(r.getInt("id_color")); v.setIdEstado(r.getInt("id_estado"));
                    v.setCliente(r.getString("cliente")); v.setTipo(r.getString("tipo")); v.setMarca(r.getString("marca"));
                    v.setColor(r.getString("color")); v.setEstado(r.getString("estado")); lista.add(v);
                }
                return lista;
            }
        } catch(SQLException e) { throw ErrorDatos.convertir(e); }
    }
}
