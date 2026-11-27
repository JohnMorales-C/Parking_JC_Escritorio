package com.example.dao;

import com.example.config.ConexionDB;
import com.example.model.OpcionIngreso;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** Los procedimientos devuelven identidades internas y etiquetas, nunca contraseñas. */
public class CatalogoIngresoDAO {
    public List<OpcionIngreso> vehiculos() {return consultar("{CALL sp_listar_placas_ingreso()}");}
    public List<OpcionIngreso> espaciosDisponibles() {return consultar("{CALL sp_listar_espacios_disponibles()}");}
    public List<OpcionIngreso> espaciosDisponibles(int idVehiculo) {return consultar("{CALL sp_listar_espacios_vehiculo(?)}",idVehiculo);}
    public List<OpcionIngreso> usuarios() {return consultar("{CALL sp_listar_responsables()}");}
    private List<OpcionIngreso> consultar(String llamada,int... parametros) {
        try(Connection c=ConexionDB.conectar()) {
            if(c==null) throw new SQLException("Sin conexión");
            try(CallableStatement s=c.prepareCall(llamada)) {
                for(int i=0;i<parametros.length;i++) s.setInt(i+1,parametros[i]);
                try(ResultSet r=s.executeQuery()) {
                List<OpcionIngreso> opciones=new ArrayList<>();
                while(r.next()) opciones.add(new OpcionIngreso(r.getInt(1),r.getString(2)));
                return opciones;
                }
            }
        } catch(SQLException e) {throw new IllegalStateException("No se pudieron cargar las opciones. Revisa la conexión y pulsa Actualizar opciones.",e);}
    }
}
