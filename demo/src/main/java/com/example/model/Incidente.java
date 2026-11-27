package com.example.model;

import java.time.LocalDateTime;

public class Incidente {
        private int idIncidente;
    private int idIngreso;
    private String tipo;
    private String descripcion;
    private LocalDateTime fecha;
    private String placa;
    private LocalDateTime fechaEntrada;
    public String getPlaca() {return placa;}
    public void setPlaca(String placa) {this.placa=placa;}
    public LocalDateTime getFechaEntrada() {return fechaEntrada;}
    public void setFechaEntrada(LocalDateTime fechaEntrada) {this.fechaEntrada=fechaEntrada;}

    public int getIdIncidente() { return idIncidente; }
    public void setIdIncidente(int idIncidente) { this.idIncidente = idIncidente; }

    public int getIdIngreso() { return idIngreso; }
    public void setIdIngreso(int idIngreso) { this.idIngreso = idIngreso; }

    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public LocalDateTime getFecha() { return fecha; }
    public void setFecha(LocalDateTime fecha) { this.fecha = fecha; }
}
