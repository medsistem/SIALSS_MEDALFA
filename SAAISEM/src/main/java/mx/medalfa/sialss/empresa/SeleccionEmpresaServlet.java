/*
 * Document   : SeleccionEmpresaServlet
 * Created on : 23/11/2026
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package mx.medalfa.sialss.empresa;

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
 * Selección de empresa por proyecto (SeleccionEmpresa.jsp). GET: empresas (tb_empresa, con su logo) y proyectos con su
 * empresa. POST {@code accion=asignar}: guarda tb_proyectos.F_IdEmp (vacío = sin empresa, logo de Medalfa).
 * Solo quien tiene la opción "Selección de Empresa" en su menú.
 */
@WebServlet("/SeleccionEmpresa")
public class SeleccionEmpresaServlet extends HttpServlet {

    public static final String PAGINA = "SeleccionEmpresa.jsp";
    private static final Logger LOG = Logger.getLogger(SeleccionEmpresaServlet.class.getName());
    private static final String TOKEN = "sialss.empresa.token";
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

    public static boolean autorizado(HttpSession s) {
        return s != null && PoliticaSesion.acceso(s) != null && MenuSialss.tieneOpcion(PoliticaSesion.acceso(s),
                PoliticaSesion.perfil(s), MenuSialss.idUsuario(s.getAttribute("IdUsu")), PAGINA);
    }

