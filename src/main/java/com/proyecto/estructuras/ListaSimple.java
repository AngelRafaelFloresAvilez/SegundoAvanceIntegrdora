package com.proyecto.estructuras;

public class ListaSimple<T> {
    public Nodo<T> inicio = null;
    private int cantidad = 0;

    public void insertarInicio(T dato) {
        Nodo<T> nuevo = new Nodo<>(dato);
        nuevo.siguiente = inicio;
        inicio = nuevo;
        cantidad++;
    }

    public void insertarFinal(T dato) {
        Nodo<T> nuevo = new Nodo<>(dato);
        if (inicio == null) {
            inicio = nuevo;
        } else {
            Nodo<T> actual = inicio;
            while (actual.siguiente != null) {
                actual = actual.siguiente;
            }
            actual.siguiente = nuevo;
        }
        cantidad++;
    }

    public boolean buscar(T valor) {
        Nodo<T> actual = inicio;
        while (actual != null) {
            if (actual.dato.equals(valor)) return true;
            actual = actual.siguiente;
        }
        return false;
    }

    public void eliminar(T valor) {
        if (inicio == null) return;

        if (inicio.dato.equals(valor)) {
            inicio = inicio.siguiente;
            cantidad--;
            return;
        }

        Nodo<T> actual = inicio;
        while (actual.siguiente != null) {
            if (actual.siguiente.dato.equals(valor)) {
                actual.siguiente = actual.siguiente.siguiente;
                cantidad--;
                return;
            }
            actual = actual.siguiente;
        }
    }

    public int tamanio() {
        return cantidad;
    }

    public boolean estaVacia() {
        return inicio == null;
    }

    public Object[] aArreglo(int limite) {
        int tamanio = cantidad;
        if (limite < tamanio) {
            tamanio = limite;
        }
        Object[] arreglo = new Object[tamanio];
        Nodo<T> actual = inicio;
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
