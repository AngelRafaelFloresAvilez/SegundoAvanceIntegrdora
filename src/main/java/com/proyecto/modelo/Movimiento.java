package com.proyecto.modelo;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Movimiento {

    private LocalDateTime fecha;
    private String tipo;
    private String categoria;
    private String referencia;
    private String detalle;
    private double cantidad;
    private String usuario;

    public Movimiento(LocalDateTime fecha, String tipo, String categoria, String referencia,
                      String detalle, double cantidad, String usuario) {
        this.fecha = fecha;
        this.tipo = tipo;
        this.categoria = categoria;
        this.referencia = referencia;
        this.detalle = detalle;
        this.cantidad = cantidad;
        this.usuario = usuario;
    }

    public LocalDateTime getFecha() {
        return fecha;
    }

    public String getFechaTexto() {
        return fecha.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
    }

    public String getTipo() {
        return tipo;
    }

    public String getCategoria() {
        return categoria;
    }

    public String getReferencia() {
        return referencia;
    }

    public String getDetalle() {
        return detalle;
    }

    public double getCantidad() {
        return cantidad;
    }

    public String getUsuario() {
        return usuario;
    }
}
