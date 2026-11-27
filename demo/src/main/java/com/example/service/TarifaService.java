package com.example.service;

import com.example.dao.TarifaDAO;
import com.example.model.Ingreso;
import com.example.model.Tarifa;

import java.time.Duration;
import java.util.List;

/**
 * TarifaService
 */
public class TarifaService {

    private TarifaDAO dao = new TarifaDAO();

    public boolean crear(Tarifa tarifa) { com.example.security.Sesion.administrador();
        tarifa.setEstado("VIGENTE");
        validar(tarifa);
        return dao.insertar(tarifa);
    }
    public boolean actualizar(Tarifa tarifa) {com.example.security.Sesion.administrador();validar(tarifa);return dao.actualizar(tarifa);}
    public boolean eliminar(int id) {com.example.security.Sesion.administrador();return dao.eliminar(id);}
    private void validar(Tarifa tarifa) {
        tarifa.setHorasBase(1);if("HORA".equals(tarifa.getTipoCobro()))tarifa.setValorHoraAdicional(0);
        if(tarifa.getIdTipo()<1 || tarifa.getAnio()<2020 || tarifa.getAnio()>2050
                || tarifa.getHorasBase()<1 || tarifa.getHorasBase()>24)
            throw new IllegalArgumentException("Revisa el tipo de vehículo, año y horas base.");
        if(!Double.isFinite(tarifa.getValorBase()) || !Double.isFinite(tarifa.getValorHoraAdicional())
                || tarifa.getValorBase()<0 || tarifa.getValorHoraAdicional()<0
                || tarifa.getValorBase()>99999999.99 || tarifa.getValorHoraAdicional()>99999999.99)
            throw new IllegalArgumentException("Los importes deben estar entre 0 y 99999999.99.");
        if(!java.util.Set.of("HORA","DIA","MES").contains(String.valueOf(tarifa.getTipoCobro()))
                || !java.util.Set.of("VIGENTE","CADUCADA").contains(String.valueOf(tarifa.getEstado())))
            throw new IllegalArgumentException("Selecciona un tipo de cobro y estado válidos.");
        tarifa.setDescripcion(Validacion.texto(tarifa.getDescripcion(),"Descripción",150,false));
        if(java.math.BigDecimal.valueOf(tarifa.getValorBase()).stripTrailingZeros().scale()>2 || java.math.BigDecimal.valueOf(tarifa.getValorHoraAdicional()).stripTrailingZeros().scale()>2)
            throw new IllegalArgumentException("Los importes admiten máximo dos decimales.");
    }

    public List<Tarifa> listar() { com.example.security.Sesion.exigir();
        return dao.listar();
    }

    public Tarifa obtenerTarifaVigente(int idTipo, String tipoCobro) { com.example.security.Sesion.exigir();
        return dao.obtenerTarifaVigente(idTipo, tipoCobro);
    }

    /**
     * Calcula total a pagar.
     */
    public double calcularTotal(Ingreso ingreso, Tarifa tarifa) {

        if (ingreso.getFechaSalida() == null) {
            return 0;
        }

        long minutos = Duration.between(
                ingreso.getFechaEntrada(),
                ingreso.getFechaSalida()
        ).toMinutes();
        if(minutos<0) throw new IllegalArgumentException("La salida no puede ser anterior a la entrada.");

        double horas = minutos / 60.0;

        ingreso.setTiempoHoras(horas);

        switch (tarifa.getTipoCobro()) {

            case "HORA":
                return java.math.BigDecimal.valueOf(tarifa.getValorBase())
                        .multiply(java.math.BigDecimal.valueOf(minutos)).divide(java.math.BigDecimal.valueOf(60),2,java.math.RoundingMode.HALF_UP)
                        .setScale(2, java.math.RoundingMode.HALF_UP).doubleValue();

            case "DIA":
            case "MES":
                long incluidos="DIA".equals(tarifa.getTipoCobro())?1440:43200;
                return java.math.BigDecimal.valueOf(tarifa.getValorBase())
                        .add(java.math.BigDecimal.valueOf(tarifa.getValorHoraAdicional()).multiply(java.math.BigDecimal.valueOf(Math.max(0,minutos-incluidos))).divide(java.math.BigDecimal.valueOf(60),2,java.math.RoundingMode.HALF_UP))
                        .setScale(2,java.math.RoundingMode.HALF_UP).doubleValue();

            default:
                return 0;
        }
    }
}
