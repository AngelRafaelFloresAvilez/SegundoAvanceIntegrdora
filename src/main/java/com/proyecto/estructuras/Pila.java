package com.proyecto.estructuras;

public class Pila<T> {
    public Nodo<T> cima = null;
    private int cantidad = 0;

    public void push(T dato) {
        Nodo<T> nuevaCima = new Nodo<>(dato);
        nuevaCima.siguiente = cima;
        cima = nuevaCima;
        cantidad++;
    }

    public T pop() {
        if (cima == null) {
            throw new IllegalStateException("La pila no tiene datos");
        }
        T valor = cima.dato;
        cima = cima.siguiente;
        cantidad--;
        return valor;
    }

    public T peek() {
        if (cima == null) {
            throw new IllegalStateException("La pila no tiene datos");
        }
        return cima.dato;
    }

    public boolean estaVacia() {
        return cima == null;
    }

    public int tamanio() {
        return cantidad;
    }

    public Object[] aArreglo(int limite) {
        int tamanio = cantidad;
        if (limite < tamanio) {
            tamanio = limite;
        }
        Object[] arreglo = new Object[tamanio];
        Nodo<T> actual = cima;
        int i = 0;
        while (actual != null && i < tamanio) {
            arreglo[i] = actual.dato;
            actual = actual.siguiente;
            i++;
        }
        return arreglo;
    }

    public Object[] aArreglo() {
        return aArreglo(cantidad);
    }
}
