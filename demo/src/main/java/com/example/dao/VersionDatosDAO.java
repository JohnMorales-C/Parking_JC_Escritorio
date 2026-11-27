package com.example.dao;

import com.example.config.ConexionDB;
import com.example.security.Sesion;
import java.sql.*;

public final class VersionDatosDAO {
    public String consultar() {
        int actor=Sesion.exigir().id();
        try(Connection c=ConexionDB.conectar()) {
            if(c==null)throw new SQLException("Sin conexión");
            try(CallableStatement s=c.prepareCall("{CALL sp_version_datos(?)}")) {
                s.setQueryTimeout(5);s.setInt(1,actor);
                try(ResultSet r=s.executeQuery()){if(!r.next())throw new SQLException("Sin versión");return r.getString("version");}
            }
        }catch(SQLException e){throw ErrorDatos.convertir(e);}
    }
}
