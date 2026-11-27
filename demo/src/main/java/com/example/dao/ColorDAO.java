package com.example.dao;
import com.example.config.ConexionDB;
import com.example.model.Color;
import java.sql.*;
import java.util.*;
public class ColorDAO {
    public List<Color> listar() {
        try(Connection c=ConexionDB.conectar()) {
            if(c==null) throw new IllegalStateException("No se pudo consultar el catálogo.");
            try(CallableStatement s=c.prepareCall("{CALL sp_listar_colores()}");ResultSet r=s.executeQuery()) {
                List<Color> lista=new ArrayList<>();
                while(r.next()) {
                    Color item=new Color();item.setIdColor(r.getInt("id_color"));item.setNombre(r.getString("nombre"));
                    
                    lista.add(item);
                }
                return lista;
            }
        } catch(SQLException e) {throw ErrorDatos.convertir(e);}
    }
}