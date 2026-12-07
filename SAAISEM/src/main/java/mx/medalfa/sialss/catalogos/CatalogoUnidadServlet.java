/*
 * Document   : CatalogoUnidadServlet
 * Created on : 02/12/2026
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
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;
import mx.medalfa.sialss.config.BaseDatos;
import mx.medalfa.sialss.dao.Consultas;
import mx.medalfa.sialss.dao.Fila;
import mx.medalfa.sialss.menu.MenuSialss;
import mx.medalfa.sialss.seguridad.PoliticaSesion;

/**
 * Catálogo por unidad (CatalogoPorUnidad.jsp): qué claves del catálogo general (tb_medica) tiene asignadas cada unidad
 * (tb_uniatn), en tb_medicaunidad (una fila por unidad y clave; despliegue/catalogo_unidad.sql).
 * <ul>
 * <li>GET {@code accion=unidades}: unidades con el número de claves asignadas.</li>
 * <li>GET {@code accion=claves&unidad=&texto=&grupo=MED|EQ|TODOS&ver=todas|asignadas|libres&pagina=}: 100 por página.</li>
 * <li>POST {@code accion=asignar|quitar&unidad=&claves=a,b,c} · {@code accion=cantidad&unidad=&clave=&cantMax=} ·
 * {@code accion=asignarFiltro&unidad=&texto=&grupo=} (todo lo que coincide) · {@code accion=copiar&unidad=&origen=}.
 * Todos con {@code token}.</li>
 * </ul>
 * Solo quien tiene la opción en su menú. Todo con consultas parametrizadas.
 */
@WebServlet("/CatalogoUnidad")
public class CatalogoUnidadServlet extends HttpServlet {

    public static final String PAGINA = "CatalogoPorUnidad.jsp";
    private static final Logger LOG = Logger.getLogger(CatalogoUnidadServlet.class.getName());
    private static final String TOKEN = "sialss.catalogounidad.token";
    private static final Gson GSON = new Gson();
    static final int POR_PAGINA = 100;
    static final int MAX_CLAVES = 2000;

    /** Medicamento y material de curación; lo demás es equipo (igual que medicamento.jsp y catalogoEquipos.jsp). */
    static String filtroGrupo(String grupo) {
        return switch (String.valueOf(grupo)) {
            case "MED" -> " AND m.F_TipMed IN (2504, 2505)";
            case "EQ" -> " AND m.F_TipMed NOT IN (2504, 2505)";
            default -> "";
        };
    }

    static String filtroVer(String ver) {
        return switch (String.valueOf(ver)) {
            case "asignadas" -> " AND mu.F_ClaPro IS NOT NULL";
            case "libres" -> " AND mu.F_ClaPro IS NULL";
            default -> "";
        };
    }

    /** Texto a buscar en clave, clave SS o descripción; vacío = todo. */
    static String limpiarTexto(String t) {
        if (t == null) {
            return "";
        }
        t = t.trim();
        return t.length() > 80 ? t.substring(0, 80) : t;
    }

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

