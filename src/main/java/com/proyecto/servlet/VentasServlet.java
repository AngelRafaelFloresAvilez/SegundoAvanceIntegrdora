package com.proyecto.servlet;

import com.proyecto.modelo.Venta;
import com.proyecto.servicio.NegocioException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import com.proyecto.estructuras.ListaSimple;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.security.SecureRandom;
import java.util.Base64;

@WebServlet("/ventas")
public class VentasServlet extends BaseServlet {

    private static final SecureRandom ALEATORIO = new SecureRandom();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("ventas", almacen().listarVentas());
        req.setAttribute("ingresos", almacen().ingresosTotales());
        req.setAttribute("numeroVentas", almacen().numeroVentas());
        req.setAttribute("ticketPromedio", almacen().ticketPromedio());
        req.setAttribute("disponibles", almacen().pulserasDisponibles());
        req.setAttribute("metodosPago", almacen().getMetodosPago());
        req.setAttribute("folioVenta", nuevoFolio(req.getSession()));
        mostrar(req, resp, "ventas", "ventas");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        // Cada formulario de venta trae un folio de un solo uso: si llega dos veces (doble clic,
        // recargar la página después de enviar) la segunda se rechaza y no se duplica la venta.
        if (!usarFolio(req.getSession(), param(req, "folio"))) {
            falla(req, "Esta venta ya se registró o el formulario expiró. Abre de nuevo \"Registrar venta\"");
            redirigir(req, resp, "/ventas");
            return;
        }
        String[] codigos = req.getParameterValues("codigo");
        String[] textos = req.getParameterValues("cantidad");
        try {
            if (codigos == null || textos == null) {
                throw new NegocioException("Agrega al menos una pulsera a la venta");
            }
            if (codigos.length != textos.length) {
                throw new NegocioException("Cada pulsera de la venta necesita su cantidad");
            }
            int[] cantidades = new int[textos.length];
            int i = 0;
            while (i < textos.length) {
                cantidades[i] = entero(textos[i].trim(), "La cantidad del renglón " + (i + 1));
                i++;
            }
            Venta venta = almacen().registrarVenta(codigos, cantidades, param(req, "metodoPago"), usuario(req));
            exito(req, "Venta " + venta.getId() + " registrada por $" + String.format("%,.2f", venta.getTotal()));
        } catch (NumberFormatException e) {
            falla(req, "Las cantidades deben ser números enteros válidos");
        } catch (NegocioException e) {
            falla(req, e.getMessage());
        }
        redirigir(req, resp, "/ventas");
    }

    @SuppressWarnings("unchecked")
    private ListaSimple<String> folios(HttpSession sesion) {
        ListaSimple<String> folios = (ListaSimple<String>) sesion.getAttribute("foliosVenta");
        if (folios == null) {
            folios = new ListaSimple<>();
            sesion.setAttribute("foliosVenta", folios);
        }
        return folios;
    }

    private String nuevoFolio(HttpSession sesion) {
        byte[] azar = new byte[16];
        ALEATORIO.nextBytes(azar);
        String folio = Base64.getUrlEncoder().withoutPadding().encodeToString(azar);
        synchronized (sesion) {
            ListaSimple<String> folios = folios(sesion);
            if (folios.tamanio() >= 20) {
                folios.eliminar(folios.inicio.dato);
            }
            folios.insertarFinal(folio);
        }
        return folio;
    }

    private boolean usarFolio(HttpSession sesion, String folio) {
        synchronized (sesion) {
            ListaSimple<String> folios = folios(sesion);
            if (folio.isEmpty() || !folios.buscar(folio)) {
                return false;
            }
            folios.eliminar(folio);
            return true;
        }
    }
}
