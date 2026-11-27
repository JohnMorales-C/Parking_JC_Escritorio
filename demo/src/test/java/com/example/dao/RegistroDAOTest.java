package com.example.dao;

import com.example.model.Ingreso;
import com.example.model.Tarifa;
import java.lang.reflect.*;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;

/** Ejecutable sin MySQL: comprueba límites JDBC, colisiones y transacciones. */
public class RegistroDAOTest {
    static void exigir(boolean valor, String mensaje) { if (!valor) throw new AssertionError(mensaje); }

    @SuppressWarnings("unchecked")
    static <T> T proxy(Class<T> tipo, InvocationHandler h) {
        return (T) Proxy.newProxyInstance(tipo.getClassLoader(), new Class<?>[]{tipo}, h);
    }

    static class JDBC implements InvocationHandler {
        String estado = "Disponible";
        boolean ocupado, falla, duplicadoAjeno;
        int colisiones, ejecuciones, commits, rollbacks, cierres;
        boolean transaccion;
        final List<String> codigos = new ArrayList<>();
        final Map<Integer, Object> enviados = new HashMap<>();
        final Connection conexion = proxy(Connection.class, this);

        @Override public Object invoke(Object p, Method m, Object[] a) {
            return switch (m.getName()) {
                case "prepareCall" -> sentencia(true, (String)a[0]);
                case "prepareStatement" -> sentencia(false, (String)a[0]);
                case "setAutoCommit" -> { transaccion = !(Boolean)a[0]; yield null; }
                case "commit" -> { commits++; yield null; }
                case "rollback" -> { rollbacks++; yield null; }
                case "close" -> { cierres++; yield null; }
                default -> throw new AssertionError("Método inesperado: " + m.getName());
            };
        }

        Object sentencia(boolean llamada, String sql) {
            Map<Integer,Object> parametros = new HashMap<>();
            InvocationHandler h = (p,m,a) -> {
                if (m.getName().startsWith("set")) { parametros.put((Integer)a[0],a[1]); return null; }
                return switch (m.getName()) {
                    case "execute" -> {
                        ejecuciones++;
                        if (sql.contains("tarifa")) codigos.add((String)parametros.get(1));
                        if (falla) throw new SQLException("Fallo simulado", "HY000", 999);
                        if (ejecuciones <= colisiones) throw new SQLException("Duplicado", "23000", 1062);
                        enviados.clear(); enviados.putAll(parametros);
                        yield false;
                    }
                    case "executeQuery" -> {
                        if (sql.contains("estado FROM espacio")) {
                            exigir(sql.endsWith("FOR UPDATE") && transaccion, "Bloquear espacio dentro de transacción");
                            yield filas(estado != null, estado);
                        }
                        if (sql.contains("FROM ingreso")) {
                            exigir(sql.endsWith("FOR UPDATE"), "Comprobar ocupación actual bajo bloqueo");
                            yield filas(ocupado, null);
                        }
                        if (sql.contains("codigo_tarifa")) yield filas(!duplicadoAjeno, null);
                        throw new AssertionError("Consulta inesperada");
                    }
                    case "close" -> null;
                    default -> throw new AssertionError("Método inesperado: " + m.getName());
                };
            };
            return llamada ? proxy(CallableStatement.class,h) : proxy(PreparedStatement.class,h);
        }

        ResultSet filas(boolean existe, String texto) {
            boolean[] primera = {true};
            return proxy(ResultSet.class, (p,m,a) -> switch(m.getName()) {
                case "next" -> { boolean valor = primera[0] && existe; primera[0] = false; yield valor; }
                case "getString" -> texto;
                case "close" -> null;
                default -> throw new AssertionError("Método inesperado: " + m.getName());
            });
        }
    }

    static Tarifa tarifa() {
        Tarifa t = new Tarifa(); t.setCodigoTarifa("MANUAL-IGNORADO"); t.setAnio(2026);
        t.setIdTipo(7); t.setTipoCobro("HORA"); t.setHorasBase(2); t.setValorBase(5000.5);
        t.setValorHoraAdicional(2000); t.setEstado("VIGENTE"); t.setDescripcion("Prueba");
        return t;
    }

    public static void main(String[] args) {
        JDBC jdbc = new JDBC(); jdbc.colisiones = 1;
        Iterator<String> codigos = List.of("TAR-0000000000000001", "TAR-0000000000000002").iterator();
        Tarifa t = tarifa();
        exigir(new TarifaDAO(() -> jdbc.conexion, codigos::next).insertar(t), "Reintentar colisión");
        exigir(t.getCodigoTarifa().equals("TAR-0000000000000002"), "Asignar código solo tras guardar");
        exigir(jdbc.ejecuciones == 2 && jdbc.codigos.stream().allMatch(c -> c.length() <= 20), "Longitud y reintento");
        exigir(jdbc.enviados.equals(Map.of(1,t.getCodigoTarifa(),2,2026,3,7,4,"HORA",5,2,
                6,5000.5,7,2000.0,8,"VIGENTE",9,"Prueba")), "Conservar todos los parámetros de tarifa");
        exigir(jdbc.cierres == 1, "Cerrar conexión");
        for (String caso : List.of("agotado", "ajeno", "error")) {
            JDBC fallo = new JDBC(); fallo.colisiones = 9;
            fallo.duplicadoAjeno = caso.equals("ajeno"); fallo.falla = caso.equals("error");
            Tarifa noGuardada = tarifa();
            boolean ok = false;
            try { ok = new TarifaDAO(() -> fallo.conexion, () -> "TAR-0000000000000001").insertar(noGuardada); }
            catch(IllegalStateException esperado) { exigir(!caso.equals("agotado"), "El agotamiento devuelve false"); }
            exigir(!ok,"No anunciar éxito: " + caso);
            exigir(noGuardada.getCodigoTarifa().equals("MANUAL-IGNORADO"), "No asignar código fallido");
            exigir(fallo.ejecuciones == (caso.equals("agotado") ? 5 : 1), "Reintentos limitados al código duplicado");
        }

        Ingreso ingreso = new Ingreso(); ingreso.setIdVehiculo(42); ingreso.setIdEspacio(8);
        ingreso.setIdUsuario(3); ingreso.setFechaEntrada(LocalDateTime.of(2026,10,6,12,0));
        JDBC libre = new JDBC();
        exigir(new IngresoDAO(() -> libre.conexion).registrarIngreso(ingreso), "Ingreso disponible");
        exigir(libre.commits == 0 && libre.rollbacks == 0, "La transacción pertenece al procedimiento");
        exigir(libre.enviados.equals(Map.of(1,42,2,8,3,3,4,Timestamp.valueOf(ingreso.getFechaEntrada()))), "Guardar IDs internos");
        // Los bloqueos y rollback se verifican ahora contra MySQL en ModulosIntegracionTest.
        System.out.println("OK: códigos únicos con colisión/reintentos y parámetros JDBC. Sin base real; transacciones verificadas en integración.");
    }
}
