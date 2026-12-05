package com.proyecto.servicio;

import com.proyecto.modelo.FilaReporte;
import com.proyecto.modelo.Pulsera;

public class Algoritmos {

    public void ordenarPulseras(Pulsera[] datos, String criterio) {
        int i = 0;
        while (i < datos.length - 1) {
            int j = 0;
            while (j < datos.length - 1 - i) {
                if (esMayor(datos[j], datos[j + 1], criterio)) {
                    Pulsera temporal = datos[j];
                    datos[j] = datos[j + 1];
                    datos[j + 1] = temporal;
                }
                j++;
            }
            i++;
        }
    }

    public void ordenarFilas(FilaReporte[] datos, String criterio) {
        int i = 0;
        while (i < datos.length - 1) {
            int j = 0;
            while (j < datos.length - 1 - i) {
                if (esMenor(datos[j], datos[j + 1], criterio)) {
                    FilaReporte temporal = datos[j];
                    datos[j] = datos[j + 1];
                    datos[j + 1] = temporal;
                }
                j++;
            }
            i++;
        }
    }

    public int busquedaBinaria(Pulsera[] datos, String codigo) {
        int izquierda = 0;
        int derecha = datos.length - 1;
        while (izquierda <= derecha) {
            int medio = (izquierda + derecha) / 2;
            int comparacion = datos[medio].getCodigo().compareTo(codigo);
            if (comparacion == 0) {
                return medio;
            }
            if (comparacion < 0) {
                izquierda = medio + 1;
            } else {
                derecha = medio - 1;
            }
        }
        return -1;
    }

    private boolean esMayor(Pulsera a, Pulsera b, String criterio) {
        if (criterio.equals("precio")) {
            return a.getPrecioVenta() > b.getPrecioVenta();
        }
        if (criterio.equals("stock")) {
            return a.getStockActual() > b.getStockActual();
        }
        if (criterio.equals("nombre")) {
            return a.getNombre().compareTo(b.getNombre()) > 0;
        }
        return a.getCodigo().compareTo(b.getCodigo()) > 0;
    }

    private boolean esMenor(FilaReporte a, FilaReporte b, String criterio) {
        if (criterio.equals("unidades")) {
            if (a.getUnidades() == b.getUnidades()) {
                return a.getMonto() < b.getMonto();
            }
            return a.getUnidades() < b.getUnidades();
        }
        return a.getMonto() < b.getMonto();
    }
}
