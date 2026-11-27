package com.example.dao;
import com.example.config.ConexionDB;
import com.example.model.Marca;
import java.sql.*;
import java.util.*;
public class MarcaDAO {
    public List<Marca> listar() {
        try(Connection c=ConexionDB.conectar()) {
            if(c==null) throw new IllegalStateException("No se pudo consultar el catálogo.");
            try(CallableStatement s=c.prepareCall("{CALL sp_listar_marcas()}");ResultSet r=s.executeQuery()) {
                List<Marca> lista=new ArrayList<>();
                while(r.next()) {
                    Marca item=new Marca();item.setIdMarca(r.getInt("id_marca"));item.setNombre(r.getString("nombre"));
                    
                    lista.add(item);
                }
                return lista;
            }
        } catch(SQLException e) {throw ErrorDatos.convertir(e);}
    }
}