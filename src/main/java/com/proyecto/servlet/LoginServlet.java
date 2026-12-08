package com.proyecto.servlet;

import com.proyecto.modelo.Usuario;
import com.proyecto.servicio.ControlIntentos;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

@WebServlet("/login")
public class LoginServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (usuario(req) != null) {
            redirigir(req, resp, "/inicio");
            return;
        }
        if (req.getParameter("expirada") != null) {
            req.setAttribute("info", "Tu sesión expiró o el formulario ya no era válido. Inicia sesión de nuevo.");
        }
        if (req.getParameter("recuperar") != null) {
            req.setAttribute("info", "Para recuperar tu contraseña solicita un restablecimiento al administrador del sistema.");
        }
        req.getRequestDispatcher("/WEB-INF/vistas/login.jsp").forward(req, resp);
    }

    // Formato de correo: algo@dominio.ext
    private static final String FORMATO_CORREO = "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";

    private final ControlIntentos intentos = new ControlIntentos();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String correo = param(req, "correo").toLowerCase();
        String password = req.getParameter("password");
        if (password == null) {
            password = "";
        }
        // Validaciones básicas: campos obligatorios, largo y formato
        if (correo.isEmpty() && password.isEmpty()) {
            error(req, resp, correo, "Escribe tu correo y tu contraseña");
            return;
        }
        if (correo.isEmpty()) {
            error(req, resp, correo, "Escribe tu correo electrónico");
            return;
        }
        if (password.isEmpty()) {
            error(req, resp, correo, "Escribe tu contraseña");
            return;
        }
        if (correo.length() > 120 || password.length() > 100) {
            error(req, resp, "", "El correo o la contraseña son demasiado largos");
            return;
        }
        if (!correo.matches(FORMATO_CORREO)) {
            error(req, resp, correo, "Escribe un correo válido, por ejemplo nombre@dominio.com");
            return;
        }
        // Validación avanzada: bloqueo temporal después de varios intentos fallidos
        long espera = intentos.segundosBloqueado(correo);
        if (espera > 0) {
            error(req, resp, correo, "Demasiados intentos fallidos. Espera " + minutos(espera) + " para volver a intentar");
            return;
        }
        Usuario usuario;
        try {
            usuario = almacen().autenticar(correo, password);
        } catch (IllegalStateException e) {
            error(req, resp, correo, e.getMessage());
            return;
        }
        if (usuario == null) {
            int quedan = intentos.registrarFallo(correo);
            if (quedan == 0) {
                error(req, resp, correo, "Demasiados intentos fallidos. La cuenta se bloqueó "
                        + ControlIntentos.MINUTOS_BLOQUEO + " minutos");
            } else {
                error(req, resp, correo, "Correo o contraseña incorrectos. Te quedan " + quedan
                        + (quedan == 1 ? " intento" : " intentos"));
            }
            return;
        }
        intentos.limpiar(correo);
        req.getSession();
        req.changeSessionId();
        HttpSession sesion = req.getSession();
        sesion.setAttribute("usuario", usuario);
        if (req.getParameter("recordar") != null) {
            sesion.setMaxInactiveInterval(7 * 24 * 60 * 60);
        }
        redirigir(req, resp, "/inicio");
    }

    private void error(HttpServletRequest req, HttpServletResponse resp, String correo, String mensaje)
            throws ServletException, IOException {
        req.setAttribute("error", mensaje);
        req.setAttribute("correo", correo);
        req.getRequestDispatcher("/WEB-INF/vistas/login.jsp").forward(req, resp);
    }

    private String minutos(long segundos) {
        long min = (segundos + 59) / 60;
        return min + (min == 1 ? " minuto" : " minutos");
    }
}
