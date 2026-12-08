package com.proyecto.servicio;

import com.proyecto.estructuras.ListaSimple;
import com.proyecto.estructuras.Nodo;

/**
 * Bloqueo temporal del login: después de MAX_FALLOS intentos fallidos seguidos para un mismo
 * correo, ese correo no puede entrar durante MINUTOS_BLOQUEO minutos (evita adivinar contraseñas).
 */
public class ControlIntentos {

    public static final int MAX_FALLOS = 5;
    public static final int MINUTOS_BLOQUEO = 5;

    private static class Registro {
        String correo;
        int fallos;
        long bloqueadoHasta;
    }

    private final ListaSimple<Registro> registros = new ListaSimple<>();

    /** Segundos que faltan para poder intentar otra vez (0 = no está bloqueado). */
    public synchronized long segundosBloqueado(String correo) {
        Registro r = buscar(correo);
        if (r == null) {
            return 0;
        }
        long resta = (r.bloqueadoHasta - System.currentTimeMillis()) / 1000;
        if (resta <= 0 && r.bloqueadoHasta > 0) {
            r.fallos = 0;
            r.bloqueadoHasta = 0;
            return 0;
        }
        return Math.max(resta, 0);
    }

    /** Registra un fallo y devuelve cuántos intentos le quedan antes del bloqueo. */
    public synchronized int registrarFallo(String correo) {
        Registro r = buscar(correo);
        if (r == null) {
            r = new Registro();
            r.correo = correo;
            registros.insertarFinal(r);
        }
        r.fallos++;
        if (r.fallos >= MAX_FALLOS) {
            r.bloqueadoHasta = System.currentTimeMillis() + MINUTOS_BLOQUEO * 60 * 1000L;
            return 0;
        }
        return MAX_FALLOS - r.fallos;
    }

    public synchronized void limpiar(String correo) {
        Registro r = buscar(correo);
        if (r != null) {
            registros.eliminar(r);
        }
    }

    private Registro buscar(String correo) {
        Nodo<Registro> actual = registros.inicio;
        while (actual != null) {
            if (actual.dato.correo.equals(correo)) {
                return actual.dato;
            }
            actual = actual.siguiente;
        }
        return null;
    }
}
