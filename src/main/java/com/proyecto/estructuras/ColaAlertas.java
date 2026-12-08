package com.proyecto.estructuras;

import com.proyecto.modelo.Alerta;

public class ColaAlertas {

    private Cola<Alerta> cola = new Cola<>();

    public void encolar(Alerta nueva) {
        boolean existia = false;
        int vueltas = cola.tamanio();
        while (vueltas > 0) {
            Alerta actual = cola.desencolar();
            if (esMismoElemento(actual, nueva.getTipo(), nueva.getId())) {
                actual = nueva;
                existia = true;
            }
            cola.encolar(actual);
            vueltas--;
        }
        if (!existia) {
            cola.encolar(nueva);
        }
    }

    public Alerta verSiguiente() {
        if (cola.estaVacia()) {
            return null;
        }
        return cola.peek();
    }

    public Alerta atender() {
        if (cola.estaVacia()) {
            return null;
        }
        return cola.desencolar();
    }

    public void retirar(String tipo, String id) {
        int vueltas = cola.tamanio();
        while (vueltas > 0) {
            Alerta actual = cola.desencolar();
            if (!esMismoElemento(actual, tipo, id)) {
                cola.encolar(actual);
            }
            vueltas--;
        }
    }

    public boolean contiene(String tipo, String id) {
        boolean encontrada = false;
        int vueltas = cola.tamanio();
        while (vueltas > 0) {
            Alerta actual = cola.desencolar();
            if (esMismoElemento(actual, tipo, id)) {
                encontrada = true;
            }
            cola.encolar(actual);
            vueltas--;
        }
        return encontrada;
    }

    public Object[] listar() {
        return cola.aArreglo();
    }

    public int tamanio() {
        return cola.tamanio();
    }

    public boolean estaVacia() {
        return cola.estaVacia();
    }

    private boolean esMismoElemento(Alerta alerta, String tipo, String id) {
        return alerta.getTipo().equals(tipo) && alerta.getId().equals(id);
    }
}
