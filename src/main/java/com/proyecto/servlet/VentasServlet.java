package com.proyecto.servlet;

import com.proyecto.modelo.Venta;
import com.proyecto.servicio.NegocioException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebServlet("/ventas")
public class VentasServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("ventas", almacen().listarVentas());
        req.setAttribute("ingresos", almacen().ingresosTotales());
        req.setAttribute("numeroVentas", almacen().numeroVentas());
        req.setAttribute("ticketPromedio", almacen().ticketPromedio());
        req.setAttribute("disponibles", almacen().pulserasDisponibles());
        req.setAttribute("metodosPago", almacen().getMetodosPago());
        mostrar(req, resp, "ventas", "ventas");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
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
                cantidades[i] = Integer.parseInt(textos[i].trim());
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
}
