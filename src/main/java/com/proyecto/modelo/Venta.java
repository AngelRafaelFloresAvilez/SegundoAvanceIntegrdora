package com.proyecto.modelo;

import com.proyecto.estructuras.ListaSimple;
import com.proyecto.estructuras.Nodo;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Venta {

    private String id;
    private LocalDateTime fecha;
    private ListaSimple<DetalleVenta> detalles;
    private String metodoPago;
    private double total;
    private String vendedorId;

    public Venta(String id, LocalDateTime fecha, ListaSimple<DetalleVenta> detalles, String metodoPago, String vendedorId) {
        this.id = id;
        this.fecha = fecha;
        this.detalles = detalles;
        this.metodoPago = metodoPago;
        this.vendedorId = vendedorId;
        this.total = 0;
        Nodo<DetalleVenta> actual = detalles.inicio;
        while (actual != null) {
            total = total + actual.dato.getSubtotal();
            actual = actual.siguiente;
        }
    }

    public String getId() {
        return id;
    }

    public LocalDateTime getFecha() {
        return fecha;
    }

    public String getFechaTexto() {
        return fecha.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
    }

    public ListaSimple<DetalleVenta> getDetalles() {
        return detalles;
    }

    public String getMetodoPago() {
        return metodoPago;
    }

    public double getTotal() {
        return total;
    }

    public String getVendedorId() {
        return vendedorId;
    }

    public int getCantidadTotal() {
        int suma = 0;
        Nodo<DetalleVenta> actual = detalles.inicio;
        while (actual != null) {
            suma = suma + actual.dato.getCantidad();
            actual = actual.siguiente;
        }
        return suma;
    }

    public String getResumen() {
        String texto = "";
        Nodo<DetalleVenta> actual = detalles.inicio;
        while (actual != null) {
            if (!texto.isEmpty()) {
                texto = texto + ", ";
            }
            texto = texto + actual.dato.getCantidad() + " × " + actual.dato.getNombrePulsera();
            actual = actual.siguiente;
        }
        return texto;
    }
}
