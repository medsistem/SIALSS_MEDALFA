/*
 * Document   : TransferenciaServlet
 * Created on : 07/12/2026
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package mx.medalfa.sialss.inventario;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import mx.medalfa.sialss.cargas.CargaArchivo;
import mx.medalfa.sialss.config.BaseDatos;
import mx.medalfa.sialss.config.ErrorBase;
import mx.medalfa.sialss.dao.LoginDao;
import mx.medalfa.sialss.menu.MenuSialss;

/**
 * Transferencia entre Proyectos (hh/transferenciaProyectos.jsp). GET {@code accion=claves|ubicaciones|ubicacion&texto=}
 * (autocompletar), {@code accion=lotes&claves=0104,0202}, {@code accion=proyectos}. POST
 * {@code accion=revisar|confirmar&token=&movimientos=[{"id":1,"cantidad":5,"proyecto":9,"destino":"","motivo":"…"}]};
 * confirmar pide además {@code contrasena} del usuario de la sesión (3 intentos; al tercero la página caduca). Solo
 * quien tiene la opción en su menú.
 */
@WebServlet("/TransferenciaProyectos")
public class TransferenciaServlet extends HttpServlet {

    public static final String PAGINA = "hh/transferenciaProyectos.jsp";
    private static final Logger LOG = Logger.getLogger(TransferenciaServlet.class.getName());
    private static final String TOKEN = "sialss.transferencia.token";
    private static final String INTENTOS = "sialss.transferencia.intentos";
    private static final int INTENTOS_MAXIMOS = 3;
    private static final Gson GSON = new Gson();

    public static String token(HttpSession s) {
        Object t = s.getAttribute(TOKEN);
        if (t == null) {
            t = java.util.UUID.randomUUID().toString();
            s.setAttribute(TOKEN, t);
        }
        return (String) t;
    }

