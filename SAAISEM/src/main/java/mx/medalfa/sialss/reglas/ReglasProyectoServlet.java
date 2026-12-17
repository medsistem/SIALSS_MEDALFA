/*
 * Document   : ReglasProyectoServlet
 * Created on : 16/12/2026
 * Author     : sistemas_cedis
 * Updated on : 16/12/2026
 */
package mx.medalfa.sialss.reglas;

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
import mx.medalfa.sialss.dao.Consultas;
import mx.medalfa.sialss.dao.Fila;
import mx.medalfa.sialss.menu.MenuSialss;
import mx.medalfa.sialss.seguridad.PoliticaSesion;

/**
 * Reglas por proyecto (ReglasProyecto.jsp, tabla tb_proyecto_regla). GET: proyectos con su caducidad mínima al recibir.
 * POST: guarda la de un proyecto (vacío = sin regla). Solo quien tiene la opción en su menú.
 */
@WebServlet("/ReglasProyecto")
public class ReglasProyectoServlet extends HttpServlet {

    public static final String PAGINA = "ReglasProyecto.jsp";
    private static final Logger LOG = Logger.getLogger(ReglasProyectoServlet.class.getName());
    private static final String TOKEN = "sialss.reglas.token";
    private static final String[] CAMPOS = {"id", "nombre", "nomenclatura", "meses", "mesesCanje", "usuario", "fecha"};
    private static final Gson GSON = new Gson();
    static final int MESES_MAXIMO = 60;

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

    /** Meses capturados: vacío = null; con letras o fuera de 1 a 60 = IllegalArgumentException. */
    static Integer meses(String t) {
        String s = t == null ? "" : t.trim();
        if (s.isEmpty()) {
            return null;
        }
        if (!s.matches("\\d{1,2}") || Integer.parseInt(s) < 1 || Integer.parseInt(s) > MESES_MAXIMO) {
            throw new IllegalArgumentException("Los meses deben ser un número entero de 1 a " + MESES_MAXIMO + ".");
        }
        return Integer.valueOf(s);
    }

    /** La carta canje solo puede bajar el mínimo. */
    static void validar(Integer meses, Integer canje) {
        if (canje != null && meses == null) {
            throw new IllegalArgumentException("Capture primero los meses mínimos sin carta canje.");
        }
        if (canje != null && canje >= meses) {
            throw new IllegalArgumentException("Los meses con carta canje deben ser menos que los meses sin carta.");
        }
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException {
        if (!autorizado(req.getSession(false))) {
            json(res, 403, Map.of("error", "No tiene permiso para las reglas por proyecto."));
            return;
        }
        try (Connection c = BaseDatos.GENERAL.conexion()) {
            List<Map<String, Object>> proyectos = new ArrayList<>();
            for (Fila f : Consultas.lista(c, "SELECT p.F_Id, p.F_DesProy, p.F_Nomenclatura, IFNULL(r.F_MesesRecibo, ''), "
                    + "IFNULL(r.F_MesesReciboCanje, ''), IFNULL(r.F_Usuario, ''), IFNULL(DATE_FORMAT(r.F_Fecha, '%d/%m/%Y %H:%i'), '') "
                    + "FROM tb_proyectos p LEFT JOIN tb_proyecto_regla r ON r.F_IdProyecto = p.F_Id ORDER BY p.F_Id")) {
                Map<String, Object> m = new LinkedHashMap<>();
                for (int i = 0; i < CAMPOS.length; i++) {
                    m.put(CAMPOS[i], f.get(i + 1));
                }
                proyectos.add(m);
            }
            json(res, 200, Map.of("proyectos", proyectos));
        } catch (SQLException e) {
            error(res, e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
        req.setCharacterEncoding("UTF-8");
        HttpSession s = req.getSession(false);
        if (!autorizado(s)) {
            json(res, 403, Map.of("error", "No tiene permiso para las reglas por proyecto."));
            return;
        }
        if (!token(s).equals(req.getHeader("X-SIALSS-Token"))) {
            json(res, 403, Map.of("error", "La página caducó. Vuelva a abrirla."));
            return;
        }
        String proyecto = String.valueOf(req.getParameter("proyecto")).trim();
        Integer meses;
        Integer canje;
        try {
            if (!proyecto.matches("\\d{1,9}")) {
                throw new IllegalArgumentException("Proyecto no válido.");
            }
            meses = meses(req.getParameter("meses"));
            canje = meses(req.getParameter("mesesCanje"));
            validar(meses, canje);
        } catch (IllegalArgumentException e) {
            json(res, 400, Map.of("error", e.getMessage()));
            return;
        }
        String usuario = String.valueOf(s.getAttribute("nombre"));
        try (Connection c = BaseDatos.GENERAL.conexion()) {
            List<Fila> p = Consultas.lista(c, "SELECT F_DesProy FROM tb_proyectos WHERE F_Id = ?", proyecto);
            if (p.isEmpty()) {
                json(res, 404, Map.of("error", "No existe el proyecto " + proyecto + "."));
                return;
            }
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO tb_proyecto_regla (F_IdProyecto, F_MesesRecibo, "
                    + "F_MesesReciboCanje, F_Usuario) VALUES (?,?,?,?) ON DUPLICATE KEY UPDATE F_MesesRecibo = VALUES(F_MesesRecibo), "
                    + "F_MesesReciboCanje = VALUES(F_MesesReciboCanje), F_Usuario = VALUES(F_Usuario), F_Fecha = NOW()")) {
                Consultas.asignar(ps, proyecto, meses, canje, usuario);
                ps.executeUpdate();
            }
            LOG.log(Level.INFO, "Reglas por proyecto: {0} dejó el proyecto {1} con {2} meses y {3} con carta canje",
                    new Object[]{usuario, proyecto, meses, canje});
            json(res, 200, Map.of("mensaje", p.get(0).get(1) + (meses == null ? " queda sin caducidad mínima propia."
                    : " pide al menos " + meses + " meses de caducidad al recibir"
                    + (canje == null ? "." : ", o " + canje + " con carta canje."))));
        } catch (SQLException e) {
            error(res, e);
        }
    }

    private static void error(HttpServletResponse res, SQLException e) throws IOException {
        LOG.log(Level.SEVERE, "Reglas por proyecto", e);
        json(res, 500, Map.of("error", e.getErrorCode() == 1146
                ? "Falta aplicar el script proyecto_reglas.sql en la base." : ErrorBase.mensaje(e)));
    }

    private static void json(HttpServletResponse res, int estado, Object cuerpo) throws IOException {
        res.setStatus(estado);
        res.setContentType("application/json;charset=UTF-8");
        res.setHeader("Cache-Control", "no-store");
        res.getWriter().write(GSON.toJson(cuerpo));
    }
}
