package com.example.model;
import java.math.BigDecimal;
/** Valores efectivamente aplicados al cerrar la visita, nunca recalculados. */
public record CobroHistorico(String codigoTarifa,int anio,String tipoCobro,int horasBase,BigDecimal valorBase,BigDecimal valorHoraAdicional,long minutos,String usuarioSalida,String placa,String tipoVehiculo,String reglaCalculo) {
    public boolean tieneAdicionalPeriodo(){return "DIA24_EXTRA".equals(reglaCalculo)||"MES30_EXTRA".equals(reglaCalculo);}
    public long minutosIncluidos(){return "DIA24_EXTRA".equals(reglaCalculo)?1440:"MES30_EXTRA".equals(reglaCalculo)?43200:0;}
    public long minutosAdicionales(){return tieneAdicionalPeriodo()?Math.max(0,minutos-minutosIncluidos()):0;}
    public CobroHistorico(String codigoTarifa,int anio,String tipoCobro,int horasBase,BigDecimal valorBase,BigDecimal valorHoraAdicional,long minutos,String usuarioSalida,String placa,String tipoVehiculo){
        this(codigoTarifa,anio,tipoCobro,horasBase,valorBase,valorHoraAdicional,minutos,usuarioSalida,placa,tipoVehiculo,"ANTERIOR");
    }
}
