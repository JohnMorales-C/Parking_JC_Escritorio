package com.example;

import com.example.config.ConexionDB;
import java.sql.*;
import java.nio.file.*;
import java.util.*;

/** Herramienta explícita de preparación/prueba/despliegue. Nunca copia datos personales. */
public class IntegracionDB {
    public static final String USUARIO_PRUEBA="admin_pruebas_acceso";
    public static final String CLAVE_PRUEBA="Solo-base-aislada-2026!";
    public static void iniciarSesionPruebas() throws Exception {
        System.setProperty("parqueadero.jdbc.url","jdbc:mysql://localhost:3306/"+PRUEBAS);
        try(Connection c=conectar()) {if(!PRUEBAS.equals(c.getCatalog())) throw new IllegalStateException("Solo pruebas aisladas");}
        var acceso=new com.example.security.AccesoService();
        if(acceso.requiereConfiguracion()) acceso.configurar("Administrador ficticio",USUARIO_PRUEBA,CLAVE_PRUEBA.toCharArray(),CLAVE_PRUEBA.toCharArray());
        acceso.ingresar(USUARIO_PRUEBA,CLAVE_PRUEBA.toCharArray());
    }
    public static final String PRUEBAS = "parqueadero_jc_pruebas_modulos";
    static final Path RESPALDO = Path.of("target/respaldo-procedimientos-20261006.sql");
    static String huellaSQL() throws Exception {
        return HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256")
                .digest(Files.readAllBytes(Path.of("STORED_PROCEDURES.sql"))));
    }
    static Map<String,String> huellasDatos(Connection c) throws Exception {
        Map<String,String> resultado=new TreeMap<>();
        for(String tabla:tablas(c)) {
            var digest=java.security.MessageDigest.getInstance("SHA-256");
            try(Statement s=c.createStatement();ResultSet r=s.executeQuery("SELECT * FROM `"+tabla+"` ORDER BY 1")) {
                int columnas=r.getMetaData().getColumnCount();
                while(r.next()) for(int i=1;i<=columnas;i++) {
                    String v=r.getString(i);
                    digest.update((v==null ? "N;" : v.length()+":"+v+";").getBytes(java.nio.charset.StandardCharsets.UTF_8));
                }
            }
            resultado.put(tabla,HexFormat.of().formatHex(digest.digest()));
        }
        return resultado;
    }
    static List<String> tablas(Connection c) throws SQLException {
        List<String> nombres = new ArrayList<>();
        try (Statement s=c.createStatement(); ResultSet r=s.executeQuery("SHOW TABLES")) {
            while(r.next()) nombres.add(r.getString(1));
        }
        return nombres;
    }
    public static Connection conectar() throws SQLException {
        Connection c=ConexionDB.conectar();
        if(c==null) throw new SQLException("No se pudo conectar");
        return c;
    }
    static List<String> procedimientos(Connection c) throws SQLException {
        List<String> nombres=new ArrayList<>();
        try(Statement s=c.createStatement();ResultSet r=s.executeQuery("SELECT ROUTINE_NAME FROM information_schema.ROUTINES WHERE ROUTINE_SCHEMA=DATABASE() AND ROUTINE_TYPE='PROCEDURE' ORDER BY ROUTINE_NAME")) {
            while(r.next()) nombres.add(r.getString(1));
        }
        return nombres;
    }
    static void instalar(Connection c) throws Exception {
        String sql=Files.readString(Path.of("STORED_PROCEDURES.sql"));
        // Archivo controlado del proyecto: una rutina por bloque delimitado con $$.
        sql=sql.replaceAll("(?m)^--.*$", "").replaceAll("(?im)^USE\\s+parqueadero_jc\\s*;", "")
                .replaceAll("(?im)^DELIMITER.*$", "");
        try(Statement s=c.createStatement()) {
            for(String bloque:sql.split("\\$\\$")) {
                String sentencia=bloque.trim();
                if(!sentencia.isEmpty()) s.execute(sentencia);
            }
        }
    }
    public static void main(String[] args) throws Exception {
        if(args.length!=1) throw new IllegalArgumentException("preparar | instalar-pruebas | desplegar");
        try(Connection c=conectar(); Statement s=c.createStatement()) {
            if(!"parqueadero_jc".equals(c.getCatalog())) throw new IllegalStateException("Ejecutar desde configuración principal");
            if(args[0].equals("preparar") || args[0].equals("completar-estructura")) {
                StringBuilder copia=new StringBuilder("USE parqueadero_jc;\nDELIMITER $$\n");
                for(String nombre:procedimientos(c)) {
                    try(ResultSet r=s.executeQuery("SHOW CREATE PROCEDURE `"+nombre+"`")) {
                        r.next(); copia.append("DROP PROCEDURE IF EXISTS `").append(nombre).append("` $$\n")
                                .append(r.getString(3)).append(" $$\n");
                    }
                }
                copia.append("DELIMITER ;\n");
                if(args[0].equals("preparar")) Files.writeString(RESPALDO,copia.toString(),StandardOpenOption.CREATE_NEW);
                List<String> ddl=new ArrayList<>();
                for(String nombre:tablas(c)) {
                    try(ResultSet r=s.executeQuery("SHOW CREATE TABLE `"+nombre+"`")) {
                        r.next(); ddl.add(r.getString(2).replaceAll("AUTO_INCREMENT=\\d+", "AUTO_INCREMENT=1"));
                    }
                }
                if(args[0].equals("preparar")) s.execute("CREATE DATABASE `"+PRUEBAS+"` CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci");
                c.setCatalog(PRUEBAS);
                if(!tablas(c).isEmpty()) throw new IllegalStateException("La base de pruebas debe estar vacía para preparar estructura");
                try(Statement destino=c.createStatement()) {
                    destino.execute("SET FOREIGN_KEY_CHECKS=0");
                    try { for(String sentencia:ddl) destino.execute(sentencia); }
                    finally { destino.execute("SET FOREIGN_KEY_CHECKS=1"); }
                }
                System.out.println("Respaldo de rutinas guardado. Base aislada creada con estructura y sin datos habituales.");
            } else if(args[0].equals("respaldar")) {
                StringBuilder copia=new StringBuilder("USE parqueadero_jc;\nDELIMITER $$\n");
                for(String nombre:procedimientos(c)) {
                    try(ResultSet r=s.executeQuery("SHOW CREATE PROCEDURE `"+nombre+"`")) {
                        r.next(); copia.append("DROP PROCEDURE IF EXISTS `").append(nombre).append("` $$\n")
                                .append(r.getString(3)).append(" $$\n");
                    }
                }
                copia.append("DELIMITER ;\n");
                Path respaldo=Path.of("target/respaldo-procedimientos-"+java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"))+".sql");
                Files.writeString(respaldo,copia.toString(),StandardOpenOption.CREATE_NEW);
                System.out.println("Respaldo: "+respaldo);
            } else if(args[0].equals("estado-acceso")) {
                System.out.println("Requiere configurar administrador: "+new com.example.dao.AccesoDAO().requiereConfiguracion());
            } else if(args[0].equals("instalar-pruebas")) {
                c.setCatalog(PRUEBAS); instalar(c);
                System.out.println("Procedimientos en pruebas: "+procedimientos(c).size());
            } else if(args[0].equals("desplegar")) {
                if(!Files.exists(Path.of("target/integracion-modulos-ok.txt"))) throw new IllegalStateException("Falta prueba integrada aprobada");
                if(!Files.readString(Path.of("target/integracion-modulos-ok.txt")).contains(huellaSQL()))
                    throw new IllegalStateException("El SQL cambió después de probarse");
                Map<String,String> antes=huellasDatos(c);
                instalar(c);
                if(!antes.equals(huellasDatos(c))) throw new IllegalStateException("Los datos cambiaron durante el despliegue; revisar antes de continuar");
                Files.writeString(Path.of("target/despliegue-modulos-ok.txt"),procedimientos(c).size()+" rutinas instaladas; huellas de las "+antes.size()+" tablas idénticas antes/después. SQL SHA-256: "+huellaSQL());
                System.out.println("Procedimientos instalados: "+procedimientos(c));
                System.out.println("Verificado: los registros de las 13 tablas permanecen idénticos.");
            } else throw new IllegalArgumentException("Acción desconocida");
        }
    }
}
