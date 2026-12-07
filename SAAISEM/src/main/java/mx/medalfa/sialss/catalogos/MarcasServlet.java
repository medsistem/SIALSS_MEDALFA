/*
 * Document   : MarcasServlet
 * Created on : 23/11/2026
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package mx.medalfa.sialss.catalogos;

import com.google.gson.Gson;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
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
import java.util.Locale;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import mx.medalfa.sialss.cargas.Parecidos;
import mx.medalfa.sialss.config.BaseDatos;
import mx.medalfa.sialss.config.ErrorBase;
import mx.medalfa.sialss.menu.MenuSialss;
import mx.medalfa.sialss.seguridad.PoliticaSesion;

/**
 * Catálogo de marcas (marcas.jsp): GET lista las marcas (tb_marca); POST {@code accion=alta} da de alta una marca.
 * <p>
 * Ver el catálogo: cualquier sesión (también se abre desde Captura para dar de alta la marca que falta).
 * Dar de alta: quien tiene "Catálogo de Marcas" en su menú (se asigna en Menús por perfil y usuario), en lugar de
 * los perfiles fijos 1, 4 y 11 de antes. No se repite una marca igual o parecida (sin acentos, signos ni espacios,
 * con una letra distinta o los mismos números), con la misma regla que la carga de catálogos ({@link Parecidos}).
 */
@WebServlet("/Marcas")
public class MarcasServlet extends HttpServlet {

    public static final String PAGINA = "marcas.jsp";
    /** Largo de tb_marca.F_DesMar. */
    public static final int LARGO = 80;
    private static final Logger LOG = Logger.getLogger(MarcasServlet.class.getName());
    private static final String TOKEN = "sialss.marcas.token";
    private static final Gson GSON = new Gson();

    public record Marca(int clave, String nombre) {
    }

    /** Token contra envíos desde otras páginas (va en el encabezado X-SIALSS-Token). */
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

    /** Puede dar de alta marcas: tiene la opción del catálogo en su menú (perfil + permisos por usuario). */
    public static boolean puedeAgregar(HttpSession s) {
        return s != null && PoliticaSesion.acceso(s) != null && MenuSialss.tieneOpcion(PoliticaSesion.acceso(s),
                PoliticaSesion.perfil(s), MenuSialss.idUsuario(s.getAttribute("IdUsu")), PAGINA);
    }

    public static List<Marca> lista(Connection c) throws SQLException {
        List<Marca> r = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement("SELECT F_ClaMar, F_DesMar FROM tb_marca ORDER BY F_DesMar, F_ClaMar");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                r.add(new Marca(rs.getInt(1), rs.getString(2) == null ? "" : rs.getString(2).trim()));
            }
        }
        return r;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException {
        HttpSession s = req.getSession(false);
        if (s == null || s.getAttribute("nombre") == null) {
            json(res, 401, Map.of("error", "Su sesión terminó. Vuelva a entrar."));
            return;
        }
        try (Connection c = BaseDatos.GENERAL.conexion()) {
            json(res, 200, Map.of("marcas", lista(c), "puedeAgregar", puedeAgregar(s)));
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Catálogo de marcas", e);
            json(res, 500, Map.of("error", "No se pudo leer el catálogo de marcas."));
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
        req.setCharacterEncoding("UTF-8");
        HttpSession s = req.getSession(false);
        if (!puedeAgregar(s)) {
            json(res, 403, Map.of("error", "Su usuario no puede dar de alta marcas."));
            return;
        }
        if (!token(s).equals(req.getHeader("X-SIALSS-Token"))) {
            json(res, 403, Map.of("error", "La página caducó. Vuelva a abrirla."));
            return;
        }
        String nombre = req.getParameter("nombre") == null ? "" : req.getParameter("nombre").trim().replaceAll("\\s+", " ")
                .toUpperCase(Locale.ROOT);
        if (nombre.isEmpty()) {
            json(res, 400, Map.of("error", "Escriba el nombre de la marca."));
            return;
        }
        if (nombre.length() > LARGO) {
            json(res, 400, Map.of("error", "El nombre admite hasta " + LARGO + " caracteres."));
            return;
        }
        try (Connection c = BaseDatos.GENERAL.conexion()) {
            boolean auto = c.getAutoCommit();
            c.setAutoCommit(false);
            try {
                // Bloquea el catálogo mientras revisa y guarda, para que dos usuarios no den de alta la misma marca.
                try (Statement st = c.createStatement()) {
                    st.executeQuery("SELECT F_ClaMar FROM tb_marca FOR UPDATE").close();
                }
                Parecidos registradas = new Parecidos(false);
                for (Marca m : lista(c)) {
                    registradas.agregar(m.nombre());
                }
                Parecidos.Coincidencia ya = registradas.buscar(nombre);
                if (ya != null) {
                    c.rollback();
                    Map<String, Object> r = new LinkedHashMap<>();
                    r.put("error", "No se dio de alta \"" + nombre + "\": " + ya.motivo("la marca") + ".");
                    r.put("existente", ya.nombre());
                    json(res, 409, r);
                    return;
                }
                int clave;
                try (PreparedStatement ps = c.prepareStatement("INSERT INTO tb_marca (F_DesMar) VALUES (?)",
                        Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, nombre);
                    ps.executeUpdate();
                    try (ResultSet k = ps.getGeneratedKeys()) {
                        clave = k.next() ? k.getInt(1) : 0;
                    }
                }
                c.commit();
                LOG.info(() -> "Marca dada de alta por " + s.getAttribute("Usuario") + ": " + clave + " " + nombre);
                json(res, 200, Map.of("mensaje", "Se dio de alta la marca " + nombre + " con la clave " + clave + ".",
                        "marca", new Marca(clave, nombre), "marcas", lista(c)));
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(auto);
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Alta de marca", e);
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
