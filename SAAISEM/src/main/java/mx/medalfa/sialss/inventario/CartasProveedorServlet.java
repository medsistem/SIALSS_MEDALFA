/*
 * Document   : CartasProveedorServlet
 * Created on : 02/12/2026
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package mx.medalfa.sialss.inventario;

import com.google.gson.Gson;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.Part;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import mx.medalfa.sialss.config.BaseDatos;
import mx.medalfa.sialss.config.Entorno;
import mx.medalfa.sialss.dao.Consultas;
import mx.medalfa.sialss.dao.Fila;
import mx.medalfa.sialss.menu.MenuSialss;
import mx.medalfa.sialss.seguridad.PoliticaSesion;

/**
 * Cartas del proveedor de las entradas (jspf/cartasProveedor.jspf en captura.jsp y hh/compraAuto3.jsp): carta de vicios
 * ocultos y carta canje, opcionales, ligadas al ingreso por OC + remisión + proveedor (la canje también por clave y lote).
 * El PDF escaneado se guarda en {@code CARTAS_DIR} (por omisión {@code C:/Proyecto sialss}) en
 * {@code cartas_vicios_ocultos/} o {@code cartas_canje/}; en tb_carta_proveedor queda la ruta relativa.
 * <ul>
 * <li>GET {@code accion=listar&orden=&remision=&proveedor=} · {@code accion=descargar&id=}</li>
 * <li>POST multipart {@code accion=guardar} (campos de la carta + {@code archivo} PDF opcional, máx. 10 MB) ·
 * {@code accion=eliminar&id=} (la marca inactiva; el PDF se conserva). Todos con {@code token}.</li>
 * </ul>
 * Solo quien tiene en su menú la Entrada manual o la Entrada automática.
 */
