package com.proyecto.servlet;

import com.lowagie.text.DocumentException;
import com.proyecto.servicio.ReportePdf;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDate;

/** Descarga los reportes en PDF. Solo el administrador (el filtro protege todo lo que empieza con /reportes). */
@WebServlet("/reportes/pdf")
public class ReportePdfServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (!esAdmin(req)) {
            redirigir(req, resp, "/inicio");
            return;
        }
        int dias = 7;
        String texto = param(req, "dias");
        if (texto.equals("30")) {
            dias = 30;
        } else if (texto.equals("0")) {
            dias = 0;
        }
        ByteArrayOutputStream pdf = new ByteArrayOutputStream();
        try {
            new ReportePdf().generar(almacen(), dias, usuario(req).getNombre(), pdf);
        } catch (DocumentException e) {
            falla(req, "No se pudo generar el PDF: " + e.getMessage());
            redirigir(req, resp, "/reportes?dias=" + dias);
            return;
        }
        String nombre = "reporte-stockstone-" + LocalDate.now() + (dias == 0 ? "-historial" : "-" + dias + "dias") + ".pdf";
        resp.setCharacterEncoding((String) null); // un PDF es binario: sin charset
        resp.setContentType("application/pdf");
        resp.setHeader("Content-Disposition", "attachment; filename=\"" + nombre + "\"");
        resp.setContentLength(pdf.size());
        pdf.writeTo(resp.getOutputStream());
    }
}