    public static boolean autorizado(HttpSession s) {
        CargaArchivo.Usuario u = CargaArchivo.Usuario.de(s);
        return u != null && MenuSialss.tieneOpcion(u.acceso(), u.perfil(), u.idUsuario(), PAGINA);
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException {
        HttpSession s = req.getSession(false);
        if (!autorizado(s)) {
            json(res, 403, Map.of("error", "Su sesión terminó o no tiene Transferencia entre Proyectos en su menú."));
            return;
        }
        String usuario = CargaArchivo.Usuario.de(s).usuario();
        String texto = req.getParameter("texto") == null ? "" : req.getParameter("texto").trim();
        if (texto.length() > 60) {
            json(res, 400, Map.of("error", "El texto es muy largo."));
            return;
        }
        try (Connection c = BaseDatos.GENERAL.conexion()) {
            switch (String.valueOf(req.getParameter("accion"))) {
                case "claves" -> json(res, 200, RedistribucionVarios.buscarClaves(c, texto));
                case "ubicaciones" -> json(res, 200, RedistribucionVarios.buscarUbicaciones(c, texto));
                case "ubicacion" -> {
                    Map<String, Object> u = RedistribucionVarios.ubicacion(c, texto);
                    if (u == null) {
                        json(res, 404, Map.of("error", "La ubicación \"" + texto + "\" no existe."));
                    } else {
                        json(res, 200, u);
                    }
                }
                case "proyectos" -> {
                    List<Map<String, Object>> r = new ArrayList<>();
                    TransferenciaProyectos.proyectos(c).forEach((id, nombre) -> r.add(Map.of("id", id, "nombre", nombre)));
                    json(res, 200, r);
                }
                case "lotes" -> {
                    List<String> claves = RedistribucionServlet.claves(req.getParameter("claves"));
                    if (claves.size() > 50) {
                        json(res, 400, Map.of("error", "Elija hasta 50 claves a la vez."));
                        return;
                    }
                    json(res, 200, Map.of("lotes", RedistribucionVarios.lotesDeClaves(c, claves, usuario)));
                }
                default -> json(res, 400, Map.of("error", "Acción no válida."));
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Transferencia entre proyectos: consulta", e);
            json(res, 500, Map.of("error", "No se pudo consultar la base de datos."));
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
        req.setCharacterEncoding("UTF-8");
        HttpSession s = req.getSession(false);
        if (!autorizado(s)) {
            json(res, 403, Map.of("error", "Su sesión terminó o no tiene Transferencia entre Proyectos en su menú."));
            return;
        }
        String t = req.getParameter("token");
        if (t == null || !MessageDigest.isEqual(token(s).getBytes(StandardCharsets.UTF_8), t.getBytes(StandardCharsets.UTF_8))) {
            json(res, 403, Map.of("error", "La página caducó. Recárguela e intente de nuevo (la lista se conserva)."));
            return;
        }
        String accion = String.valueOf(req.getParameter("accion"));
        if (!accion.equals("revisar") && !accion.equals("confirmar")) {
            json(res, 400, Map.of("error", "Acción no válida."));
            return;
        }
        List<TransferenciaProyectos.Movimiento> movimientos;
        try {
            movimientos = movimientos(req.getParameter("movimientos"));
        } catch (RuntimeException e) {
            json(res, 400, Map.of("error", "La lista de movimientos no es válida. Recargue la página."));
            return;
        }
        CargaArchivo.Usuario u = CargaArchivo.Usuario.de(s);
        try (Connection c = BaseDatos.GENERAL.conexion()) {
            TransferenciaProyectos.Revision r = TransferenciaProyectos.revisar(c, movimientos, null, "Movimiento", u.usuario(), false);
            if (accion.equals("revisar")) {
                json(res, 200, Map.of("valida", r.valida(), "errores", r.errores()));
                return;
            }
            if (!r.valida()) {
                json(res, 422, Map.of("error", "No se guardó ninguna transferencia: corrija los marcados.", "errores", r.errores()));
                return;
            }
            String contrasena = req.getParameter("contrasena");
            if (contrasena == null || contrasena.isEmpty()) {
                json(res, 401, Map.of("error", "Escriba su contraseña para autorizar la transferencia.", "pideContrasena", true));
                return;
            }
            if (!new LoginDao(c, u.acceso()).contrasenaCorrecta(u.idUsuario(), contrasena)) {
                int n = (s.getAttribute(INTENTOS) instanceof Integer i ? i : 0) + 1;
                if (n >= INTENTOS_MAXIMOS) {
                    s.removeAttribute(INTENTOS);
                    s.removeAttribute(TOKEN);
                    LOG.warning(() -> "Transferencia entre proyectos: contraseña incorrecta " + n + " veces de " + u.usuario());
                    json(res, 403, Map.of("error", "Contraseña incorrecta " + n + " veces: no se guardó nada y la página caducó. "
                            + "Recárguela para intentar de nuevo (la lista se conserva).", "caducada", true));
                } else {
                    s.setAttribute(INTENTOS, n);
                    int quedan = INTENTOS_MAXIMOS - n;
                    json(res, 403, Map.of("error", "Contraseña incorrecta. Le " + (quedan == 1 ? "queda 1 intento." : "quedan " + quedan + " intentos."),
                            "pideContrasena", true));
                }
                return;
            }
            s.removeAttribute(INTENTOS);
            String mensaje = TransferenciaProyectos.aplicar(c, movimientos, null, "Movimiento", u.usuario());
            LOG.info(() -> "Transferencia entre proyectos por " + u.usuario() + ": " + mensaje);
            json(res, 200, Map.of("mensaje", mensaje));
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Transferencia entre proyectos: confirmar", e);
            json(res, 500, Map.of("error", ErrorBase.mensaje(e)));
        }
    }

    static List<TransferenciaProyectos.Movimiento> movimientos(String json) {
        JsonArray a = JsonParser.parseString(json == null ? "[]" : json).getAsJsonArray();
        List<TransferenciaProyectos.Movimiento> r = new ArrayList<>();
        for (JsonElement e : a) {
            JsonObject o = e.getAsJsonObject();
            r.add(new TransferenciaProyectos.Movimiento(o.get("id").getAsInt(), o.get("cantidad").getAsInt(),
                    o.get("proyecto").getAsInt(), texto(o, "destino"), texto(o, "motivo")));
        }
        return r;
    }

    private static String texto(JsonObject o, String campo) {
        return o.has(campo) && !o.get(campo).isJsonNull() ? o.get(campo).getAsString() : "";
    }

    private static void json(HttpServletResponse res, int estado, Object cuerpo) throws IOException {
        res.setStatus(estado);
        res.setContentType("application/json;charset=UTF-8");
        res.setHeader("Cache-Control", "no-store");
        res.getWriter().write(GSON.toJson(cuerpo instanceof Map<?, ?> m ? new LinkedHashMap<>(m) : cuerpo));
    }
}
