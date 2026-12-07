/*
 * Document   : RedistribucionServlet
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
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import mx.medalfa.sialss.cargas.CargaArchivo;
import mx.medalfa.sialss.config.BaseDatos;
import mx.medalfa.sialss.config.ErrorBase;
import mx.medalfa.sialss.menu.MenuSialss;

/**
 * Redistribución HH › Por clave de insumo (hh/leerInsRedistClave.jsp): varios lotes de varias claves a la vez.
 * GET {@code accion=claves&texto=} (autocompletar clave) | {@code accion=ubicaciones&texto=} (autocompletar ubicación
 * nueva) | {@code accion=lotes&claves=0104,0202} (lotes con existencia) | {@code accion=porUbicar}.
 * POST {@code accion=revisar|confirmar&token=&movimientos=[{"id":1,"cantidad":5,"destino":"A1"}]}: revisar no escribe;
 * confirmar guarda todo en una transacción (si uno no pasa, no se guarda ninguno). Solo quien tiene Redistribución HH
 * en su menú. Si un movimiento va a merma, destrucción, cuarentena o resguardo, lleva {@code "motivo"} (queda en la
 * observación del kardex) y confirmar pide {@code contrasena} del usuario de la sesión (3 intentos; al tercero la página
 * caduca y hay que recargarla). GET {@code accion=ubicacion&texto=} dice si la ubicación pide motivo.
 */
@WebServlet("/RedistribucionVarios")
public class RedistribucionServlet extends HttpServlet {

