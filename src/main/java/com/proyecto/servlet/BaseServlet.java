package com.proyecto.servlet;

import com.proyecto.modelo.Usuario;
import com.proyecto.servicio.Almacen;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

public abstract class BaseServlet extends HttpServlet {

    protected Almacen almacen() {
        Almacen almacen = (Almacen) getServletContext().getAttribute("almacen");
        if (almacen == null) {
            // Si Oracle no estaba listo al arrancar, se intenta conectar otra vez aquí
            synchronized (getServletContext()) {
                almacen = (Almacen) getServletContext().getAttribute("almacen");
                if (almacen == null) {
                    almacen = new Almacen();
                    getServletContext().setAttribute("almacen", almacen);
                }
            }
        }
        return almacen;
    }

    protected Usuario usuario(HttpServletRequest req) {
        HttpSession sesion = req.getSession(false);
        if (sesion == null) {
            return null;
        }
        return (Usuario) sesion.getAttribute("usuario");
    }

    protected boolean esAdmin(HttpServletRequest req) {
        Usuario u = usuario(req);
        return u != null && u.isAdmin();
    }

    protected String param(HttpServletRequest req, String nombre) {
        String valor = req.getParameter(nombre);
        if (valor == null) {
            return "";
        }
        return valor.trim();
    }

    /** Igual que param, pero junta los espacios repetidos ("Pulsera   Aurora" -> "Pulsera Aurora"). */
    protected String texto(HttpServletRequest req, String nombre) {
        return param(req, nombre).replaceAll("\\s+", " ");
    }

    protected void exito(HttpServletRequest req, String mensaje) {
        req.getSession().setAttribute("flashOk", mensaje);
    }

    protected void falla(HttpServletRequest req, String mensaje) {
        req.getSession().setAttribute("flashError", mensaje);
    }

    protected void redirigir(HttpServletRequest req, HttpServletResponse resp, String ruta) throws IOException {
        resp.sendRedirect(req.getContextPath() + ruta);
    }

    protected void mostrar(HttpServletRequest req, HttpServletResponse resp, String vista, String activo)
            throws ServletException, IOException {
        HttpSession sesion = req.getSession();
        req.setAttribute("mensajeOk", sesion.getAttribute("flashOk"));
        req.setAttribute("mensajeError", sesion.getAttribute("flashError"));
        sesion.removeAttribute("flashOk");
        sesion.removeAttribute("flashError");
        req.setAttribute("ctx", req.getContextPath());
        req.setAttribute("activo", activo);
        req.setAttribute("totalAlertas", almacen().cantidadAlertas());
        req.setAttribute("alertasPanel", almacen().listarAlertas());
        req.setAttribute("movimientosPanel", almacen().ultimosMovimientos(5));
        req.getRequestDispatcher("/WEB-INF/vistas/" + vista + ".jsp").forward(req, resp);
    }
}
