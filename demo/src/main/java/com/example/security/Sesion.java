package com.example.security;

import com.example.dao.AccesoDAO;
import com.example.model.Cuenta;
import java.util.Objects;
import java.sql.Connection;
import java.sql.CallableStatement;
import java.sql.SQLException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

/** Una sesión por proceso. Cada operación valida vigencia, clave y rol contra MySQL. */
public final class Sesion {
    private static volatile AccesoDAO.Credencial sesion;
    private Sesion() {}
    static void iniciar(AccesoDAO.Credencial credencial) {sesion=credencial;}
    public static void cerrar() {sesion=null;}
    /** No llama a exigir(): evita recursión al consultar la credencial de la sesión. */
    public static void establecerAuditoria(Connection connection) throws SQLException {
        AccesoDAO.Credencial current=sesion;
        try(CallableStatement s=connection.prepareCall("{CALL sp_contexto_auditoria(?,?,?)}")) {
            if(current==null) {s.setNull(1,java.sql.Types.INTEGER);s.setNull(2,java.sql.Types.CHAR);}
            else {
                s.setInt(1,current.cuenta.id());
                try {s.setString(2,HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(current.hash.getBytes(StandardCharsets.UTF_8))));}
                catch(java.security.NoSuchAlgorithmException e){throw new IllegalStateException(e);}
            }
            s.setString(3,"JAVA");s.execute();
        }
    }
    public static Cuenta exigir() {
        AccesoDAO.Credencial anterior=sesion;
        if(anterior==null) throw new IllegalStateException("Inicia sesión para continuar.");
        AccesoDAO.Credencial actual=new AccesoDAO().credencial(anterior.cuenta.usuario());
        if(actual==null || actual.cuenta.id()!=anterior.cuenta.id() || !actual.cuenta.habilitada()
                || !Objects.equals(actual.hash,anterior.hash)) {
            sesion=null;throw new IllegalStateException("Tu sesión ya no es válida. Vuelve a iniciar sesión.");
        }
        // Un cambio de rol se aplica a la siguiente operación.
        return actual.cuenta;
    }
    public static Cuenta administrador() {
        Cuenta cuenta=exigir();if(!cuenta.administrador()) throw new IllegalStateException("Esta acción requiere el rol Administrador.");return cuenta;
    }
}
