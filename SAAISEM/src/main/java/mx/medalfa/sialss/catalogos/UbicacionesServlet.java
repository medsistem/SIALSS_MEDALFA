/*
 * Document   : UbicacionesServlet
 * Created on : 21/12/2026
 * Author     : sistemas_cedis
 * Updated on : 21/12/2026
 */
package mx.medalfa.sialss.catalogos;

import com.google.gson.Gson;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import mx.medalfa.sialss.config.BaseDatos;
import mx.medalfa.sialss.config.ErrorBase;
import mx.medalfa.sialss.menu.MenuSialss;
import mx.medalfa.sialss.seguridad.PoliticaSesion;

/**
 * Catálogo de ubicaciones (catalogoUbicaciones.jsp, tb_ubica). Reglas en {@link Ubicaciones}.
 * <ul>
 * <li>GET: ubicaciones (arreglos compactos, ver {@link #renglon}) y catálogos de tipo, bodega, estatus y clasificación.</li>
 * <li>POST {@code accion=alta|modificar} con el encabezado {@code X-SIALSS-Token}. La clave no se modifica y nada se
 * borra.</li>
 * </ul>
 * Ver, dar de alta y modificar: quien tiene "Catálogo de Ubicaciones" en su menú. Consultas parametrizadas; el alta y el
 * cambio bloquean el renglón ({@code FOR UPDATE}).
 */