@WebServlet("/CartasProveedor")
@MultipartConfig(maxFileSize = 10 * 1024 * 1024, maxRequestSize = 11 * 1024 * 1024)
public class CartasProveedorServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(CartasProveedorServlet.class.getName());
    private static final Gson GSON = new Gson();
    private static final String TOKEN = "sialss.cartas.token";
    static final String[] PAGINAS = {"captura.jsp", "hh/compraAuto3.jsp"};
    static final Map<String, String> CARPETAS = Map.of("VICIOS_OCULTOS", "cartas_vicios_ocultos", "CANJE", "cartas_canje",
            "REMISION", "remisiones", "FACTURA", "facturas");
    /** Documento del ingreso (remisión o factura en PDF): obligatorio para Ingresar OC en la Entrada automática. */
    static final java.util.Set<String> DOCUMENTOS = java.util.Set.of("REMISION", "FACTURA");
    static final Map<String, String> NOMBRES = Map.of("VICIOS_OCULTOS", "Carta de vicios ocultos", "CANJE", "Carta canje",
            "REMISION", "Remisión", "FACTURA", "Factura");

    /**
     * Remisiones capturadas (tb_compratemp, sin ingresar) de la orden de compra con su proveedor y, si ya lo tienen, el
     * documento (remisión o factura en PDF) que las respalda. Cada mapa: remision, proveedor, idDocumento, tipo, folio.
     */
    public static List<Map<String, Object>> remisionesDeOrden(Connection c, String orden) throws SQLException {
        List<Map<String, Object>> l = new ArrayList<>();
        for (Fila f : Consultas.lista(c, "SELECT t.F_FolRemi, t.F_Provee, (SELECT MAX(d.F_IdCarta) FROM tb_carta_proveedor d "
                + "WHERE d.F_Activa = 1 AND d.F_Tipo IN ('REMISION','FACTURA') AND d.F_Archivo IS NOT NULL AND d.F_OrdCom = t.F_OrdCom "
                + "AND d.F_FolRemi = t.F_FolRemi AND d.F_Provee = t.F_Provee) FROM tb_compratemp t WHERE t.F_OrdCom = ? AND t.F_Estado = '1' "
                + "GROUP BY t.F_FolRemi, t.F_Provee ORDER BY t.F_FolRemi", orden)) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("remision", f.get(1));
            m.put("proveedor", f.get(2));
            String id = f.get(3);
            m.put("idDocumento", id == null || id.isEmpty() ? null : Integer.valueOf(id));
            if (m.get("idDocumento") != null) {
                List<Fila> d = Consultas.lista(c, "SELECT F_Tipo, IFNULL(F_Folio,''), IFNULL(F_NombreOriginal,'') FROM tb_carta_proveedor WHERE F_IdCarta = ?", m.get("idDocumento"));
                m.put("tipo", d.get(0).get(1));
                m.put("folio", d.get(0).get(2));
                m.put("archivo", d.get(0).get(3));
            }
            l.add(m);
        }
        return l;
    }

    /** Remisiones de la orden que aún no tienen su remisión o factura en PDF (vacío = ya se puede ingresar la OC). */
    public static List<String> remisionesSinDocumento(Connection c, String orden) throws SQLException {
        List<String> faltan = new ArrayList<>();
        for (Map<String, Object> m : remisionesDeOrden(c, orden)) {
            if (m.get("idDocumento") == null) {
                faltan.add(String.valueOf(m.get("remision")));
            }
        }
        return faltan;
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

    static boolean autorizado(HttpSession s) {
        if (s == null || PoliticaSesion.acceso(s) == null) {
            return false;
        }
        for (String p : PAGINAS) {
            if (MenuSialss.tieneOpcion(PoliticaSesion.acceso(s), PoliticaSesion.perfil(s), MenuSialss.idUsuario(s.getAttribute("IdUsu")), p)) {
                return true;
            }
        }
        return false;
    }

    static Path raiz() {
        return Paths.get(Entorno.get("CARTAS_DIR", "C:/Proyecto sialss")).toAbsolutePath().normalize();
    }

    /** Parte segura para un nombre de archivo: letras, números, guion y guion bajo. */
    static String seguro(String t) {
        String s = t == null ? "" : t.trim().replaceAll("[^A-Za-z0-9_-]+", "_").replaceAll("_+", "_");
        s = s.replaceAll("^_|_$", "");
        return s.isEmpty() ? "SN" : (s.length() > 40 ? s.substring(0, 40) : s);
    }

    static String texto(HttpServletRequest r, String n, int max) {
        String v = r.getParameter(n);
        if (v == null) {
            return null;
        }
        v = v.trim();
        return v.isEmpty() ? null : (v.length() > max ? v.substring(0, max) : v);
    }

    static LocalDate fecha(HttpServletRequest r, String n) {
        String v = texto(r, n, 10);
        try {
            return v == null ? null : LocalDate.parse(v);
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("La fecha " + v + " no es válida.");
        }
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException {
        HttpSession s = req.getSession(false);
        if (!autorizado(s)) {
            json(res, 403, Map.of("error", "No tiene permiso para las cartas de la entrada."));
            return;
        }
        try (Connection c = BaseDatos.GENERAL.conexion()) {
            switch (String.valueOf(req.getParameter("accion"))) {
                case "listar" -> {
                    List<Map<String, Object>> l = new ArrayList<>();
                    for (Fila f : Consultas.lista(c, "SELECT F_IdCarta, F_Tipo, IFNULL(F_ClaPro,''), IFNULL(F_Lote,''), "
                            + "IFNULL(DATE_FORMAT(F_FecCad,'%d/%m/%Y'),''), IFNULL(F_Folio,''), IFNULL(DATE_FORMAT(F_FecEmision,'%d/%m/%Y'),''), "
                            + "IFNULL(DATE_FORMAT(F_VigenciaHasta,'%d/%m/%Y'),''), IFNULL(F_PlazoDias,''), F_SinCosto, IFNULL(F_Firmante,''), "
                            + "IFNULL(F_Observaciones,''), F_Archivo IS NOT NULL, IFNULL(F_NombreOriginal,''), F_Usuario, "
                            + "DATE_FORMAT(F_FecAlta,'%d/%m/%Y %H:%i') FROM tb_carta_proveedor WHERE F_Activa = 1 AND F_OrdCom = ? "
                            + "AND F_FolRemi = ? AND F_Provee = ? ORDER BY F_Tipo, F_IdCarta",
                            texto(req, "orden", 40), texto(req, "remision", 40), texto(req, "proveedor", 20))) {
                        Map<String, Object> m = new LinkedHashMap<>();
                        m.put("id", f.entero(1));
                        m.put("tipo", f.get(2));
                        m.put("clave", f.get(3));
                        m.put("lote", f.get(4));
                        m.put("caducidad", f.get(5));
                        m.put("folio", f.get(6));
                        m.put("emision", f.get(7));
                        m.put("vigencia", f.get(8));
                        m.put("plazoDias", f.get(9));
                        m.put("sinCosto", "1".equals(f.get(10)));
                        m.put("firmante", f.get(11));
                        m.put("observaciones", f.get(12));
                        m.put("conArchivo", "1".equals(f.get(13)));
                        m.put("archivo", f.get(14));
                        m.put("usuario", f.get(15));
                        m.put("alta", f.get(16));
                        l.add(m);
                    }
                    json(res, 200, Map.of("cartas", l));
                }
                case "documentos" -> json(res, 200, Map.of("remisiones", remisionesDeOrden(c, texto(req, "orden", 40))));
                case "descargar" -> descargar(c, req, res);
                default -> json(res, 400, Map.of("error", "Acción no válida."));
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Cartas del proveedor", e);
            json(res, 500, Map.of("error", "No se pudo consultar. ¿Ya se aplicó despliegue/cartas_proveedor.sql?"));
        }
    }

    private void descargar(Connection c, HttpServletRequest req, HttpServletResponse res) throws SQLException, IOException {
        int id;
        try {
            id = Integer.parseInt(String.valueOf(req.getParameter("id")));
        } catch (NumberFormatException e) {
            res.sendError(400);
            return;
        }
        List<Fila> f = Consultas.lista(c, "SELECT F_Archivo, F_NombreOriginal FROM tb_carta_proveedor WHERE F_IdCarta = ? AND F_Archivo IS NOT NULL", id);
        if (f.isEmpty()) {
            res.sendError(404, "La carta no tiene archivo.");
            return;
        }
        Path raiz = raiz();
        Path archivo = raiz.resolve(f.get(0).get(1)).normalize();
        if (!archivo.startsWith(raiz) || !Files.isRegularFile(archivo)) {
            res.sendError(404, "No se encontró el archivo de la carta.");
            return;
        }
        String nombre = archivo.getFileName().toString();
        res.setContentType("application/pdf");
        res.setHeader("Content-Disposition", "inline; filename=\"" + nombre + "\"");
        res.setHeader("Cache-Control", "no-store");
        res.setContentLengthLong(Files.size(archivo));
        Files.copy(archivo, res.getOutputStream());
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException, ServletException {
        req.setCharacterEncoding("UTF-8");
        HttpSession s = req.getSession(false);
        if (!autorizado(s)) {
            json(res, 403, Map.of("error", "No tiene permiso para las cartas de la entrada."));
            return;
        }
        String tk = req.getParameter("token");
        if (tk == null || !MessageDigest.isEqual(token(s).getBytes(StandardCharsets.UTF_8), tk.getBytes(StandardCharsets.UTF_8))) {
            json(res, 403, Map.of("error", "La página caducó. Recárguela e intente de nuevo."));
            return;
        }
        String usuario = String.valueOf(s.getAttribute("nombre"));
        try (Connection c = BaseDatos.GENERAL.conexion()) {
            if ("eliminar".equals(req.getParameter("accion"))) {
                int n;
                try (PreparedStatement ps = c.prepareStatement("UPDATE tb_carta_proveedor SET F_Activa = 0 WHERE F_IdCarta = ?")) {
                    ps.setInt(1, Integer.parseInt(String.valueOf(req.getParameter("id"))));
                    n = ps.executeUpdate();
                } catch (NumberFormatException e) {
                    n = 0;
                }
                LOG.log(Level.INFO, "Cartas del proveedor: {0} eliminó la carta {1}", new Object[]{usuario, req.getParameter("id")});
                json(res, n == 1 ? 200 : 404, n == 1 ? Map.of("ok", true) : Map.of("error", "La carta ya no existe."));
                return;
            }
            if (!"guardar".equals(req.getParameter("accion"))) {
                json(res, 400, Map.of("error", "Acción no válida."));
                return;
            }
            guardar(c, req, res, usuario);
        } catch (IllegalArgumentException e) {
            json(res, 400, Map.of("error", e.getMessage()));
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Cartas del proveedor", e);
            json(res, 500, Map.of("error", "No se pudo guardar la carta. ¿Ya se aplicó despliegue/cartas_proveedor.sql?"));
        }
    }

    private void guardar(Connection c, HttpServletRequest req, HttpServletResponse res, String usuario)
            throws SQLException, IOException, ServletException {
        String tipo = String.valueOf(req.getParameter("tipo"));
        if (!CARPETAS.containsKey(tipo)) {
            throw new IllegalArgumentException("Tipo de carta no válido.");
        }
        String orden = texto(req, "orden", 40), remision = texto(req, "remision", 40), proveedor = texto(req, "proveedor", 20);
        if (orden == null || remision == null || proveedor == null) {
            throw new IllegalArgumentException("Primero capture la orden de compra, la remisión y el proveedor de la entrada.");
        }
        boolean documento = DOCUMENTOS.contains(tipo);
        String clave = texto(req, "clave", 30), lote = texto(req, "lote", 60);
        if ("CANJE".equals(tipo) && clave == null) {
            throw new IllegalArgumentException("La carta canje necesita la clave del insumo.");
        }
        LocalDate emision = fecha(req, "emision"), vigencia = fecha(req, "vigencia"), caducidad = fecha(req, "caducidad");
        if (emision != null && emision.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("La fecha de emisión no puede ser futura.");
        }
        if (vigencia != null && emision != null && vigencia.isBefore(emision)) {
            throw new IllegalArgumentException("La vigencia debe ser posterior a la fecha de emisión.");
        }
        Integer plazo = null;
        if (texto(req, "plazoDias", 4) != null) {
            try {
                plazo = Integer.valueOf(texto(req, "plazoDias", 4));
            } catch (NumberFormatException e) {
                plazo = -1;
            }
            if (plazo < 1 || plazo > 365) {
                throw new IllegalArgumentException("El plazo de canje debe ser de 1 a 365 días hábiles.");
            }
        }
        Part parte = req.getPart("archivo");
        if (documento && (parte == null || parte.getSize() == 0)) {
            throw new IllegalArgumentException("Adjunte el PDF escaneado de la " + NOMBRES.get(tipo).toLowerCase() + ".");
        }
        String relativa = null, original = null;
        if (parte != null && parte.getSize() > 0) {
            original = Paths.get(String.valueOf(parte.getSubmittedFileName())).getFileName().toString();
            if (original.length() > 200) {
                original = original.substring(0, 200);
            }
            byte[] cabeza = new byte[5];
            try (InputStream in = parte.getInputStream()) {
                if (in.readNBytes(cabeza, 0, 5) < 5 || !"%PDF-".equals(new String(cabeza, StandardCharsets.US_ASCII))) {
                    throw new IllegalArgumentException("El archivo debe ser un PDF escaneado.");
                }
            }
            String nombre = seguro(orden) + "_" + seguro(remision) + ("CANJE".equals(tipo) ? "_" + seguro(clave) + (lote == null ? "" : "_" + seguro(lote)) : "")
                    + "_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss")) + ".pdf";
            Path raiz = raiz();
            Path carpeta = raiz.resolve(CARPETAS.get(tipo));
            Path destino = carpeta.resolve(nombre).normalize();
            if (!destino.startsWith(raiz)) {
                throw new IllegalArgumentException("Nombre de archivo no válido.");
            }
            Files.createDirectories(carpeta);
            try (InputStream in = parte.getInputStream()) {
                Files.copy(in, destino, StandardCopyOption.REPLACE_EXISTING);
            }
            relativa = CARPETAS.get(tipo) + "/" + nombre;
        }
        int id;
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO tb_carta_proveedor (F_Tipo, F_OrdCom, F_FolRemi, F_Provee, "
                + "F_ClaPro, F_Lote, F_FecCad, F_Folio, F_FecEmision, F_VigenciaHasta, F_PlazoDias, F_SinCosto, F_Firmante, "
                + "F_Observaciones, F_Archivo, F_NombreOriginal, F_Usuario) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                Statement.RETURN_GENERATED_KEYS)) {
            Consultas.asignar(ps, tipo, orden, remision, proveedor, "CANJE".equals(tipo) ? clave : null,
                    "CANJE".equals(tipo) ? lote : null, "CANJE".equals(tipo) && caducidad != null ? java.sql.Date.valueOf(caducidad) : null,
                    texto(req, "folio", 60), emision == null ? null : java.sql.Date.valueOf(emision),
                    "VICIOS_OCULTOS".equals(tipo) && vigencia != null ? java.sql.Date.valueOf(vigencia) : null,
                    "CANJE".equals(tipo) ? plazo : null, "0".equals(req.getParameter("sinCosto")) ? 0 : 1,
                    texto(req, "firmante", 150), texto(req, "observaciones", 500), relativa, original, usuario);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                id = rs.getInt(1);
            }
        } catch (SQLException e) {
            if (relativa != null) {  // sin registro, el PDF no debe quedar huérfano en CARTAS_DIR
                Files.deleteIfExists(raiz().resolve(relativa).normalize());
            }
            throw e;
        }
        LOG.log(Level.INFO, "Cartas del proveedor: {0} guardó la carta {1} ({2}) de la OC {3}, remisión {4}; archivo {5}",
                new Object[]{usuario, id, tipo, orden, remision, relativa});
        json(res, 200, Map.of("ok", true, "id", id, "mensaje", NOMBRES.get(tipo) + (documento ? " cargada." : " guardada"
                + (relativa == null ? " (sin archivo)." : " con su archivo."))));
    }

    private static void json(HttpServletResponse res, int estado, Object cuerpo) throws IOException {
        res.setStatus(estado);
        res.setContentType("application/json;charset=UTF-8");
        res.setHeader("Cache-Control", "no-store");
        res.getWriter().write(GSON.toJson(cuerpo));
    }
}