    /** Opción del menú que da permiso. */
    public static final String PAGINA = "hh/insumoNuevoRedist.jsp";
    private static final Logger LOG = Logger.getLogger(RedistribucionServlet.class.getName());
    private static final String TOKEN = "sialss.redistribucion.token";
    private static final String INTENTOS = "sialss.redistribucion.intentos";
    private static final int INTENTOS_MAXIMOS = 3;
    private static final Gson GSON = new Gson();
    private static final int MAXIMO_CLAVES = 50;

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
            json(res, 403, Map.of("error", "Su sesión terminó o no tiene Redistribución HH en su menú."));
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
                case "lotes" -> {
                    List<String> claves = claves(req.getParameter("claves"));
                    if (claves.size() > MAXIMO_CLAVES) {
                        json(res, 400, Map.of("error", "Elija hasta " + MAXIMO_CLAVES + " claves a la vez."));
                        return;
                    }
                    json(res, 200, Map.of("lotes", RedistribucionVarios.lotesDeClaves(c, claves, usuario)));
                }
                case "porUbicar" -> json(res, 200, Map.of("lotes", RedistribucionVarios.lotesPorUbicar(c, usuario)));
                default -> json(res, 400, Map.of("error", "Acción no válida."));
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Redistribución: consulta", e);
            json(res, 500, Map.of("error", "No se pudo consultar la base de datos."));
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
        req.setCharacterEncoding("UTF-8");
        HttpSession s = req.getSession(false);
        if (!autorizado(s)) {
            json(res, 403, Map.of("error", "Su sesión terminó o no tiene Redistribución HH en su menú."));
            return;
        }
        if (!igual(token(s), req.getParameter("token"))) {
            json(res, 403, Map.of("error", "La página caducó. Recárguela e intente de nuevo."));
            return;
        }
        String accion = String.valueOf(req.getParameter("accion"));
        if (!accion.equals("revisar") && !accion.equals("confirmar")) {
            json(res, 400, Map.of("error", "Acción no válida."));
            return;
        }
        List<RedistribucionVarios.Movimiento> movimientos;
        try {
            movimientos = movimientos(req.getParameter("movimientos"));
        } catch (RuntimeException e) {
            json(res, 400, Map.of("error", "La lista de movimientos no es válida. Recargue la página."));
            return;
        }
        String usuario = CargaArchivo.Usuario.de(s).usuario();
        try (Connection c = BaseDatos.GENERAL.conexion()) {
            if (accion.equals("revisar")) {
                RedistribucionVarios.Revision r = RedistribucionVarios.revisar(c, movimientos, null, "Movimiento", usuario, null, false);
                json(res, 200, Map.of("valida", r.valida(), "errores", r.errores(), "pideContrasena", r.pideContrasena()));
                return;
            }
            RedistribucionVarios.Revision r = RedistribucionVarios.revisar(c, movimientos, null, "Movimiento", usuario, null, false);
            if (!r.valida()) {
                json(res, 422, Map.of("error", "No se guardó ningún movimiento: corrija los marcados.", "errores", r.errores()));
                return;
            }
            if (r.pideContrasena() && !contrasenaValida(req, res, s, c)) {
                return;
            }
            String mensaje = RedistribucionVarios.aplicar(c, movimientos, null, "Movimiento", usuario, null);
            LOG.info(() -> "Redistribución de varios lotes por " + usuario + ": " + mensaje);
            json(res, 200, Map.of("mensaje", mensaje));
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Redistribución: confirmar", e);
            json(res, 500, Map.of("error", ErrorBase.mensaje(e)));
        }
    }

    /**
     * Movimientos a merma, destrucción, cuarentena o resguardo: la contraseña del usuario de la sesión. Si no es,
     * responde el error (y al tercer intento quita el token: la página caduca) y regresa false.
     */
    private static boolean contrasenaValida(HttpServletRequest req, HttpServletResponse res, HttpSession s, Connection c)
            throws IOException, SQLException {
        String contrasena = req.getParameter("contrasena");
        if (contrasena == null || contrasena.isEmpty()) {
            json(res, 401, Map.of("error", "Hay movimientos a merma, destrucción, cuarentena o resguardo: escriba su contraseña para confirmar.",
                    "pideContrasena", true));
            return false;
        }
        CargaArchivo.Usuario u = CargaArchivo.Usuario.de(s);
        if (new mx.medalfa.sialss.dao.LoginDao(c, u.acceso()).contrasenaCorrecta(u.idUsuario(), contrasena)) {
            s.removeAttribute(INTENTOS);
            return true;
        }
        int n = (s.getAttribute(INTENTOS) instanceof Integer i ? i : 0) + 1;
        if (n >= INTENTOS_MAXIMOS) {
            s.removeAttribute(INTENTOS);
            s.removeAttribute(TOKEN);
            LOG.warning(() -> "Redistribución: contraseña incorrecta " + n + " veces de " + u.usuario());
            json(res, 403, Map.of("error", "Contraseña incorrecta " + n + " veces: no se guardó nada y la página caducó. "
                    + "Recárguela para intentar de nuevo (la lista se conserva).", "caducada", true));
        } else {
            s.setAttribute(INTENTOS, n);
            int quedan = INTENTOS_MAXIMOS - n;
            json(res, 403, Map.of("error", "Contraseña incorrecta. Le " + (quedan == 1 ? "queda 1 intento." : "quedan " + quedan + " intentos."),
                    "pideContrasena", true));
        }
        return false;
    }

    /** "0104, 0202,0104" → [0104, 0202] (sin vacíos ni repetidos). */
    static List<String> claves(String texto) {
        LinkedHashSet<String> r = new LinkedHashSet<>();
        if (texto != null) {
            for (String t : texto.split(",")) {
                if (!t.isBlank() && t.trim().length() <= 30) {
                    r.add(t.trim());
                }
            }
        }
        return new ArrayList<>(r);
    }

    static List<RedistribucionVarios.Movimiento> movimientos(String json) {
        JsonArray a = JsonParser.parseString(json == null ? "[]" : json).getAsJsonArray();
        List<RedistribucionVarios.Movimiento> r = new ArrayList<>();
        for (JsonElement e : a) {
            JsonObject o = e.getAsJsonObject();
            r.add(new RedistribucionVarios.Movimiento(o.get("id").getAsInt(), o.get("cantidad").getAsInt(),
                    texto(o, "destino"), texto(o, "motivo")));
        }
        return r;
    }

    private static String texto(JsonObject o, String campo) {
        return o.has(campo) && !o.get(campo).isJsonNull() ? o.get(campo).getAsString() : "";
    }

    private static boolean igual(String a, String b) {
        return b != null && MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }

    private static void json(HttpServletResponse res, int estado, Object cuerpo) throws IOException {
        res.setStatus(estado);
        res.setContentType("application/json;charset=UTF-8");
        res.setHeader("Cache-Control", "no-store");
        res.getWriter().write(GSON.toJson(cuerpo instanceof Map<?, ?> m ? new LinkedHashMap<>(m) : cuerpo));
    }
}