@WebServlet("/CatalogoUbicaciones")
public class UbicacionesServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(UbicacionesServlet.class.getName());
    private static final String TOKEN = "sialss.ubicaciones.token";
    private static final Gson GSON = new Gson();

    public static String token(HttpSession s) {
        Object t = s.getAttribute(TOKEN);
        if (t == null) {
            byte[] b = new byte[24];
            new SecureRandom().nextBytes(b);
            t = HexFormat.of().formatHex(b);
            s.setAttribute(TOKEN, t);
        }
        return (String) t;
    }

    static boolean tokenValido(HttpSession s, String recibido) {
        return recibido != null && MessageDigest.isEqual(token(s).getBytes(StandardCharsets.UTF_8),
                recibido.getBytes(StandardCharsets.UTF_8));
    }

    /** Tiene la opción en su menú (perfil + permisos por usuario). */
    public static boolean permitido(HttpSession s) {
        return s != null && s.getAttribute("nombre") != null && PoliticaSesion.acceso(s) != null
                && MenuSialss.tieneOpcion(PoliticaSesion.acceso(s), PoliticaSesion.perfil(s),
                        MenuSialss.idUsuario(s.getAttribute("IdUsu")), Ubicaciones.PAGINA);
    }

    /** [clave, descripción, cb, tipo, bodega, estatus, clasificación, sección, posición, nivel, letra, temporal 0/1]. */
    static Object[] renglon(Ubicaciones.Ubicacion u) {
        return new Object[]{u.clave(), u.descripcion(), u.cb(), u.tipo(), u.bodega(), u.estatus(), u.clasificacion(),
            u.seccion() == null ? "" : u.seccion(), u.posicion() == null ? "" : u.posicion(), u.nivel() == null ? "" : u.nivel(),
            u.letra() == null ? "" : u.letra(), u.temporal() ? 1 : 0};
    }

    private static List<Object[]> renglones(Connection c) throws SQLException {
        List<Object[]> l = new ArrayList<>();
        for (Ubicaciones.Ubicacion u : Ubicaciones.lista(c)) {
            l.add(renglon(u));
        }
        return l;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException {
        HttpSession s = req.getSession(false);
        if (s == null || s.getAttribute("nombre") == null) {
            json(res, 401, Map.of("error", "Su sesión terminó. Vuelva a entrar."));
            return;
        }
        if (!permitido(s)) {
            json(res, 403, Map.of("error", "Su usuario no tiene el catálogo de ubicaciones en su menú."));
            return;
        }
        try (Connection c = BaseDatos.GENERAL.conexion()) {
            Ubicaciones.Catalogos cat = Ubicaciones.catalogos(c);
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("tipos", cat.tipos());
            r.put("bodegas", cat.bodegas());
            r.put("estatus", cat.estatus());
            r.put("clasificaciones", Ubicaciones.CLASIFICACIONES);
            r.put("ubicaciones", renglones(c));
            json(res, 200, r);
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Catálogo de ubicaciones", e);
            json(res, 500, Map.of("error", "No se pudo leer el catálogo de ubicaciones."));
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
        req.setCharacterEncoding("UTF-8");
        HttpSession s = req.getSession(false);
        if (!permitido(s)) {
            json(res, 403, Map.of("error", "Su usuario no tiene el catálogo de ubicaciones en su menú."));
            return;
        }
        String accion = String.valueOf(req.getParameter("accion"));
        if (!tokenValido(s, req.getHeader("X-SIALSS-Token")) || !("alta".equals(accion) || "modificar".equals(accion))) {
            json(res, 403, Map.of("error", "La página caducó. Vuelva a abrirla."));
            return;
        }
        boolean alta = "alta".equals(accion);
        Ubicaciones.Captura captura = new Ubicaciones.Captura(req.getParameter("clave"), req.getParameter("descripcion"),
                req.getParameter("tipo"), req.getParameter("bodega"), req.getParameter("estatus"),
                req.getParameter("clasificacion"), req.getParameter("seccion"), req.getParameter("posicion"),
                req.getParameter("nivel"), req.getParameter("letra"), req.getParameter("temporal"));
        String usuario = String.valueOf(s.getAttribute("nombre"));
        try (Connection c = BaseDatos.GENERAL.conexion()) {
            List<String> mal = new ArrayList<>();
            Ubicaciones.Ubicacion u = Ubicaciones.revisar(captura, Ubicaciones.catalogos(c), mal);
            if (u == null) {
                String t = String.join("; ", mal);
                json(res, 400, Map.of("error", "No se guardó: " + t + "."));
                return;
            }
            boolean auto = c.getAutoCommit();
            c.setAutoCommit(false);
            String mensaje;
            try {
                Ubicaciones.Ubicacion actual = Ubicaciones.buscarParaCambiar(c, u.clave());
                if (alta) {
                    if (actual != null) {
                        c.rollback();
                        Map<String, Object> r = new LinkedHashMap<>();
                        r.put("error", "No se dio de alta: ya existe la ubicación " + actual.clave() + " (" + actual.descripcion() + ").");
                        r.put("existente", actual.clave());
                        json(res, 409, r);
                        return;
                    }
                    Ubicaciones.insertar(c, List.of(u));
                    c.commit();
                    LOG.info(() -> "Catálogo de ubicaciones: alta por " + usuario + ": " + u.clave());
                    mensaje = "Se dio de alta la ubicación " + u.clave() + ".";
                } else {
                    if (actual == null) {
                        c.rollback();
                        json(res, 404, Map.of("error", "La ubicación " + u.clave() + " no existe. Recargue la página."));
                        return;
                    }
                    // La clave se conserva tal como está en la base (mayúsculas incluidas).
                    Ubicaciones.Ubicacion nueva = new Ubicaciones.Ubicacion(actual.clave(), u.descripcion(), actual.cb(), u.tipo(),
                            u.bodega(), u.estatus(), u.clasificacion(), u.seccion(), u.posicion(), u.nivel(), u.letra(), u.temporal());
                    String cambios = Ubicaciones.diferencias(actual, nueva);
                    if (cambios.isEmpty()) {
                        c.rollback();
                        json(res, 200, Map.of("mensaje", "La ubicación " + actual.clave() + " no tenía cambios.",
                                "clave", actual.clave(), "ubicaciones", renglones(c)));
                        return;
                    }
                    Ubicaciones.actualizar(c, nueva);
                    int lotes = nueva.estatus() != actual.estatus() ? Ubicaciones.lotesConExistencia(c, actual.clave()) : 0;
                    c.commit();
                    LOG.info(() -> "Catálogo de ubicaciones: " + usuario + " modificó " + actual.clave() + ": " + cambios);
                    mensaje = "Se guardaron los cambios de la ubicación " + actual.clave() + "."
                            + (lotes > 0 ? " Cambió el estatus y la ubicación tiene " + lotes + (lotes == 1 ? " lote" : " lotes") + " con existencia." : "");
                }
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(auto);
            }
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("mensaje", mensaje);
            r.put("clave", u.clave());
            r.put("ubicaciones", renglones(c));
            json(res, 200, r);
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Catálogo de ubicaciones: " + accion, e);
            json(res, 500, Map.of("error", ErrorBase.mensaje(e)));
        }
    }

    private static void json(HttpServletResponse res, int estado, Object cuerpo) throws IOException {
        res.setStatus(estado);
        res.setContentType("application/json;charset=UTF-8");
        res.setHeader("Cache-Control", "no-store");
        res.getWriter().write(GSON.toJson(cuerpo));
    }
}
