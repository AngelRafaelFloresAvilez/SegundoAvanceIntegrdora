package com.proyecto.servlet;

import com.proyecto.servicio.Almacen;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

@WebListener
public class InicioListener implements ServletContextListener {

    @Override
    public void contextInitialized(ServletContextEvent evento) {
        try {
            evento.getServletContext().setAttribute("almacen", new Almacen());
        } catch (IllegalStateException e) {
            // Oracle no respondió: se vuelve a intentar en la primera petición (ver BaseServlet.almacen)
            evento.getServletContext().log(e.getMessage());
        }
    }
}
