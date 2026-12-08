package com.proyecto.filtro;

import com.proyecto.modelo.Usuario;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.security.SecureRandom;
import java.util.Base64;

@WebFilter("/*")
public class AutenticacionFilter implements Filter {

    private static final SecureRandom ALEATORIO = new SecureRandom();

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;
        req.setCharacterEncoding("UTF-8");
        resp.setCharacterEncoding("UTF-8");

        String ruta = req.getServletPath();
        if (ruta.startsWith("/css/") || ruta.startsWith("/js/")) {
            chain.doFilter(request, response);
            return;
        }
        // Token CSRF: cada sesión tiene uno y todo formulario POST debe traerlo (campo oculto "csrf")
        HttpSession sesionActual = req.getSession(ruta.equals("/login"));
        if (sesionActual != null && sesionActual.getAttribute("csrf") == null) {
            byte[] azar = new byte[24];
            ALEATORIO.nextBytes(azar);
            sesionActual.setAttribute("csrf", Base64.getUrlEncoder().withoutPadding().encodeToString(azar));
        }
        if (req.getMethod().equals("POST")) {
            String esperado = sesionActual == null ? null : (String) sesionActual.getAttribute("csrf");
            if (esperado == null || !esperado.equals(req.getParameter("csrf"))) {
                boolean conUsuario = sesionActual != null && sesionActual.getAttribute("usuario") != null;
                if (ruta.equals("/login") || !conUsuario) {
                    resp.sendRedirect(req.getContextPath() + "/login?expirada=1");
                } else {
                    sesionActual.setAttribute("flashError", "El formulario expiró o no es válido. Vuelve a intentarlo");
                    resp.sendRedirect(req.getContextPath() + ruta);
                }
                return;
            }
        }
        if (ruta.equals("/login")) {
            chain.doFilter(request, response);
            return;
        }
        HttpSession sesion = req.getSession(false);
        Usuario usuario = null;
        if (sesion != null) {
            usuario = (Usuario) sesion.getAttribute("usuario");
        }
        if (usuario == null) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        boolean soloAdmin = ruta.startsWith("/materia-prima") || ruta.startsWith("/reportes");
        if (soloAdmin && !usuario.isAdmin()) {
            resp.sendRedirect(req.getContextPath() + "/inicio");
            return;
        }

        chain.doFilter(request, response);
    }
}