    /** ¿Ya se aplicó el script 10 (columna tb_proyectos.F_IdEmp)? */
    static boolean conColumna(Connection c) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() "
                + "AND TABLE_NAME = 'tb_proyectos' AND COLUMN_NAME = 'F_IdEmp'"); ResultSet rs = ps.executeQuery()) {
            return rs.next();
        }
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException {
        if (!autorizado(req.getSession(false))) {
            json(res, 403, Map.of("error", "No tiene permiso para elegir la empresa de los proyectos."));
            return;
        }
        try (Connection c = BaseDatos.GENERAL.conexion()) {
            List<Map<String, Object>> empresas = new ArrayList<>();
            for (Empresas.Empresa e : Empresas.lista(c)) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", e.id());
                m.put("clave", e.clave());
                m.put("nombre", e.nombre());
                m.put("rfc", e.rfc());
                m.put("logo", e.logo());
                String motivo = Empresas.motivoLogo(getServletContext(), e.logo());
                m.put("logoExiste", motivo.isEmpty());
                m.put("logoMotivo", motivo);
                m.put("activa", e.activa());
                m.put("logoGobierno", e.logoGobierno());
                empresas.add(m);
            }
            boolean columna = conColumna(c);
            List<Map<String, Object>> proyectos = new ArrayList<>();
            try (PreparedStatement ps = c.prepareStatement("SELECT F_Id, F_DesProy, F_Nomenclatura, "
                    + (columna ? "F_IdEmp" : "NULL") + " FROM tb_proyectos ORDER BY F_Id"); ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", rs.getInt(1));
                    m.put("nombre", rs.getString(2));
                    m.put("nomenclatura", rs.getString(3));
                    m.put("empresa", rs.getObject(4) == null ? null : rs.getInt(4));
                    proyectos.add(m);
                }
            }
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("empresas", empresas);
            r.put("proyectos", proyectos);
            r.put("columna", columna);
            r.put("columnaGobierno", Empresas.conLogoGobierno(c));
            r.put("gobiernos", Empresas.logosGobierno(getServletContext()));
            r.put("logosEmpresa", Empresas.logosEmpresa(getServletContext()));
            json(res, 200, r);
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Selección de empresa", e);
            json(res, 500, Map.of("error", ErrorBase.mensaje(e)));
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
        req.setCharacterEncoding("UTF-8");
        HttpSession s = req.getSession(false);
        if (!autorizado(s)) {
            json(res, 403, Map.of("error", "No tiene permiso para elegir la empresa de los proyectos."));
            return;
        }
        if (!token(s).equals(req.getHeader("X-SIALSS-Token"))) {
            json(res, 403, Map.of("error", "La página caducó. Vuelva a abrirla."));
            return;
        }
        if ("gobierno".equals(req.getParameter("accion"))) {
            gobierno(req, res, s);
            return;
        }
        if ("logoEmpresa".equals(req.getParameter("accion"))) {
            logoEmpresa(req, res, s);
            return;
        }
        String proyecto = String.valueOf(req.getParameter("proyecto")).trim();
        String empresa = req.getParameter("empresa") == null ? "" : req.getParameter("empresa").trim();
        if (!proyecto.matches("\\d{1,9}") || !(empresa.isEmpty() || empresa.matches("\\d{1,9}"))) {
            json(res, 400, Map.of("error", "Datos no válidos."));
            return;
        }
        try (Connection c = BaseDatos.GENERAL.conexion()) {
            if (!conColumna(c)) {
                json(res, 409, Map.of("error", "Falta aplicar el script 10_empresa_por_proyecto.sql en la base (columna tb_proyectos.F_IdEmp)."));
                return;
            }
            String nombreEmpresa = "Medalfa (logo de siempre)";
            if (!empresa.isEmpty()) {
                try (PreparedStatement ps = c.prepareStatement("SELECT F_Empresa, F_activo FROM tb_empresa WHERE F_IdEmp = ?")) {
                    ps.setInt(1, Integer.parseInt(empresa));
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            json(res, 404, Map.of("error", "No existe la empresa " + empresa + "."));
                            return;
                        }
                        if (rs.getInt(2) != 1) {
                            json(res, 409, Map.of("error", "La empresa " + rs.getString(1) + " no está activa."));
                            return;
                        }
                        nombreEmpresa = rs.getString(1);
                    }
                }
            }
            int n;
            try (PreparedStatement ps = c.prepareStatement("UPDATE tb_proyectos SET F_IdEmp = ? WHERE F_Id = ?")) {
                if (empresa.isEmpty()) {
                    ps.setNull(1, java.sql.Types.INTEGER);
                } else {
                    ps.setInt(1, Integer.parseInt(empresa));
                }
                ps.setInt(2, Integer.parseInt(proyecto));
                n = ps.executeUpdate();
            }
            if (n == 0) {
                json(res, 404, Map.of("error", "No existe el proyecto " + proyecto + "."));
                return;
            }
            Empresas.cambio(); // la barra superior de las sesiones vuelve a leer su logo
            String ne = nombreEmpresa;
            LOG.info(() -> "Empresa del proyecto " + proyecto + " → " + (empresa.isEmpty() ? "ninguna" : empresa)
                    + " por " + s.getAttribute("Usuario"));
            json(res, 200, Map.of("mensaje", "El proyecto " + proyecto + " usará el logo de " + ne
                    + " en remisiones y marbetes."));
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Selección de empresa", e);
            json(res, 500, Map.of("error", ErrorBase.mensaje(e)));
        }
    }

    /** POST accion=gobierno: guarda tb_empresa.F_logo_gobierno (solo una imagen de imagenes/Gobierno_*; vacío = ninguno). */
    private void gobierno(HttpServletRequest req, HttpServletResponse res, HttpSession s) throws IOException {
        String empresa = String.valueOf(req.getParameter("empresa")).trim();
        String logo = req.getParameter("logo") == null ? "" : req.getParameter("logo").trim();
        if (!empresa.matches("\\d{1,9}")) {
            json(res, 400, Map.of("error", "Datos no válidos."));
            return;
        }
        if (!logo.isEmpty() && !Empresas.logosGobierno(getServletContext()).contains(logo)) {
            json(res, 400, Map.of("error", "El logo de gobierno debe ser una imagen de las carpetas imagenes/Gobierno_*."));
            return;
        }
        try (Connection c = BaseDatos.GENERAL.conexion()) {
            if (!Empresas.conLogoGobierno(c)) {
                json(res, 409, Map.of("error", "Falta aplicar el script 12_logo_gobierno_empresa.sql en la base (columna tb_empresa.F_logo_gobierno)."));
                return;
            }
            int n;
            try (PreparedStatement ps = c.prepareStatement("UPDATE tb_empresa SET F_logo_gobierno = ? WHERE F_IdEmp = ?")) {
                if (logo.isEmpty()) {
                    ps.setNull(1, java.sql.Types.VARCHAR);
                } else {
                    ps.setString(1, logo);
                }
                ps.setInt(2, Integer.parseInt(empresa));
                n = ps.executeUpdate();
            }
            if (n == 0) {
                json(res, 404, Map.of("error", "No existe la empresa " + empresa + "."));
                return;
            }
            LOG.info(() -> "Logo de gobierno de la empresa " + empresa + " → " + (logo.isEmpty() ? "ninguno" : logo)
                    + " por " + s.getAttribute("Usuario"));
            json(res, 200, Map.of("mensaje", logo.isEmpty() ? "Se quitó el logo de gobierno de la empresa."
                    : "Se guardó el logo de gobierno de la empresa."));
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Logo de gobierno", e);
            json(res, 500, Map.of("error", ErrorBase.mensaje(e)));
        }
    }

    /**
     * POST accion=logoEmpresa: guarda tb_empresa.F_logo_empresa (una imagen de las carpetas de imagenes/ que no sean de
     * gobierno; vacío = sin logo, se usa el de Medalfa). Solo se aceptan imágenes legibles de la lista disponible.
     */
    private void logoEmpresa(HttpServletRequest req, HttpServletResponse res, HttpSession s) throws IOException {
        String empresa = String.valueOf(req.getParameter("empresa")).trim();
        String logo = req.getParameter("logo") == null ? "" : req.getParameter("logo").trim();
        if (!empresa.matches("\\d{1,9}")) {
            json(res, 400, Map.of("error", "Datos no válidos."));
            return;
        }
        if (!logo.isEmpty() && !Empresas.logosEmpresa(getServletContext()).contains(logo)) {
            json(res, 400, Map.of("error", "El logo debe ser una imagen válida (PNG, JPG o GIF) de las carpetas de imagenes/."));
            return;
        }
        try (Connection c = BaseDatos.GENERAL.conexion()) {
            int n;
            try (PreparedStatement ps = c.prepareStatement("UPDATE tb_empresa SET F_logo_empresa = ? WHERE F_IdEmp = ?")) {
                ps.setString(1, logo); // "" cuando no tiene logo (los lectores tratan vacío = sin logo)
                ps.setInt(2, Integer.parseInt(empresa));
                n = ps.executeUpdate();
            }
            if (n == 0) {
                json(res, 404, Map.of("error", "No existe la empresa " + empresa + "."));
                return;
            }
            Empresas.cambio(); // la barra superior de las sesiones vuelve a leer su logo
            LOG.info(() -> "Logo de la empresa " + empresa + " → " + (logo.isEmpty() ? "ninguno" : logo)
                    + " por " + s.getAttribute("Usuario"));
            json(res, 200, Map.of("mensaje", logo.isEmpty() ? "Se quitó el logo de la empresa (saldrá el de Medalfa)."
                    : "Se guardó el logo de la empresa."));
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Logo de la empresa", e);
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
