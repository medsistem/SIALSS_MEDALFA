/*
 * Document   : InventarioServlet
 * Created on : 08/12/2026
 * Author     : sistemas_cedis
 * Updated on : 08/12/2026
 */
package mx.medalfa.sialss.inventario.fisico;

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
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import mx.medalfa.sialss.config.BaseDatos;
import mx.medalfa.sialss.config.ErrorBase;
import mx.medalfa.sialss.config.PermisosUsuario;
import mx.medalfa.sialss.dao.LoginDao;
import mx.medalfa.sialss.inventario.TransferenciaProyectos;
import mx.medalfa.sialss.menu.MenuSialss;
import mx.medalfa.sialss.seguridad.Acceso;
import mx.medalfa.sialss.seguridad.PoliticaSesion;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

/**
 * Inventario físico y cíclico (/InventarioFisico). Cada acción pide la opción del menú de su pantalla:
 * <ul>
 *   <li>Planeación (InventarioPlaneacion.jsp): GET abc, usuarios, proyectos; POST previsualizar, crear, asignar, cancelar.</li>
 *   <li>Captura de Conteo (InventarioConteo.jsp): GET porContar, pendientes, ubicacion, lote; POST contar.</li>
 *   <li>Revisión y Ajuste (InventarioRevision.jsp): GET detalle, excel; POST reconteo, ajustar (permiso
 *       INV_AUTORIZA_AJUSTE, motivo y contraseña, 3 intentos).</li>
 *   <li>Reporte de Exactitud (InventarioExactitud.jsp): GET exactitud, detalle, excel.</li>
 * </ul>
 * GET inventarios sirve a todas. Los POST llevan el token de la sesión.
 */
@WebServlet("/InventarioFisico")
public class InventarioServlet extends HttpServlet {

    public static final String PLANEACION = "InventarioPlaneacion.jsp";
    public static final String CONTEO = "InventarioConteo.jsp";
    public static final String REVISION = "InventarioRevision.jsp";
    public static final String EXACTITUD = "InventarioExactitud.jsp";

    private static final Logger LOG = Logger.getLogger(InventarioServlet.class.getName());
    private static final String TOKEN = "sialss.inventarioFisico.token";
    private static final String INTENTOS = "sialss.inventarioFisico.intentos";
    private static final int INTENTOS_MAXIMOS = 3;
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

    public static boolean autorizado(HttpSession s, String pagina) {
        return s != null && PoliticaSesion.acceso(s) == Acceso.ALMACEN && s.getAttribute(PoliticaSesion.USUARIO) != null
                && MenuSialss.tieneOpcion(PoliticaSesion.acceso(s), PoliticaSesion.perfil(s), MenuSialss.idUsuario(s.getAttribute("IdUsu")), pagina);
    }

    /** ¿El usuario de la sesión puede autorizar ajustes? (tb_permiso_usuario). */
    public static boolean autorizaAjustes(HttpSession s) {
        return s != null && s.getAttribute(PoliticaSesion.USUARIO) != null
                && PermisosUsuario.tiene(String.valueOf(s.getAttribute(PoliticaSesion.USUARIO)), PermisosUsuario.INV_AUTORIZA_AJUSTE);
    }

