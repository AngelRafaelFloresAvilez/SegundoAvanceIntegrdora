package com.proyecto.estructuras;

public class Cola<T> {
    public Nodo<T> frente = null;
    public Nodo<T> fin = null;
    private int cantidad = 0;

    public void encolar(T dato) {
        Nodo<T> nuevo = new Nodo<>(dato);
        if (frente == null) {
            frente = nuevo;
            fin = nuevo;
        } else {
            fin.siguiente = nuevo;
            fin = nuevo;
        }
        cantidad++;
    }

    public T desencolar() {
        if (frente == null) {
            throw new IllegalStateException("La cola no tiene datos");
        }
        T valor = frente.dato;
        frente = frente.siguiente;
        if (frente == null) {
            fin = null;
        }
        cantidad--;
        return valor;
    }

    public T peek() {
        if (frente == null) {
            throw new IllegalStateException("La cola no tiene datos");
        }
        return frente.dato;
    }

    public boolean estaVacia() {
        return frente == null;
    }

    public int tamanio() {
        return cantidad;
    }

    public Object[] aArreglo() {
        Object[] arreglo = new Object[cantidad];
        Nodo<T> actual = frente;
        int i = 0;
        while (actual != null) {
            arreglo[i] = actual.dato;
            actual = actual.siguiente;
            i++;
        }
        return arreglo;
    }
}