    public static boolean autorizado(HttpSession s) {
        return s != null && PoliticaSesion.acceso(s) != null && MenuSialss.tieneOpcion(PoliticaSesion.acceso(s),
                PoliticaSesion.perfil(s), MenuSialss.idUsuario(s.getAttribute("IdUsu")), PAGINA);
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException {
        if (!autorizado(req.getSession(false))) {
            json(res, 403, Map.of("error", "No tiene permiso para el catálogo por unidad."));
            return;
        }
        try (Connection c = BaseDatos.GENERAL.conexion()) {
            switch (String.valueOf(req.getParameter("accion"))) {
                case "unidades" -> {
                    List<Map<String, Object>> l = new ArrayList<>();
                    for (Fila f : Consultas.lista(c, "SELECT u.F_ClaCli, u.F_NomCli, u.F_StsCli, "
                            + "(SELECT COUNT(*) FROM tb_medicaunidad mu WHERE mu.F_ClaUni = u.F_ClaCli) "
                            + "FROM tb_uniatn u ORDER BY u.F_NomCli, u.F_ClaCli")) {
                        Map<String, Object> m = new LinkedHashMap<>();
                        m.put("clave", f.get(1));
                        m.put("nombre", f.get(2));
                        m.put("activa", "A".equals(f.get(3)));
                        m.put("asignadas", f.entero(4));
                        l.add(m);
                    }
                    json(res, 200, Map.of("unidades", l));
                }
                case "claves" -> claves(c, req, res);
                default -> json(res, 400, Map.of("error", "Acción no válida."));
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Catálogo por unidad", e);
            json(res, 500, Map.of("error", "No se pudo consultar la base de datos. ¿Ya se aplicó despliegue/catalogo_unidad.sql?"));
        }
    }

    private void claves(Connection c, HttpServletRequest req, HttpServletResponse res) throws SQLException, IOException {
        String unidad = req.getParameter("unidad");
        if (!existeUnidad(c, unidad)) {
            json(res, 400, Map.of("error", "Elija una unidad."));
            return;
        }
        String texto = limpiarTexto(req.getParameter("texto"));
        int pagina = 1;
        try {
            pagina = Math.max(1, Integer.parseInt(String.valueOf(req.getParameter("pagina"))));
        } catch (NumberFormatException e) {
            // primera página
        }
        String desde = " FROM tb_medica m LEFT JOIN tb_medicaunidad mu ON mu.F_ClaPro = m.F_ClaPro AND mu.F_ClaUni = ? "
                + "LEFT JOIN tb_tipmed t ON t.F_TipMed = m.F_TipMed "
                + "WHERE (? = '' OR m.F_ClaPro LIKE ? OR m.F_ClaProSS LIKE ? OR m.F_DesPro LIKE ?)"
                + filtroGrupo(req.getParameter("grupo")) + filtroVer(req.getParameter("ver"));
        String like = "%" + texto.replace("%", "").replace("_", "\\_") + "%";
        Object[] p = {unidad, texto, like, like, like};
        int total = Consultas.lista(c, "SELECT COUNT(*)" + desde, p).get(0).entero(1);
        int asignadas = Consultas.lista(c, "SELECT COUNT(*) FROM tb_medicaunidad WHERE F_ClaUni = ?", unidad).get(0).entero(1);
        List<Map<String, Object>> l = new ArrayList<>();
        for (Fila f : Consultas.lista(c, "SELECT m.F_ClaPro, m.F_ClaProSS, m.F_DesPro, IFNULL(m.F_PrePro, ''), "
                + "IFNULL(t.F_DesMed, m.F_TipMed), m.F_StsPro, mu.F_ClaPro IS NOT NULL, IFNULL(mu.F_CantMax, 0)" + desde
                + " ORDER BY m.F_ClaPro + 0, m.F_ClaPro LIMIT " + POR_PAGINA + " OFFSET " + (pagina - 1) * POR_PAGINA, p)) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("clave", f.get(1));
            m.put("claveSS", f.get(2));
            m.put("descripcion", f.get(3));
            m.put("presentacion", f.get(4));
            m.put("tipo", f.get(5));
            m.put("activa", "A".equals(f.get(6)));
            m.put("asignada", "1".equals(f.get(7)));
            m.put("cantMax", f.entero(8));
            l.add(m);
        }
        json(res, 200, Map.of("claves", l, "total", total, "pagina", pagina, "porPagina", POR_PAGINA, "asignadas", asignadas));
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
        req.setCharacterEncoding("UTF-8");
        HttpSession s = req.getSession(false);
        if (!autorizado(s)) {
            json(res, 403, Map.of("error", "No tiene permiso para el catálogo por unidad."));
            return;
        }
        if (!igual(token(s), req.getParameter("token"))) {
            json(res, 403, Map.of("error", "La página caducó. Recárguela e intente de nuevo."));
            return;
        }
        String unidad = req.getParameter("unidad");
        String usuario = String.valueOf(s.getAttribute("nombre"));
        try (Connection c = BaseDatos.GENERAL.conexion()) {
            if (!existeUnidad(c, unidad)) {
                json(res, 400, Map.of("error", "Elija una unidad."));
                return;
            }
            String accion = String.valueOf(req.getParameter("accion"));
            int n;
            switch (accion) {
                case "asignar", "quitar" -> {
                    List<String> claves = claves(req.getParameter("claves"));
                    if (claves.isEmpty() || claves.size() > MAX_CLAVES) {
                        json(res, 400, Map.of("error", "Seleccione de 1 a " + MAX_CLAVES + " claves."));
                        return;
                    }
                    List<Object> p = new ArrayList<>();
                    p.add(unidad);
                    if ("asignar".equals(accion)) {
                        p.add(usuario);
                    }
                    p.addAll(claves);
                    String sql = "asignar".equals(accion)
                            ? "INSERT IGNORE INTO tb_medicaunidad (F_ClaUni, F_ClaPro, F_Usuario) SELECT ?, F_ClaPro, ? "
                            + "FROM tb_medica WHERE F_ClaPro IN (" + Consultas.marcas(claves.size()) + ")"
                            : "DELETE FROM tb_medicaunidad WHERE F_ClaUni = ? AND F_ClaPro IN (" + Consultas.marcas(claves.size()) + ")";
                    n = ejecutar(c, sql, p.toArray());
                }
                case "asignarFiltro" -> {
                    String texto = limpiarTexto(req.getParameter("texto"));
                    String like = "%" + texto.replace("%", "").replace("_", "\\_") + "%";
                    n = ejecutar(c, "INSERT IGNORE INTO tb_medicaunidad (F_ClaUni, F_ClaPro, F_Usuario) SELECT ?, m.F_ClaPro, ? "
                            + "FROM tb_medica m WHERE (? = '' OR m.F_ClaPro LIKE ? OR m.F_ClaProSS LIKE ? OR m.F_DesPro LIKE ?)"
                            + filtroGrupo(req.getParameter("grupo")), unidad, usuario, texto, like, like, like);
                }
                case "copiar" -> {
                    String origen = req.getParameter("origen");
                    if (!existeUnidad(c, origen) || origen.equals(unidad)) {
                        json(res, 400, Map.of("error", "Elija otra unidad de la cual copiar."));
                        return;
                    }
                    n = ejecutar(c, "INSERT IGNORE INTO tb_medicaunidad (F_ClaUni, F_ClaPro, F_CantMax, F_Usuario) "
                            + "SELECT ?, F_ClaPro, F_CantMax, ? FROM tb_medicaunidad WHERE F_ClaUni = ?", unidad, usuario, origen);
                }
                case "cantidad" -> {
                    int cant;
                    try {
                        cant = Integer.parseInt(String.valueOf(req.getParameter("cantMax")).trim());
                    } catch (NumberFormatException e) {
                        cant = -1;
                    }
                    if (cant < 0 || cant > 99_999_999) {
                        json(res, 400, Map.of("error", "La cantidad máxima debe ser un número entero de 0 en adelante (0 = sin límite)."));
                        return;
                    }
                    n = ejecutar(c, "UPDATE tb_medicaunidad SET F_CantMax = ?, F_FecActualizada = CURRENT_DATE, F_Usuario = ? "
                            + "WHERE F_ClaUni = ? AND F_ClaPro = ?", cant, usuario, unidad, req.getParameter("clave"));
                    if (n == 0) {
                        json(res, 404, Map.of("error", "Esa clave ya no está asignada a la unidad."));
                        return;
                    }
                }
                default -> {
                    json(res, 400, Map.of("error", "Acción no válida."));
                    return;
                }
            }
            LOG.log(Level.INFO, "Catálogo por unidad: {0} {1} en la unidad {2}: {3} claves",
                    new Object[]{usuario, accion, unidad, n});
            int asignadas = Consultas.lista(c, "SELECT COUNT(*) FROM tb_medicaunidad WHERE F_ClaUni = ?", unidad).get(0).entero(1);
            json(res, 200, Map.of("ok", true, "cambios", n, "asignadas", asignadas));
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Catálogo por unidad", e);
            json(res, 500, Map.of("error", "No se pudo guardar el cambio."));
        }
    }

    /** Claves separadas por coma, sin repetir ni vacías (máx. 30 caracteres cada una, como tb_medica). */
    static List<String> claves(String texto) {
        Set<String> s = new LinkedHashSet<>();
        if (texto != null) {
            for (String t : texto.split(",")) {
                String v = t.trim();
                if (!v.isEmpty() && v.length() <= 30) {
                    s.add(v);
                }
            }
        }
        return new ArrayList<>(s);
    }

    private static boolean existeUnidad(Connection c, String unidad) throws SQLException {
        return unidad != null && !unidad.isBlank()
                && !Consultas.lista(c, "SELECT 1 FROM tb_uniatn WHERE F_ClaCli = ?", unidad).isEmpty();
    }

    private static int ejecutar(Connection c, String sql, Object... p) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            Consultas.asignar(ps, p);
            return ps.executeUpdate();
        }
    }

    private static boolean igual(String a, String b) {
        return b != null && MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }

    private static void json(HttpServletResponse res, int estado, Object cuerpo) throws IOException {
        res.setStatus(estado);
        res.setContentType("application/json;charset=UTF-8");
        res.setHeader("Cache-Control", "no-store");
        res.getWriter().write(GSON.toJson(cuerpo));
    }
}
