package com.example.dao;

import com.example.config.ConexionDB;
import com.example.model.Espacio;
import java.sql.*;
import java.util.*;

/** Todas las operaciones y protecciones persistentes residen en procedimientos MySQL. */
public class EspacioDAO {
    private Connection conectar() {
        Connection c=ConexionDB.conectar();
        if(c==null) throw new IllegalStateException("No se pudo conectar para consultar los espacios.");
        return c;
    }
    public List<Espacio> listar() {
        try(Connection c=conectar();CallableStatement s=c.prepareCall("{CALL sp_listar_espacios()}");ResultSet r=s.executeQuery()) {
            List<Espacio> lista=new ArrayList<>();
            while(r.next()) {
                Espacio e=new Espacio();e.setIdEspacio(r.getInt("id_espacio"));e.setNumero(r.getInt("numero"));
                e.setTipo(r.getString("tipo"));e.setEstado(r.getBoolean("ocupado") ? "Ocupado" : r.getString("estado"));lista.add(e);
            }
            return lista;
        } catch(SQLException e) {throw error(e);}
    }
    public void crear(Espacio espacio) {ejecutar("{CALL sp_insertar_espacio(?,?)}",espacio.getNumero(),espacio.getTipo());}
    public void actualizar(Espacio espacio) {ejecutar("{CALL sp_actualizar_espacio(?,?,?)}",espacio.getIdEspacio(),espacio.getNumero(),espacio.getTipo());}
    public void cambiarEstado(int id,boolean mantenimiento) {ejecutar("{CALL sp_cambiar_estado_espacio(?,?)}",id,mantenimiento ? "Mantenimiento" : "Libre");}
    public void eliminar(int id) {ejecutar("{CALL sp_eliminar_espacio(?)}",id);}
    private void ejecutar(String llamada,Object... parametros) {
        // Las rutinas administran sus transacciones; no iniciar otra en Java.
        try(Connection c=conectar();CallableStatement s=c.prepareCall(llamada)) {
            for(int i=0;i<parametros.length;i++) s.setObject(i+1,parametros[i]);
            s.execute();
        } catch(SQLException e) {throw error(e);}
    }
    private RuntimeException error(SQLException e) {
        return e.getErrorCode()==1062 ? new IllegalStateException("Ya existe un espacio con ese número.",e) : ErrorDatos.convertir(e);
    }
}