/*
 * Document   : ConceptosMovimientoServlet
 * Created on : 22/12/2026
 * Author     : sistemas_cedis
 * Updated on : 22/12/2026
 */
package mx.medalfa.sialss.catalogos;

import com.google.gson.Gson;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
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
 * Conceptos de movimiento al inventario (tb_coninv), pantalla ConMov.jsp. GET lista todos con su tipo
 * ({@link ConceptosMovimiento}); POST {@code accion=alta} con token {@code X-SIALSS-Token} da de alta uno con la clave
 * dentro del rango del tipo elegido, sin repetir clave ni descripción igual (sin acentos, signos ni espacios).
 * <p>
 * Ver y dar de alta: quien tiene ConMov.jsp en su menú, como antes. Nada se modifica ni se borra: tb_movinv ya usa
 * estas claves.
 */
@WebServlet("/ConceptosMovimiento")
public class ConceptosMovimientoServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(ConceptosMovimientoServlet.class.getName());
    private static final Gson GSON = new Gson();
    public static final String PAGINA = "ConMov.jsp";

    /** tipo = código de {@link ConceptosMovimiento.Tipo}, o null si la clave está fuera de los rangos. */
    public record Concepto(int clave, String descripcion, String tipo) {
    }

    /** Tiene ConMov.jsp en su menú (perfil + permisos por usuario). */
    public static boolean permitido(HttpSession s) {
        return s != null && s.getAttribute("nombre") != null && PoliticaSesion.acceso(s) != null
                && MenuSialss.tieneOpcion(PoliticaSesion.acceso(s), PoliticaSesion.perfil(s),
                        MenuSialss.idUsuario(s.getAttribute("IdUsu")), PAGINA);
    }

    static List<Concepto> lista(Connection c, boolean bloquear) throws SQLException {
        List<Concepto> r = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement("SELECT F_IdCon, F_DesCon FROM tb_coninv ORDER BY F_IdCon"
                + (bloquear ? " FOR UPDATE" : ""));
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int clave = rs.getInt(1);
                ConceptosMovimiento.Tipo t = ConceptosMovimiento.tipo(clave);
                String d = rs.getString(2);
                r.add(new Concepto(clave, d == null ? "" : d.trim(), t == null ? null : t.codigo));
            }
        }
        return r;
    }

    /** Rangos para la pantalla, en el orden de las pestañas. */
    static List<Map<String, Object>> tipos() {
        List<Map<String, Object>> r = new ArrayList<>();
        for (ConceptosMovimiento.Tipo t : ConceptosMovimiento.Tipo.values()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("codigo", t.codigo);
            m.put("titulo", t.titulo);
            m.put("desde", t.desde);
            m.put("hasta", t.hasta == Integer.MAX_VALUE ? null : t.hasta);
            m.put("rango", t.rango());
            r.add(m);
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
        if (!permitido(s)) {
            json(res, 403, Map.of("error", "Su usuario no tiene Concepto Movimiento en su menú."));
            return;
        }
        try (Connection c = BaseDatos.GENERAL.conexion()) {
            json(res, 200, Map.of("conceptos", lista(c, false), "tipos", tipos()));
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Conceptos de movimiento", e);
            json(res, 500, Map.of("error", "No se pudieron leer los conceptos de movimiento."));
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
        req.setCharacterEncoding("UTF-8");
        HttpSession s = req.getSession(false);
        if (!permitido(s)) {
            json(res, 403, Map.of("error", "Su usuario no puede dar de alta conceptos de movimiento."));
            return;
        }
        if (!CatalogosSimplesServlet.tokenValido(s, req.getHeader("X-SIALSS-Token"))
                || !"alta".equals(req.getParameter("accion"))) {
            json(res, 403, Map.of("error", "La página caducó. Vuelva a abrirla."));
            return;
        }
        ConceptosMovimiento.Tipo tipo = ConceptosMovimiento.Tipo.porCodigo(req.getParameter("tipo"));
        String descripcion = ConceptosMovimiento.limpiar(req.getParameter("descripcion"));
        String error = ConceptosMovimiento.revisar(tipo, req.getParameter("clave"), descripcion);
        if (error != null) {
            json(res, 400, Map.of("error", error));
            return;
        }
        int clave = ConceptosMovimiento.clave(req.getParameter("clave"));
        try (Connection c = BaseDatos.GENERAL.conexion()) {
            boolean auto = c.getAutoCommit();
            c.setAutoCommit(false);
            try {
                // Bloquea el catálogo mientras revisa: dos altas a la vez no toman la misma clave.
                List<Concepto> actuales = lista(c, true);
                Parecidos registrados = new Parecidos(false);
                for (Concepto k : actuales) {
                    if (k.clave() == clave) {
                        c.rollback();
                        Map<String, Object> r = new LinkedHashMap<>();
                        r.put("error", "La clave " + clave + " ya es de " + k.descripcion() + ". Use otra clave.");
                        r.put("existente", String.valueOf(clave));
                        json(res, 409, r);
                        return;
                    }
                    registrados.agregar(k.descripcion());
                }
                Parecidos.Coincidencia ya = registrados.buscar(descripcion);
                if (ya != null && ya.exacta()) {
                    c.rollback();
                    Map<String, Object> r = new LinkedHashMap<>();
                    r.put("error", "No se dio de alta \"" + descripcion + "\": ya existe el concepto " + ya.nombre() + ".");
                    r.put("existente", ya.nombre());
                    json(res, 409, r);
                    return;
                }
                try (PreparedStatement ps = c.prepareStatement("INSERT INTO tb_coninv (F_IdCon, F_DesCon) VALUES (?, ?)")) {
                    ps.setInt(1, clave);
                    ps.setString(2, descripcion);
                    ps.executeUpdate();
                }
                c.commit();
                LOG.info(() -> "Conceptos de movimiento: alta por " + s.getAttribute("nombre") + ": " + clave + " " + descripcion);
                json(res, 200, Map.of("mensaje", "Se dio de alta el concepto " + clave + " " + descripcion + " en "
                        + tipo.titulo + ".", "concepto", new Concepto(clave, descripcion, tipo.codigo),
                        "conceptos", lista(c, false)));
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(auto);
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Conceptos de movimiento: alta", e);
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
