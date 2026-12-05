package com.proyecto.modelo;

public class Alerta {

    private String tipo;
    private String id;
    private String nombre;
    private double actual;
    private double minimo;

    public Alerta(String tipo, String id, String nombre, double actual, double minimo) {
        this.tipo = tipo;
        this.id = id;
        this.nombre = nombre;
        this.actual = actual;
        this.minimo = minimo;
    }

    public String getTipo() {
        return tipo;
    }

    public String getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public double getActual() {
        return actual;
    }

    public double getMinimo() {
        return minimo;
    }

    public String getClase() {
        if (actual <= 0) {
            return "rojo";
        }
        return "ambar";
    }
}
