/*
 * Document   : SesionFilter
 * Created on : 12/11/2026
 * Author     : sistemas_cedis
 * Updated on : 17/12/2026
 */
package mx.medalfa.sialss.seguridad;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

/**
 * Bloqueo por inactividad del lado del servidor (la pantalla solo lo refleja):
 * si una sesión autenticada pasa {@code SESION_BLOQUEO_MIN} sin actividad, toda petición a una página
 * o servicio se detiene hasta que el usuario vuelva a escribir su contraseña (/sesion).
 * El cierre a los {@code SESION_CIERRE_MIN} lo hace el contenedor (maxInactiveInterval de la sesión).
 */
public class SesionFilter extends HttpFilter {

    /** Recursos y pantallas que no requieren sesión desbloqueada. */
    private static final Pattern LIBRES = Pattern.compile(
            "(?i)^/(sesion|login|loginISEM|LoginAuditoria|captcha|bloqueo\\.jsp|index[^/]*\\.jsp|)$"
            + "|(?i)\\.(css|js|map|png|jpe?g|gif|svg|ico|woff2?|ttf|eot|otf)$");

    @Override
    protected void doFilter(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        String ruta = ruta(req);
        HttpSession s = req.getSession(false);
        if (LIBRES.matcher(ruta).find()) {
            chain.doFilter(req, res);
            return;
        }
        boolean deFondo = esLlamadaDeFondo(req);
        // Negar por defecto: sin sesión válida, una ruta que no es pública no se atiende. (Antes se dejaba pasar,
        // así que los servlets heredados que no revisan la sesión quedaban accesibles sin iniciar sesión.)
        if (PoliticaSesion.acceso(s) == null) {
            if (deFondo) {
                res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                res.setHeader("X-SIALSS-Sesion", "cerrada");
                res.setContentType("application/json;charset=UTF-8");
                res.getWriter().write("{\"cerrada\":true}");
            } else {
                res.sendRedirect(req.getContextPath() + "/indexalmacen.jsp?motivo=sesion");
            }
            return;
        }
        // CSRF: una petición que cambia datos (POST) debe venir del propio sitio. Si trae un Origin o Referer de otro
        // host, se rechaza (así una página externa no puede enviar acciones en nombre del usuario con sesión).
        if ("POST".equalsIgnoreCase(req.getMethod()) && !mismoOrigen(req)) {
            if (deFondo) {
                res.setStatus(HttpServletResponse.SC_FORBIDDEN);
                res.setContentType("application/json;charset=UTF-8");
                res.getWriter().write("{\"error\":\"Origen no permitido.\"}");
            } else {
                res.sendError(HttpServletResponse.SC_FORBIDDEN, "Origen no permitido.");
            }
            return;
        }
        if (PoliticaSesion.vencida(s)) {
            Acceso acceso = PoliticaSesion.acceso(s);
            s.invalidate();
            if (deFondo) {
                res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                res.setHeader("X-SIALSS-Sesion", "cerrada");
                res.setContentType("application/json;charset=UTF-8");
                res.getWriter().write("{\"cerrada\":true}");
            } else {
                res.sendRedirect(req.getContextPath() + "/" + acceso.paginaLogin + "?motivo=inactividad");
            }
            return;
        }
        if (!PoliticaSesion.revisarBloqueo(s)) {
            // Las consultas automáticas (AJAX) no cuentan como actividad: solo páginas y formularios.
            if (!deFondo) {
                PoliticaSesion.registrarActividad(s);
            }
            // Contraseña caducada: nada se atiende hasta cambiarla (antes bastaba con escribir otra dirección).
            Acceso accesoActual = PoliticaSesion.acceso(s);
            if (PoliticaSesion.cambioPendiente(s) && !PoliticaSesion.permitidaConCambioPendiente(accesoActual, ruta,
                    req.getMethod(), ruta.equals("/EditaPassword") ? req.getParameter("action") : null)) {
                if (deFondo) {
                    res.setStatus(HttpServletResponse.SC_FORBIDDEN);
                    res.setHeader("X-SIALSS-Sesion", "contrasena");
                    res.setContentType("application/json;charset=UTF-8");
                    res.getWriter().write("{\"error\":\"Su contraseña caducó. Cámbiela para continuar.\"}");
                } else {
                    res.sendRedirect(req.getContextPath() + "/" + PoliticaSesion.paginaCambio(accesoActual));
                }
                return;
            }
            // Opción del menú bloqueada a este usuario (pantalla "Menús por Perfil y Usuario"): también se niega la página.
            if (mx.medalfa.sialss.menu.MenuSialss.paginaBloqueada(PoliticaSesion.acceso(s), PoliticaSesion.perfil(s),
                    mx.medalfa.sialss.menu.MenuSialss.idUsuario(s.getAttribute("IdUsu")), ruta, req.getQueryString())) {
                res.setStatus(HttpServletResponse.SC_FORBIDDEN);
                if (deFondo) {
                    res.setContentType("application/json;charset=UTF-8");
                    res.getWriter().write("{\"error\":\"Opción bloqueada para su usuario.\"}");
                } else {
                    req.getRequestDispatcher("/sinPermiso.jsp").forward(req, res);
                }
                return;
            }
            chain.doFilter(req, res);
            return;
        }
        // Sesión bloqueada.
        if (deFondo) {
            res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            res.setHeader("X-SIALSS-Sesion", "bloqueada");
            res.setContentType("application/json;charset=UTF-8");
            res.getWriter().write("{\"bloqueada\":true}");
            return;
        }
        String volver = "GET".equalsIgnoreCase(req.getMethod())
                ? ruta + (req.getQueryString() == null ? "" : "?" + req.getQueryString())
                : "/" + PoliticaSesion.acceso(s).menu;
        res.sendRedirect(req.getContextPath() + "/bloqueo.jsp?volver=" + URLEncoder.encode(volver, StandardCharsets.UTF_8));
    }

    /**
     * Ruta que de verdad se va a atender, ya sin ";parámetros" ni codificación. Con getRequestURI, "/Pagina.jsp;x.css"
     * parecía una hoja de estilo y pasaba sin sesión.
     */
    private static String ruta(HttpServletRequest req) {
        String info = req.getPathInfo();
        return req.getServletPath() + (info == null ? "" : info);
    }

    /**
     * ¿La petición POST viene del propio sitio? Compara el host del encabezado Origin (o, si no está, Referer) con el
     * host al que se pidió. Si ninguno de los dos viene (algunos clientes no los mandan), se acepta para no romper
     * integraciones internas; la defensa principal es que Origin/Referer de otro sitio se rechaza.
     */
    private static boolean mismoOrigen(HttpServletRequest req) {
        String fuente = req.getHeader("Origin");
        if (fuente == null || fuente.isBlank()) {
            fuente = req.getHeader("Referer");
        }
        if (fuente == null || fuente.isBlank()) {
            return true;
        }
        try {
            String hostFuente = java.net.URI.create(fuente).getHost();
            String hostDestino = req.getServerName();
            return hostFuente != null && hostFuente.equalsIgnoreCase(hostDestino);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static boolean esLlamadaDeFondo(HttpServletRequest req) {
        String xrw = req.getHeader("X-Requested-With");
        String accept = req.getHeader("Accept");
        return "XMLHttpRequest".equalsIgnoreCase(xrw)
                || (accept != null && accept.contains("application/json") && !accept.contains("text/html"));
    }
}
