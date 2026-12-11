package com.proyecto.servlet;

import com.proyecto.modelo.MateriaPrima;
import com.proyecto.servicio.NegocioException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebServlet("/materia-prima")
public class MateriaPrimaServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("materiales", almacen().filtrarMateriales(
                param(req, "q"), param(req, "categoria"), param(req, "unidad")));
        req.setAttribute("categorias", almacen().getCategorias());
        req.setAttribute("unidades", almacen().getUnidades());
        mostrar(req, resp, "materia-prima", "materia");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (!esAdmin(req)) {
            falla(req, "No tienes permiso para realizar esta acción");
            redirigir(req, resp, "/inicio");
            return;
        }
        String accion = param(req, "accion");
        try {
            if (accion.equals("crear")) {
                MateriaPrima m = leerMaterial(req);
                almacen().crearMaterial(m, usuario(req));
                exito(req, "Material " + m.getId() + " registrado correctamente");
            } else if (accion.equals("editar")) {
                MateriaPrima m = leerMaterial(req);
                almacen().actualizarMaterial(m, usuario(req));
                exito(req, "Material " + m.getId() + " actualizado correctamente");
            } else if (accion.equals("reabastecer")) {
                double cantidad = decimal(param(req, "cantidad"), "La cantidad a reabastecer");
                almacen().reabastecer(param(req, "id"), cantidad, usuario(req));
                exito(req, "Stock reabastecido correctamente");
            } else if (accion.equals("eliminar")) {
                almacen().eliminarMaterial(param(req, "id"), usuario(req));
                exito(req, "Material eliminado del inventario");
            } else {
                falla(req, "Acción no válida");
            }
        } catch (NumberFormatException e) {
            falla(req, "Verifica que los campos numéricos contengan números válidos");
        } catch (NegocioException e) {
            falla(req, e.getMessage());
        }
        redirigir(req, resp, "/materia-prima");
    }

    private MateriaPrima leerMaterial(HttpServletRequest req) throws NegocioException {
        MateriaPrima m = new MateriaPrima();
        m.setId(param(req, "id"));
        m.setNombre(texto(req, "nombre"));
        m.setCategoria(param(req, "categoria"));
        m.setUnidadMedida(param(req, "unidadMedida"));
        // Los obligatorios de texto se revisan primero, en el mismo orden que el formulario
        if (m.getNombre().isEmpty()) {
            throw new NegocioException("El nombre del insumo es obligatorio");
        }
        try {
            m.setStockMinimo(decimal(param(req, "stockMinimo"), "El stock mínimo"));
            String cantidad = param(req, "cantidadDisponible");
            if (!cantidad.isEmpty()) {
                m.setCantidadDisponible(decimal(cantidad, "La cantidad inicial"));
            }
        } catch (NumberFormatException e) {
            throw new NegocioException("Verifica que las cantidades sean números válidos");
        }
        return m;
    }
}
