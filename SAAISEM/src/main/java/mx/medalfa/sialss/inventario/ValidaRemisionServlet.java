/*
 * Document   : ValidaRemisionServlet
 * Created on : 02/12/2026
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package mx.medalfa.sialss.inventario;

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
import mx.medalfa.sialss.dao.Consultas;
import mx.medalfa.sialss.dao.Fila;
import mx.medalfa.sialss.dao.LoginDao;
import mx.medalfa.sialss.menu.MenuSialss;
import mx.medalfa.sialss.seguridad.Acceso;
import mx.medalfa.sialss.seguridad.PoliticaSesion;

/**
 * Validación de OC, remisión y proveedor de la Entrada manual (captura.jsp) con PIN de autorizador.
 * GET {@code accion=validar&orden=&remision=&proveedor=} · {@code accion=autorizadores}.
 * POST {@code accion=autorizar&orden=&remision=&proveedor=&autorizador=&pin=&token=}: 3 PIN incorrectos bloquean la
 * autorización en esa sesión por 10 minutos (no se suspende al autorizador: el PIN lo escribe otra persona).
 */
@WebServlet("/ValidaRemision")
public class ValidaRemisionServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(ValidaRemisionServlet.class.getName());
    private static final Gson GSON = new Gson();
    private static final String TOKEN = "sialss.validaremision.token";
    private static final String INTENTOS = "sialss.validaremision.intentos";
    private static final String BLOQUEO = "sialss.validaremision.bloqueo";
    static final int MAX_INTENTOS = 3;
    static final long BLOQUEO_MS = 10 * 60 * 1000L;
    public static final String PAGINA = "captura.jsp";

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

    static boolean autorizado(HttpSession s) {
        return s != null && PoliticaSesion.acceso(s) != null && MenuSialss.tieneOpcion(PoliticaSesion.acceso(s),
                PoliticaSesion.perfil(s), MenuSialss.idUsuario(s.getAttribute("IdUsu")), PAGINA);
    }

    static List<Map<String, Object>> autorizadores(Connection c) throws SQLException {
        List<Map<String, Object>> l = new ArrayList<>();
        for (Fila f : Consultas.lista(c, "SELECT F_IdUsu, TRIM(CONCAT(IFNULL(F_Nombre, ''), ' ', IFNULL(F_Apellido, ''))) FROM "
                + Acceso.TABLA_USUARIOS + " WHERE F_Acceso = 'ALMACEN' AND F_Status = 'A' AND F_Pin IS NOT NULL AND F_TipUsu IN ("
                + Consultas.marcas(ValidacionRemision.PERFILES_AUTORIZAN.size()) + ") ORDER BY 2",
                ValidacionRemision.PERFILES_AUTORIZAN.toArray())) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", f.entero(1));
            m.put("nombre", f.get(2));
            l.add(m);
        }
        return l;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException {
        HttpSession s = req.getSession(false);
        if (!autorizado(s)) {
            json(res, 403, Map.of("error", "No tiene permiso para la entrada manual."));
            return;
        }
        try (Connection c = BaseDatos.GENERAL.conexion()) {
            switch (String.valueOf(req.getParameter("accion"))) {
                case "validar" -> {
                    String o = req.getParameter("orden"), r = req.getParameter("remision"), p = req.getParameter("proveedor");
                    ValidacionRemision.Resultado v = ValidacionRemision.evaluar(c, o, r, p);
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("completo", v.completo());
                    m.put("requierePin", v.requierePin());
                    m.put("autorizada", v.requierePin() && ValidacionRemision.autorizada(s, o, r, p));
                    m.put("motivo", v.motivo());
                    m.put("mensaje", v.mensaje());
                    json(res, 200, m);
                }
                case "autorizadores" -> json(res, 200, Map.of("autorizadores", autorizadores(c)));
                default -> json(res, 400, Map.of("error", "Acción no válida."));
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Validación de remisión", e);
            json(res, 500, Map.of("error", "No se pudo validar la remisión."));
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
        req.setCharacterEncoding("UTF-8");
        HttpSession s = req.getSession(false);
        if (!autorizado(s)) {
            json(res, 403, Map.of("error", "No tiene permiso para la entrada manual."));
            return;
        }
        String tk = req.getParameter("token");
        if (tk == null || !MessageDigest.isEqual(token(s).getBytes(StandardCharsets.UTF_8), tk.getBytes(StandardCharsets.UTF_8))) {
            json(res, 403, Map.of("error", "La página caducó. Recárguela e intente de nuevo."));
            return;
        }
        if (!"autorizar".equals(req.getParameter("accion"))) {
            json(res, 400, Map.of("error", "Acción no válida."));
            return;
        }
        Object hasta = s.getAttribute(BLOQUEO);
        if (hasta instanceof Long h && System.currentTimeMillis() < h) {
            json(res, 429, Map.of("error", "Demasiados PIN incorrectos. Espere unos minutos e intente de nuevo."));
            return;
        }
        String o = req.getParameter("orden"), r = req.getParameter("remision"), p = req.getParameter("proveedor");
        int idAutoriza;
        try {
            idAutoriza = Integer.parseInt(String.valueOf(req.getParameter("autorizador")));
        } catch (NumberFormatException e) {
            json(res, 400, Map.of("error", "Elija quién autoriza."));
            return;
        }
        String pin = req.getParameter("pin");
        try (Connection c = BaseDatos.GENERAL.conexion()) {
            ValidacionRemision.Resultado v = ValidacionRemision.evaluar(c, o, r, p);
            if (!v.requierePin()) {
                json(res, 200, Map.of("ok", true, "mensaje", v.mensaje()));
                return;
            }
            boolean esAutorizador = autorizadores(c).stream().anyMatch(a -> ((Integer) a.get("id")) == idAutoriza);
            boolean correcto = esAutorizador && pin != null && new LoginDao(c, Acceso.ALMACEN).pinCorrecto(idAutoriza, pin);
            if (!correcto) {
                int n = (s.getAttribute(INTENTOS) instanceof Integer i ? i : 0) + 1;
                s.setAttribute(INTENTOS, n);
                LOG.log(Level.WARNING, "Validación de remisión: PIN incorrecto ({0} de {1}) del autorizador {2}; usuario {3}, OC {4}",
                        new Object[]{n, MAX_INTENTOS, idAutoriza, s.getAttribute("nombre"), o});
                if (n >= MAX_INTENTOS) {
                    s.setAttribute(BLOQUEO, System.currentTimeMillis() + BLOQUEO_MS);
                    s.removeAttribute(INTENTOS);
                    json(res, 429, Map.of("error", "PIN incorrecto. Se bloqueó la autorización por 10 minutos."));
                } else {
                    json(res, 400, Map.of("error", "PIN incorrecto. Le quedan " + (MAX_INTENTOS - n) + " intentos."));
                }
                return;
            }
            s.removeAttribute(INTENTOS);
            ValidacionRemision.registrar(c, o, r, p, v.motivo(), idAutoriza, String.valueOf(s.getAttribute("nombre")));
            ValidacionRemision.marcarAutorizada(s, o, r, p);
            LOG.log(Level.INFO, "Validación de remisión: autorizada por {0} para {1} (OC {2}, remisión {3}, {4})",
                    new Object[]{idAutoriza, s.getAttribute("nombre"), o, r, v.motivo()});
            json(res, 200, Map.of("ok", true, "mensaje", "Autorizado. Ya puede capturar los insumos de esta remisión."));
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Validación de remisión", e);
            json(res, 500, Map.of("error", "No se pudo guardar la autorización. ¿Ya se aplicó despliegue/autoriza_remision.sql?"));
        }
    }

    private static void json(HttpServletResponse res, int estado, Object cuerpo) throws IOException {
        res.setStatus(estado);
        res.setContentType("application/json;charset=UTF-8");
        res.setHeader("Cache-Control", "no-store");
        res.getWriter().write(GSON.toJson(cuerpo));
    }
}
