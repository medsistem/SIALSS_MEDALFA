/*
 * Document   : CatalogosSimplesServlet
 * Created on : 21/12/2026
 * Author     : sistemas_cedis
 * Updated on : 23/12/2026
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
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import mx.medalfa.sialss.cargas.Parecidos;
import mx.medalfa.sialss.config.BaseDatos;
import mx.medalfa.sialss.config.ErrorBase;
import mx.medalfa.sialss.menu.MenuSialss;
import mx.medalfa.sialss.seguridad.PoliticaSesion;

/**
 * Catálogos de Origen (tb_origen) y Tipo de medicamento (tb_tipmed), ver {@link CatalogoSimple}. La ruta elige el
 * catálogo. GET lista; POST {@code accion=alta} da de alta con token {@code X-SIALSS-Token}.
 * <p>
 * Ver y dar de alta: quien tiene la opción del catálogo en su menú (Menús por perfil y usuario). No se repite una
 * descripción igual (sin acentos, signos ni espacios); en Tipo de medicamento tampoco una parecida ({@link Parecidos}).
 */
@WebServlet({"/CatalogoOrigen", "/CatalogoTipoMedicamento"})
public class CatalogosSimplesServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(CatalogosSimplesServlet.class.getName());
    private static final String TOKEN = "sialss.catalogosimple.token";
    private static final Gson GSON = new Gson();

    public record Registro(int clave, String nombre, String tipo) {
    }

    /** Token contra envíos desde otras páginas (uno por sesión para estos catálogos). */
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

    /** Compara en tiempo constante. */
    static boolean tokenValido(HttpSession s, String recibido) {
        return recibido != null && MessageDigest.isEqual(token(s).getBytes(StandardCharsets.UTF_8),
                recibido.getBytes(StandardCharsets.UTF_8));
    }

    /** Tiene la opción del catálogo en su menú (perfil + permisos por usuario). */
    public static boolean permitido(HttpSession s, CatalogoSimple cat) {
        return s != null && s.getAttribute("nombre") != null && PoliticaSesion.acceso(s) != null
                && MenuSialss.tieneOpcion(PoliticaSesion.acceso(s), PoliticaSesion.perfil(s),
                        MenuSialss.idUsuario(s.getAttribute("IdUsu")), cat.pagina);
    }

    /** Lo que se muestra: sin la clave reservada (origen 100). */
    static List<Registro> lista(Connection c, CatalogoSimple cat) throws SQLException {
        List<Registro> r = new ArrayList<>(todos(c, cat));
        r.removeIf(x -> cat.esReservada(x.clave()));
        return r;
    }

    /** Todos, con la reservada: para no repetir un nombre. */
    static List<Registro> todos(Connection c, CatalogoSimple cat) throws SQLException {
        String sql = "SELECT " + cat.colClave + ", " + cat.colNombre + (cat.tieneTipo() ? ", " + cat.colTipo : "")
                + " FROM " + cat.tabla + " ORDER BY " + cat.colClave;
        List<Registro> r = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                r.add(new Registro(rs.getInt(1), texto(rs.getString(2)), cat.tieneTipo() ? texto(rs.getString(3)) : null));
            }
        }
        return r;
    }

    private static String texto(String t) {
        return t == null ? "" : t.trim();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException {
        CatalogoSimple cat = CatalogoSimple.porRuta(req.getServletPath());
        HttpSession s = req.getSession(false);
        if (s == null || s.getAttribute("nombre") == null) {
            json(res, 401, Map.of("error", "Su sesión terminó. Vuelva a entrar."));
            return;
        }
        if (cat == null || !permitido(s, cat)) {
            json(res, 403, Map.of("error", "Su usuario no tiene este catálogo en su menú."));
            return;
        }
        try (Connection c = BaseDatos.GENERAL.conexion()) {
            json(res, 200, Map.of("registros", lista(c, cat)));
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, cat.titulo, e);
            json(res, 500, Map.of("error", "No se pudo leer el " + cat.titulo.toLowerCase() + "."));
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
        req.setCharacterEncoding("UTF-8");
        CatalogoSimple cat = CatalogoSimple.porRuta(req.getServletPath());
        HttpSession s = req.getSession(false);
        if (cat == null || !permitido(s, cat)) {
            json(res, 403, Map.of("error", "Su usuario no puede dar de alta en este catálogo."));
            return;
        }
        if (!tokenValido(s, req.getHeader("X-SIALSS-Token")) || !"alta".equals(req.getParameter("accion"))) {
            json(res, 403, Map.of("error", "La página caducó. Vuelva a abrirla."));
            return;
        }
        String nombre = CatalogoSimple.limpiar(req.getParameter("nombre"));
        String tipo = cat.tieneTipo() ? CatalogoSimple.limpiar(req.getParameter("tipo")) : null;
        String error = cat.revisar(nombre, tipo == null ? "" : tipo);
        if (error != null) {
            json(res, 400, Map.of("error", error));
            return;
        }
        try (Connection c = BaseDatos.GENERAL.conexion()) {
            boolean auto = c.getAutoCommit();
            c.setAutoCommit(false);
            try {
                // Bloquea el catálogo mientras revisa y toma la clave siguiente: dos altas a la vez no chocan.
                int clave;
                try (Statement st = c.createStatement();
                     ResultSet rs = st.executeQuery("SELECT COALESCE(MAX(" + cat.colClave + "), 0) FROM " + cat.tabla
                             + (cat.claveReservada == null ? "" : " WHERE " + cat.colClave + " <> " + cat.claveReservada)
                             + " FOR UPDATE")) {
                    rs.next();
                    clave = cat.siguiente(rs.getInt(1));
                }
                Parecidos registrados = new Parecidos(false);
                for (Registro r : todos(c, cat)) {
                    registrados.agregar(r.nombre());
                }
                Parecidos.Coincidencia ya = registrados.buscar(nombre);
                if (ya != null && (ya.exacta() || cat.parecidos)) {
                    c.rollback();
                    Map<String, Object> r = new LinkedHashMap<>();
                    r.put("error", "No se dio de alta \"" + nombre + "\": " + ya.motivo(cat.conArticulo).replace(" a el ", " al ") + ".");
                    r.put("existente", ya.nombre());
                    json(res, 409, r);
                    return;
                }
                String sql = "INSERT INTO " + cat.tabla + " (" + cat.colClave + ", " + cat.colNombre
                        + (cat.tieneTipo() ? ", " + cat.colTipo : "") + ") VALUES (?, ?" + (cat.tieneTipo() ? ", ?" : "") + ")";
                try (PreparedStatement ps = c.prepareStatement(sql)) {
                    ps.setInt(1, clave);
                    ps.setString(2, nombre);
                    if (cat.tieneTipo()) {
                        ps.setString(3, tipo);
                    }
                    ps.executeUpdate();
                }
                c.commit();
                LOG.info(() -> cat.titulo + ": alta por " + s.getAttribute("nombre") + ": " + clave + " " + nombre);
                json(res, 200, Map.of("mensaje", "Se dio de alta " + cat.conArticulo + " " + nombre + " con la clave "
                        + clave + ".", "registro", new Registro(clave, nombre, tipo), "registros", lista(c, cat)));
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(auto);
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, cat.titulo + ": alta", e);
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
