package com.proyecto.servlet;

import com.proyecto.servicio.Almacen;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

@WebListener
public class InicioListener implements ServletContextListener {

    @Override
    public void contextInitialized(ServletContextEvent evento) {
        evento.getServletContext().setAttribute("almacen", new Almacen());
    }
}
