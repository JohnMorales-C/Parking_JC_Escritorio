package com.example.dao;

import com.example.config.ConexionDB;
import com.example.security.Sesion;
import java.sql.*;
import java.util.*;

/** Resumen de autoría, sin exponer los datos privados del historial. */
public final class ResponsableDAO {
    public record Autor(String momento,String fecha,String usuario,String nombre,String rol,String origen) {}
    public List<Autor> consultar(String tabla,long id) {
        int actor=Sesion.exigir().id();
        try(Connection c=ConexionDB.conectar()) {
            if(c==null)throw new SQLException("Sin conexión");
            try(CallableStatement s=c.prepareCall("{CALL sp_responsable_registro(?,?,?)}")) {
                s.setInt(1,actor);s.setString(2,tabla);s.setLong(3,id);
                List<Autor> rows=new ArrayList<>();
                try(ResultSet r=s.executeQuery()) {
                    while(r.next())rows.add(new Autor(r.getString("momento"),r.getString("fecha"),r.getString("usuario"),r.getString("nombre_usuario"),r.getString("rol_usuario"),r.getString("origen")));
                }
                return rows;
            }
        }catch(SQLException e){throw ErrorDatos.convertir(e);}
    }
}
