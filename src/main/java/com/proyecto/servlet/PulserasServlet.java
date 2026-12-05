package com.proyecto.servlet;

import com.proyecto.modelo.Pulsera;
import com.proyecto.servicio.NegocioException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebServlet("/pulseras")
public class PulserasServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String buscarCodigo = param(req, "buscarCodigo");
        if (buscarCodigo.isEmpty()) {
            String orden = param(req, "orden");
            if (orden.isEmpty()) {
                orden = "codigo";
            }
            req.setAttribute("pulseras", almacen().filtrarPulseras(
                    param(req, "q"), param(req, "piedra"), param(req, "talla"), param(req, "estado"), orden));
        } else {
            Pulsera encontrada = almacen().buscarPulseraBinaria(buscarCodigo);
            if (encontrada == null) {
                req.setAttribute("pulseras", new Pulsera[0]);
                req.setAttribute("resultadoBusqueda", "Búsqueda binaria: no existe una pulsera con el código " + buscarCodigo);
            } else {
                req.setAttribute("pulseras", new Pulsera[]{encontrada});
                req.setAttribute("resultadoBusqueda", "Búsqueda binaria: pulsera " + buscarCodigo + " encontrada");
            }
        }
        req.setAttribute("piedras", almacen().piedras());
        req.setAttribute("tallas", almacen().getTallas());
        req.setAttribute("disenos", almacen().getDisenos());
        mostrar(req, resp, "pulseras", "pulseras");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (!esAdmin(req)) {
            falla(req, "No tienes permiso para realizar esta acción");
            redirigir(req, resp, "/pulseras");
            return;
        }
        String accion = param(req, "accion");
        try {
            if (accion.equals("crear")) {
                Pulsera p = leerPulsera(req);
                almacen().crearPulsera(p, usuario(req));
                exito(req, "Pulsera " + p.getCodigo() + " registrada correctamente");
            } else if (accion.equals("editar")) {
                Pulsera p = leerPulsera(req);
                almacen().actualizarPulsera(p, usuario(req));
                exito(req, "Pulsera " + p.getCodigo() + " actualizada correctamente");
            } else if (accion.equals("producir")) {
                int cantidad = Integer.parseInt(param(req, "cantidad"));
                almacen().producir(param(req, "codigo"), cantidad, usuario(req));
                exito(req, "Se agregaron " + cantidad + " pieza(s) al stock y se descontó la materia prima");
            } else if (accion.equals("eliminar")) {
                almacen().eliminarPulsera(param(req, "codigo"), usuario(req));
                exito(req, "Pulsera eliminada del inventario");
            } else {
                falla(req, "Acción no válida");
            }
        } catch (NumberFormatException e) {
            falla(req, "Verifica que los campos numéricos contengan números válidos");
        } catch (NegocioException e) {
            falla(req, e.getMessage());
        }
        redirigir(req, resp, "/pulseras");
    }

    private Pulsera leerPulsera(HttpServletRequest req) throws NegocioException {
        Pulsera p = new Pulsera();
        p.setCodigo(param(req, "codigo"));
        p.setNombre(param(req, "nombre"));
        p.setTipoPiedra(param(req, "tipoPiedra"));
        p.setDiseno(param(req, "diseno"));
        p.setTalla(param(req, "talla"));
        p.setDescripcion(param(req, "descripcion"));
        try {
            p.setPrecioVenta(Double.parseDouble(param(req, "precioVenta")));
            p.setStockMinimo(Integer.parseInt(param(req, "stockMinimo")));
            String stock = param(req, "stockActual");
            if (!stock.isEmpty()) {
                p.setStockActual(Integer.parseInt(stock));
            }
        } catch (NumberFormatException e) {
            throw new NegocioException("Verifica que el precio y las existencias sean números válidos");
        }
        leerReceta(p, param(req, "receta"));
        return p;
    }

    private void leerReceta(Pulsera p, String texto) throws NegocioException {
        if (texto.isEmpty()) {
            return;
        }
        String[] pares = texto.split(",");
        int i = 0;
        while (i < pares.length) {
            String[] partes = pares[i].trim().split(":");
            if (partes.length != 2) {
                throw new NegocioException("La receta debe tener el formato MP-01:21, MP-06:0.5");
            }
            try {
                double cantidad = Double.parseDouble(partes[1].trim());
                if (cantidad <= 0) {
                    throw new NegocioException("Las cantidades de la receta deben ser mayores a cero");
                }
                p.agregarInsumo(partes[0].trim(), cantidad);
            } catch (NumberFormatException e) {
                throw new NegocioException("La receta debe tener el formato MP-01:21, MP-06:0.5");
            }
            i++;
        }
    }
}
