package com.proyecto.modelo;

public class Insumo {

    private String idMaterial;
    private double cantidadRequerida;

    public Insumo(String idMaterial, double cantidadRequerida) {
        this.idMaterial = idMaterial;
        this.cantidadRequerida = cantidadRequerida;
    }

    public String getIdMaterial() {
        return idMaterial;
    }

    public double getCantidadRequerida() {
        return cantidadRequerida;
    }

    public String getTexto() {
        if (cantidadRequerida == (int) cantidadRequerida) {
            return idMaterial + ":" + (int) cantidadRequerida;
        }
        return idMaterial + ":" + cantidadRequerida;
    }
}
