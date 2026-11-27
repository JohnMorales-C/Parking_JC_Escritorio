package com.example.dao;
import com.example.config.ConexionDB;
import com.example.security.Sesion;
import java.sql.*;
import java.util.*;

/** Consulta administrativa, sin operaciones de modificación del historial. */
public final class AuditoriaDAO {
 public record Registro(String fecha,String usuario,String nombre,String rol,String origen,String accion,String tabla,long id,String antes,String despues) {}
 public List<Registro> listar(String tabla) {
  int actor=Sesion.administrador().id();
  try(Connection c=ConexionDB.conectar()) {
   if(c==null)throw new SQLException("Sin conexión");
   try(CallableStatement s=c.prepareCall("{CALL sp_listar_auditoria(?,?)}")){
    s.setInt(1,actor);s.setString(2,tabla);List<Registro> rows=new ArrayList<>();
    try(ResultSet r=s.executeQuery()){while(r.next())rows.add(new Registro(r.getString("fecha"),r.getString("usuario"),r.getString("nombre_usuario"),r.getString("rol_usuario"),r.getString("origen"),r.getString("accion"),r.getString("tabla"),r.getLong("id_registro"),r.getString("antes"),r.getString("despues")));}
    return rows;
   }
  }catch(SQLException e){throw ErrorDatos.convertir(e);}
 }
}
