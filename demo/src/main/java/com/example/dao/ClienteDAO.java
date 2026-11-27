package com.example.dao;
import com.example.config.ConexionDB;
import com.example.model.Cliente;
import java.sql.*;
import java.util.*;

public class ClienteDAO {
    private boolean escribir(Cliente cliente, int id, int operacion) {
        String sql = switch(operacion) {
            case 0 -> "{CALL sp_insertar_cliente(?,?,?,?)}";
            case 1 -> "{CALL sp_actualizar_cliente(?,?,?,?,?)}";
            default -> "{CALL sp_eliminar_cliente(?)}";
        };
        try(Connection c=ConexionDB.conectar()) {
            if(c==null) throw new IllegalStateException("No se pudo conectar a la base de datos.");
            try(CallableStatement s=c.prepareCall(sql)) {
                int p=1;
                if(operacion!=0) s.setInt(p++,id);
                if(cliente!=null) {
                    s.setString(p++,cliente.getNombre()); s.setString(p++,cliente.getDocumento());
                    s.setString(p++,cliente.getTelefono()); s.setString(p,cliente.getCorreo());
                }
                s.execute(); return true;
            }
        } catch(SQLException e) { throw ErrorDatos.convertir(e); }
    }
    public boolean insertar(Cliente c) { return escribir(c,0,0); }
    public boolean actualizar(Cliente c) { return escribir(c,c.getIdCliente(),1); }
    public boolean eliminar(int id) { return escribir(null,id,2); }
    public List<Cliente> listar() {
        try(Connection c=ConexionDB.conectar()) {
            if(c==null) throw new IllegalStateException("No se pudieron consultar los clientes.");
            try(CallableStatement s=c.prepareCall("{CALL sp_listar_clientes()}"); ResultSet r=s.executeQuery()) {
                List<Cliente> lista=new ArrayList<>();
                while(r.next()) {
                    Cliente item=new Cliente(); item.setIdCliente(r.getInt("id_cliente"));
                    item.setNombre(r.getString("nombre")); item.setDocumento(r.getString("documento"));
                    item.setTelefono(r.getString("telefono")); item.setCorreo(r.getString("correo")); lista.add(item);
                }
                return lista;
            }
        } catch(SQLException e) { throw ErrorDatos.convertir(e); }
    }
}