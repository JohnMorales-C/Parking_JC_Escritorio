package com.example.dao;

import com.example.config.ConexionDB;
import com.example.model.*;
import java.sql.*;
import java.util.*;

public class AccesoDAO {
    // No usar record: su toString expondría el hash accidentalmente.
    public static final class Credencial {
        public final Cuenta cuenta;
        public final String hash;
        Credencial(Cuenta cuenta,String hash) {this.cuenta=cuenta;this.hash=hash;}
    }
    private Connection conectar() throws SQLException {
        Connection c=ConexionDB.conectar();if(c==null) throw new SQLException("Sin conexion");return c;
    }
    private Cuenta cuenta(ResultSet r) throws SQLException {
        return new Cuenta(r.getInt("id_usuario"),r.getString("nombre"),r.getString("usuario"),
                r.getInt("id_rol"),r.getString("rol"),r.getBoolean("clave_configurada"));
    }
    public boolean requiereConfiguracion() {
        try(Connection c=conectar();CallableStatement s=c.prepareCall("{CALL sp_estado_acceso()}");ResultSet r=s.executeQuery()) {
            r.next();return r.getBoolean(1);
        } catch(SQLException e) {throw ErrorDatos.convertir(e);}
    }
    public Credencial credencial(String usuario) {
        try(Connection c=conectar();CallableStatement s=c.prepareCall("{CALL sp_login_usuario(?)}")) {
            s.setString(1,usuario);
            try(ResultSet r=s.executeQuery()) {return r.next()?new Credencial(cuenta(r),r.getString("contrasena")):null;}
        } catch(SQLException e) {throw ErrorDatos.convertir(e);}
    }
    public List<Cuenta> listar(int actor) {
        try(Connection c=conectar();CallableStatement s=c.prepareCall("{CALL sp_listar_usuarios(?)}")) {
            s.setInt(1,actor);List<Cuenta> cuentas=new ArrayList<>();
            try(ResultSet r=s.executeQuery()) {while(r.next()) cuentas.add(cuenta(r));}return cuentas;
        } catch(SQLException e) {throw ErrorDatos.convertir(e);}
    }
    public List<OpcionIngreso> roles(int actor) {
        try(Connection c=conectar();CallableStatement s=c.prepareCall("{CALL sp_listar_roles_acceso(?)}")) {
            s.setInt(1,actor);List<OpcionIngreso> roles=new ArrayList<>();roles.add(new OpcionIngreso(0,"Sin acceso"));
            try(ResultSet r=s.executeQuery()) {while(r.next()) roles.add(new OpcionIngreso(r.getInt(1),r.getString(2)));}return roles;
        } catch(SQLException e) {throw ErrorDatos.convertir(e);}
    }
    public void configurar(String nombre,String usuario,String hash) {ejecutar("{CALL sp_configurar_administrador(?,?,?)}",nombre,usuario,hash);}
    public void guardar(int actor,int id,String nombre,String usuario,int rol,String hash) {
        ejecutar("{CALL sp_guardar_usuario(?,?,?,?,?,?)}",actor,id,nombre,usuario,rol,hash);
    }
    public void cambiarClave(int id,String anterior,String nueva) {ejecutar("{CALL sp_cambiar_clave(?,?,?)}",id,anterior,nueva);}
    private void ejecutar(String sql,Object... valores) {
        try(Connection c=conectar();CallableStatement s=c.prepareCall(sql)) {
            for(int i=0;i<valores.length;i++) s.setObject(i+1,valores[i]);s.execute();
        } catch(SQLException e) {
            if(e.getErrorCode()==1062) throw new IllegalArgumentException("Ese nombre de usuario ya existe. Elige otro.");
            throw ErrorDatos.convertir(e);
        }
    }
}
