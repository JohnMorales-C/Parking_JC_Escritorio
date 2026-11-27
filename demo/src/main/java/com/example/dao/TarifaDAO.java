package com.example.dao;

import com.example.config.ConexionDB;
import com.example.model.Tarifa;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO para la entidad Tarifa.
 */
public class TarifaDAO {

    private final java.util.function.Supplier<Connection> conexiones;
    private final java.util.function.Supplier<String> codigos;

    public TarifaDAO() {
        this(ConexionDB::conectar, () -> "TAR-" + java.util.UUID.randomUUID()
                .toString().replace("-", "").substring(0, 16).toUpperCase(java.util.Locale.ROOT));
    }

    TarifaDAO(java.util.function.Supplier<Connection> conexiones, java.util.function.Supplier<String> codigos) {
        this.conexiones = conexiones;
        this.codigos = codigos;
    }
    public boolean actualizar(Tarifa t) {
        try(Connection c=conexiones.get()) {
            if(c==null)throw new SQLException("Sin conexión");
            try(CallableStatement s=c.prepareCall("{CALL sp_actualizar_tarifa(?,?,?,?,?,?,?,?,?)}")){
                s.setInt(1,t.getIdTarifa());s.setInt(2,t.getAnio());s.setInt(3,t.getIdTipo());s.setString(4,t.getTipoCobro());s.setInt(5,t.getHorasBase());s.setBigDecimal(6,java.math.BigDecimal.valueOf(t.getValorBase()));s.setBigDecimal(7,java.math.BigDecimal.valueOf(t.getValorHoraAdicional()));s.setString(8,t.getEstado());s.setString(9,t.getDescripcion());
                s.execute();return true;
            }
        }catch(SQLException e){throw ErrorDatos.convertir(e);}
    }
    public boolean eliminar(int id) {
        try(Connection c=conexiones.get()){
            if(c==null)throw new SQLException("Sin conexión");
            try(CallableStatement s=c.prepareCall("{CALL sp_eliminar_tarifa(?)}")){s.setInt(1,id);s.execute();return true;}
        }catch(SQLException e){throw ErrorDatos.convertir(e);}
    }

    /**
     * Inserta una nueva tarifa.
     */
    public boolean insertar(Tarifa t) {
        // El índice UNIQUE existente arbitra también inserciones concurrentes.
        // No usar MAX+1 ni limitar la búsqueda a las tarifas vigentes.
        try (Connection conn = conexiones.get()) {
            if (conn == null) return false;
            for (int intento = 0; intento < 5; intento++) {
                String codigo = codigos.get();
                try (CallableStatement cs = conn.prepareCall("{CALL sp_insertar_tarifa(?,?,?,?,?,?,?,?,?)}")) {
                    cs.setString(1, codigo);
                    cs.setInt(2, t.getAnio());
                    cs.setInt(3, t.getIdTipo());
                    cs.setString(4, t.getTipoCobro());
                    cs.setInt(5, t.getHorasBase());
                    cs.setDouble(6, t.getValorBase());
                    cs.setDouble(7, t.getValorHoraAdicional());
                    cs.setString(8, t.getEstado());
                    cs.setString(9, t.getDescripcion());
                    cs.execute();
                    t.setCodigoTarifa(codigo);
                    return true;
                } catch (SQLException e) {
                    if (e.getErrorCode() != 1062) throw e;
                    // Reintentar solo si se duplicó este código, no otra restricción.
                    try (CallableStatement ps = conn.prepareCall(
                            "{CALL sp_existe_codigo_tarifa(?)}")) {
                        ps.setString(1, codigo);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (!rs.next()) throw e;
                        }
                    }
                }
            }
        } catch (SQLException e) {
            throw ErrorDatos.convertir(e);
        }
        return false;
    }

    /**
     * Lista tarifas vigentes.
     */
    public List<Tarifa> listar() {

        List<Tarifa> tarifas = new ArrayList<>();

        try {

            Connection conn = ConexionDB.conectar();
            if (conn == null) return tarifas;

            String sql = "{CALL sp_listar_tarifas()}";

            CallableStatement ps = conn.prepareCall(sql);

            ResultSet rs = ps.executeQuery();

            while (rs.next()) {

                Tarifa t = new Tarifa();

                t.setIdTarifa(rs.getInt("id_tarifa"));
                t.setCodigoTarifa(rs.getString("codigo_tarifa"));
                t.setAnio(rs.getInt("anio"));
                t.setIdTipo(rs.getInt("id_tipo"));
                t.setTipoCobro(rs.getString("tipo_cobro"));
                t.setHorasBase(rs.getInt("horas_base"));
                t.setValorBase(rs.getDouble("valor_base"));
                t.setValorHoraAdicional(rs.getDouble("valor_hora_adicional"));
                t.setEstado(rs.getString("estado"));
                t.setDescripcion(rs.getString("descripcion"));

                t.setUtilizada(rs.getBoolean("utilizada"));
                tarifas.add(t);
            }

            rs.close();
            ps.close();
            conn.close();

        } catch (Exception e) {
            System.out.println("Error al listar tarifas: " + e.getMessage());
        }

        return tarifas;
    }

    /**
     * Obtiene tarifa vigente.
     */
    public Tarifa obtenerTarifaVigente(int idTipo, String tipoCobro) {

        Tarifa t = null;

        try {

            Connection conn = ConexionDB.conectar();
            if (conn == null) return null;

            String sql = "{CALL sp_obtener_tarifa_vigente(?,?)}";

            CallableStatement ps = conn.prepareCall(sql);

            ps.setInt(1, idTipo);
            ps.setString(2, tipoCobro);

            ResultSet rs = ps.executeQuery();

            if (rs.next()) {

                t = new Tarifa();

                t.setIdTarifa(rs.getInt("id_tarifa"));
                t.setCodigoTarifa(rs.getString("codigo_tarifa"));
                t.setAnio(rs.getInt("anio"));
                t.setIdTipo(rs.getInt("id_tipo"));
                t.setTipoCobro(rs.getString("tipo_cobro"));
                t.setHorasBase(rs.getInt("horas_base"));
                t.setValorBase(rs.getDouble("valor_base"));
                t.setValorHoraAdicional(rs.getDouble("valor_hora_adicional"));
                t.setEstado(rs.getString("estado"));
                t.setDescripcion(rs.getString("descripcion"));
            }

            rs.close();
            ps.close();
            conn.close();

        } catch (Exception e) {
            System.out.println("Error al obtener tarifa vigente: " + e.getMessage());
        }

        return t;
    }
}