    private static String usuario(HttpSession s) {
        return String.valueOf(s.getAttribute(PoliticaSesion.USUARIO));
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException {
        HttpSession s = req.getSession(false);
        String accion = String.valueOf(req.getParameter("accion"));
        String pagina = switch (accion) {
            case "abc", "usuarios", "proyectos" -> PLANEACION;
            case "porContar", "pendientes", "ubicacion", "lote" -> CONTEO;
            case "detalle", "excel" -> autorizado(s, REVISION) ? REVISION : EXACTITUD;
            case "exactitud" -> EXACTITUD;
            case "inventarios" -> primera(s);
            default -> null;
        };
        if (pagina == null) {
            json(res, 400, Map.of("error", "Acción no válida."));
            return;
        }
        if (!autorizado(s, pagina)) {
            json(res, 403, Map.of("error", "Su sesión terminó o no tiene esta opción del inventario en su menú."));
            return;
        }
        String usuario = usuario(s);
        try (Connection c = BaseDatos.GENERAL.conexion()) {
            switch (accion) {
                case "inventarios" -> {
                    String e = req.getParameter("estatus");
                    json(res, 200, InventarioFisico.inventarios(c, e == null || e.isBlank() ? null : e));
                }
                case "abc" -> json(res, 200, InventarioFisico.abc(c, entero(req.getParameter("proyecto")), LocalDate.now()));
                case "usuarios" -> json(res, 200, InventarioFisico.usuarios(c));
                case "proyectos" -> {
                    List<Map<String, Object>> r = new ArrayList<>();
                    TransferenciaProyectos.proyectos(c).forEach((id, nombre) -> r.add(Map.of("id", id, "nombre", nombre)));
                    json(res, 200, r);
                }
                case "porContar" -> json(res, 200, InventarioFisico.porContar(c, usuario));
                case "pendientes" -> json(res, 200, InventarioFisico.pendientes(c, id(req), usuario));
                case "ubicacion" -> {
                    Map<String, Object> u = InventarioFisico.ubicacionPorContar(c, id(req), texto(req), usuario);
                    json(res, u.containsKey("error") ? 422 : 200, u);
                }
                case "lote" -> json(res, 200, InventarioFisico.buscarLote(c, texto(req)));
                case "detalle" -> {
                    Map<String, Object> d = InventarioFisico.detalle(c, id(req));
                    if (d == null) {
                        json(res, 404, Map.of("error", "El inventario no existe."));
                    } else {
                        d.put("autorizaAjustes", autorizaAjustes(s) && autorizado(s, REVISION));
                        json(res, 200, d);
                    }
                }
                case "excel" -> excel(c, id(req), res);
                case "exactitud" -> {
                    LocalDate hasta = fecha(req.getParameter("hasta"), LocalDate.now());
                    LocalDate desde = fecha(req.getParameter("desde"), hasta.minusMonths(3));
                    json(res, 200, InventarioFisico.exactitud(c, desde, hasta));
                }
                default -> json(res, 400, Map.of("error", "Acción no válida."));
            }
        } catch (IllegalArgumentException e) {
            json(res, 400, Map.of("error", e.getMessage()));
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Inventario físico: consulta " + accion, e);
            json(res, 500, Map.of("error", ErrorBase.mensaje(e)));
        }
    }

    private static String primera(HttpSession s) {
        for (String p : List.of(PLANEACION, REVISION, EXACTITUD, CONTEO)) {
            if (autorizado(s, p)) {
                return p;
            }
        }
        return PLANEACION;
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
        req.setCharacterEncoding("UTF-8");
        HttpSession s = req.getSession(false);
        String accion = String.valueOf(req.getParameter("accion"));
        String pagina = switch (accion) {
            case "previsualizar", "crear", "asignar", "cancelar" -> PLANEACION;
            case "contar" -> CONTEO;
            case "reconteo", "ajustar" -> REVISION;
            default -> null;
        };
        if (pagina == null) {
            json(res, 400, Map.of("error", "Acción no válida."));
            return;
        }
        if (!autorizado(s, pagina)) {
            json(res, 403, Map.of("error", "Su sesión terminó o no tiene esta opción del inventario en su menú."));
            return;
        }
        String t = req.getParameter("token");
        if (t == null || !MessageDigest.isEqual(token(s).getBytes(StandardCharsets.UTF_8), t.getBytes(StandardCharsets.UTF_8))) {
            json(res, 403, Map.of("error", "La página caducó. Recárguela e intente de nuevo."));
            return;
        }
        String usuario = usuario(s);
        try (Connection c = BaseDatos.GENERAL.conexion()) {
            switch (accion) {
                case "previsualizar", "crear" -> {
                    InventarioFisico.Plan p = plan(req);
                    String no = ReglasInventario.motivoPlan(p.criterio(), p.filtro(), p.descripcion(), p.tolerancia(), p.azar(),
                            p.fecha(), LocalDate.now());
                    if (no != null) {
                        json(res, 422, Map.of("error", no));
                        return;
                    }
                    if (accion.equals("previsualizar")) {
                        InventarioFisico.Vista v = InventarioFisico.previsualizar(c, p);
                        Map<String, Object> r = new LinkedHashMap<>();
                        r.put("ubicaciones", v.ubicaciones().size());
                        r.put("muestra", v.ubicaciones().subList(0, Math.min(40, v.ubicaciones().size())));
                        r.put("enOtroInventario", v.enOtroInventario().size());
                        r.put("lotes", v.lotes());
                        r.put("piezas", v.piezas());
                        r.put("maximo", ReglasInventario.MAX_UBICACIONES);
                        json(res, 200, r);
                    } else {
                        int id = InventarioFisico.crear(c, p, usuario);
                        LOG.info(() -> "Inventario físico " + id + " creado por " + usuario + " (" + p.criterio() + ")");
                        json(res, 200, Map.of("id", id, "mensaje", "Se creó el inventario " + id
                                + " y se congeló la existencia de sus ubicaciones. Ya se puede contar en Captura de Conteo."));
                    }
                }
                case "asignar" -> {
                    int n = InventarioFisico.asignar(c, id(req), req.getParameter("contador"), req.getParameter("prefijo"));
                    String quien = req.getParameter("contador");
                    boolean nadie = quien == null || quien.isBlank();
                    json(res, 200, Map.of("mensaje", n == 1
                            ? "1 ubicación pendiente " + (nadie ? "queda para cualquier contador." : "asignada a " + quien.trim() + ".")
                            : n + " ubicaciones pendientes " + (nadie ? "quedan para cualquier contador." : "asignadas a " + quien.trim() + ".")));
                }
                case "cancelar" -> {
                    String no = ReglasInventario.motivoTexto(req.getParameter("motivo"));
                    if (no != null) {
                        json(res, 422, Map.of("error", no));
                        return;
                    }
                    InventarioFisico.cancelar(c, id(req), usuario, req.getParameter("motivo"));
                    json(res, 200, Map.of("mensaje", "Inventario cancelado. No se ajustó nada y sus ubicaciones quedan libres."));
                }
                case "contar" -> {
                    List<InventarioFisico.Conteo> conteos = conteos(req.getParameter("conteos"));
                    String ubicacion = req.getParameter("ubicacion");
                    if (ubicacion == null || ubicacion.isBlank()) {
                        json(res, 400, Map.of("error", "Falta la ubicación."));
                        return;
                    }
                    String m = InventarioFisico.contar(c, id(req), ubicacion.trim(), conteos, usuario);
                    LOG.info(() -> "Inventario físico " + req.getParameter("id") + ": " + usuario + " " + m);
                    json(res, 200, Map.of("mensaje", m));
                }
                case "reconteo" -> {
                    List<String> ubis = new ArrayList<>();
                    for (JsonElement e : JsonParser.parseString(String.valueOf(req.getParameter("ubicaciones"))).getAsJsonArray()) {
                        ubis.add(e.getAsString());
                    }
                    int n = InventarioFisico.reconteo(c, id(req), ubis);
                    json(res, 200, Map.of("mensaje", n + (n == 1 ? " ubicación vuelve" : " ubicaciones vuelven")
                            + " a primer conteo con la existencia de este momento."));
                }
                case "ajustar" -> ajustar(c, s, req, res, usuario);
                default -> json(res, 400, Map.of("error", "Acción no válida."));
            }
        } catch (IllegalArgumentException | IllegalStateException e) {
            json(res, 400, Map.of("error", e.getMessage() == null ? "Datos no válidos." : e.getMessage()));
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Inventario físico: " + accion, e);
            json(res, 500, Map.of("error", ErrorBase.mensaje(e)));
        }
    }

    private static void ajustar(Connection c, HttpSession s, HttpServletRequest req, HttpServletResponse res, String usuario)
            throws SQLException, IOException {
        if (!autorizaAjustes(s)) {
            json(res, 403, Map.of("error", "No tiene el permiso para autorizar ajustes de inventario (INV_AUTORIZA_AJUSTE)."));
            return;
        }
        String motivo = req.getParameter("motivo");
        String no = ReglasInventario.motivoTexto(motivo);
        if (no != null) {
            json(res, 422, Map.of("error", no, "pideContrasena", true));
            return;
        }
        String contrasena = req.getParameter("contrasena");
        if (contrasena == null || contrasena.isEmpty()) {
            json(res, 401, Map.of("error", "Escriba su contraseña o PIN para autorizar el ajuste.", "pideContrasena", true));
            return;
        }
        if (!(s.getAttribute(PoliticaSesion.ID_USUARIO) instanceof Integer idUsuario)) {
            json(res, 403, Map.of("error", "Su sesión terminó. Vuelva a entrar."));
            return;
        }
        if (!contrasenaOPin(new LoginDao(c, PoliticaSesion.acceso(s)), idUsuario, contrasena)) {
            int n = (s.getAttribute(INTENTOS) instanceof Integer i ? i : 0) + 1;
            if (n >= INTENTOS_MAXIMOS) {
                s.removeAttribute(INTENTOS);
                s.removeAttribute(TOKEN);
                LOG.warning(() -> "Inventario físico: contraseña incorrecta " + n + " veces de " + usuario);
                json(res, 403, Map.of("error", "Contraseña o PIN incorrecto " + n + " veces: no se ajustó nada y la página caducó. Recárguela.",
                        "caducada", true));
            } else {
                s.setAttribute(INTENTOS, n);
                int quedan = INTENTOS_MAXIMOS - n;
                json(res, 403, Map.of("error", "Contraseña o PIN incorrecto. Le " + (quedan == 1 ? "queda 1 intento." : "quedan " + quedan + " intentos."),
                        "pideContrasena", true));
            }
            return;
        }
        s.removeAttribute(INTENTOS);
        String m = InventarioFisico.ajustar(c, id(req), usuario, motivo);
        LOG.info(() -> "Inventario físico ajustado por " + usuario + ": " + m);
        json(res, 200, Map.of("mensaje", m));
    }

    /**
     * Contraseña o PIN de inicio de sesión, como al desbloquear la pantalla (SesionServlet). Sin las columnas del PIN
     * (falta pin_usuarios.sql) solo vale la contraseña.
     */
    private static boolean contrasenaOPin(LoginDao dao, int idUsuario, String texto) throws SQLException {
        if (dao.contrasenaCorrecta(idUsuario, texto)) {
            return true;
        }
        try {
            return dao.pinCorrecto(idUsuario, texto);
        } catch (SQLException e) {
            return false;
        }
    }

    static InventarioFisico.Plan plan(HttpServletRequest req) {
        String criterio = String.valueOf(req.getParameter("criterio"));
        List<String> filtro = ReglasInventario.separar(req.getParameter("filtro"));
        return new InventarioFisico.Plan(criterio, filtro, entero(req.getParameter("proyecto")),
                req.getParameter("descripcion") == null ? "" : req.getParameter("descripcion").trim(),
                fecha(req.getParameter("fecha"), null), numero(req.getParameter("tolerancia"), 0),
                numero(req.getParameter("azar"), 0), "1".equals(req.getParameter("soloVencidas")));
    }

    static List<InventarioFisico.Conteo> conteos(String json) {
        List<InventarioFisico.Conteo> r = new ArrayList<>();
        JsonArray a;
        try {
            a = JsonParser.parseString(json == null ? "[]" : json).getAsJsonArray();
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("La lista de lotes contados no es válida. Recargue la página.");
        }
        if (a.size() > 2000) {
            throw new IllegalArgumentException("Son demasiados lotes para una ubicación (máximo 2,000).");
        }
        for (JsonElement e : a) {
            JsonObject o = e.getAsJsonObject();
            r.add(new InventarioFisico.Conteo(o.get("folio").getAsInt(), o.get("cantidad").getAsInt()));
        }
        return r;
    }

    private static int id(HttpServletRequest req) {
        Integer n = entero(req.getParameter("id"));
        if (n == null) {
            throw new IllegalArgumentException("Elija un inventario.");
        }
        return n;
    }

    private static String texto(HttpServletRequest req) {
        String t = req.getParameter("texto") == null ? "" : req.getParameter("texto").trim();
        if (t.length() > 60) {
            throw new IllegalArgumentException("El texto es muy largo.");
        }
        return t;
    }

    private static Integer entero(String v) {
        return v == null || !v.trim().matches("\\d{1,9}") ? null : Integer.valueOf(v.trim());
    }

    private static int numero(String v, int porDefecto) {
        Integer n = entero(v);
        return n == null ? porDefecto : n;
    }

    private static LocalDate fecha(String v, LocalDate porDefecto) {
        if (v == null || v.isBlank()) {
            return porDefecto;
        }
        try {
            return LocalDate.parse(v.trim());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("La fecha " + v + " no es válida.");
        }
    }

    /** Excel con todos los renglones del inventario (sistema, conteos, final, diferencia e importe). */
    @SuppressWarnings("unchecked")
    private static void excel(Connection c, int id, HttpServletResponse res) throws SQLException, IOException {
        Map<String, Object> d = InventarioFisico.detalle(c, id);
        if (d == null) {
            json(res, 404, Map.of("error", "El inventario no existe."));
            return;
        }
        try (XSSFWorkbook wb = new XSSFWorkbook()) {
            Sheet h = wb.createSheet("Inventario " + id);
            CellStyle titulo = wb.createCellStyle();
            Font negrita = wb.createFont();
            negrita.setBold(true);
            titulo.setFont(negrita);
            Map<String, Object> inv = (Map<String, Object>) d.get("inventario");
            Row r0 = h.createRow(0);
            r0.createCell(0).setCellValue("Inventario " + id + " · " + inv.get("descripcion") + " · " + inv.get("estatus"));
            r0.getCell(0).setCellStyle(titulo);
            String[] cab = {"Ubicación", "Clave", "Descripción", "Lote", "Caducidad", "Folio", "Proyecto", "Sistema", "Conteo 1",
                "Contador 1", "Conteo 2", "Contador 2", "Final", "Diferencia", "Importe", "Encontrado", "Ajuste aplicado"};
            Row r1 = h.createRow(2);
            for (int i = 0; i < cab.length; i++) {
                r1.createCell(i).setCellValue(cab[i]);
                r1.getCell(i).setCellStyle(titulo);
            }
            int fila = 3;
            for (Map<String, Object> m : (List<Map<String, Object>>) d.get("renglones")) {
                Row r = h.createRow(fila++);
                r.createCell(0).setCellValue(String.valueOf(m.get("ubicacion")));
                r.createCell(1).setCellValue(String.valueOf(m.get("clave")));
                r.createCell(2).setCellValue(String.valueOf(m.get("descripcion")));
                r.createCell(3).setCellValue(String.valueOf(m.get("lote")));
                r.createCell(4).setCellValue(String.valueOf(m.get("caducidad")));
                r.createCell(5).setCellValue((Integer) m.get("folio"));
                r.createCell(6).setCellValue(String.valueOf(m.get("proyecto")));
                r.createCell(7).setCellValue((Integer) m.get("sistema"));
                numero(r, 8, m.get("conteo1"));
                r.createCell(9).setCellValue(String.valueOf(m.get("contador1")));
                numero(r, 10, m.get("conteo2"));
                r.createCell(11).setCellValue(String.valueOf(m.get("contador2")));
                numero(r, 12, m.get("final"));
                numero(r, 13, m.get("diferencia"));
                r.createCell(14).setCellValue(((Number) m.get("importe")).doubleValue());
                r.createCell(15).setCellValue(Boolean.TRUE.equals(m.get("encontrado")) ? "Sí" : "");
                numero(r, 16, m.get("ajuste"));
            }
            for (int i = 0; i < cab.length; i++) {
                h.setColumnWidth(i, i == 2 ? 12000 : 3800);
            }
            res.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            res.setHeader("Content-Disposition", "attachment; filename=\"inventario_" + id + ".xlsx\"");
            res.setHeader("Cache-Control", "no-store");
            wb.write(res.getOutputStream());
        }
    }

    private static void numero(Row r, int col, Object v) {
        if (v instanceof Number n) {
            r.createCell(col).setCellValue(n.doubleValue());
        } else {
            r.createCell(col).setCellValue("");
        }
    }

    private static void json(HttpServletResponse res, int estado, Object cuerpo) throws IOException {
        res.setStatus(estado);
        res.setContentType("application/json;charset=UTF-8");
        res.setHeader("Cache-Control", "no-store");
        res.getWriter().write(GSON.toJson(cuerpo instanceof Map<?, ?> m ? new LinkedHashMap<>(m) : cuerpo));
    }
}
