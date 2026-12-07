/*
 * Document   : EstadoLoteServlet
 * Created on : 01/12/2026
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
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.nio.charset.StandardCharsets;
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
import mx.medalfa.sialss.dao.Consultas;
import mx.medalfa.sialss.dao.Fila;
import mx.medalfa.sialss.menu.MenuSialss;
import mx.medalfa.sialss.seguridad.PoliticaSesion;

/**
 * Estado de lote (EstadoLote.jsp): cambia tb_lote.F_IdEstatus de un lote ya ingresado.
 * GET {@code accion=catalogo} (estados de medicamento y de equipo) | {@code accion=buscar&texto=} (clave, lote o folio;
 * máx. 200 renglones). POST {@code accion=cambiar&id=&estatus=&token=}. Solo quien tiene la opción en su menú.
 * Un lote es de equipo si su clave y lote están en tb_equipo; solo admite los estados de su tipo.
 */
@WebServlet("/EstadoLote")
public class EstadoLoteServlet extends HttpServlet {

    public static final String PAGINA = "EstadoLote.jsp";
    private static final Logger LOG = Logger.getLogger(EstadoLoteServlet.class.getName());
    private static final String TOKEN = "sialss.estadolote.token";
    private static final Gson GSON = new Gson();

    static final String BUSCAR = "SELECT l.F_IdLote, l.F_ClaPro, m.F_DesPro, l.F_ClaLot, DATE_FORMAT(l.F_FecCad, '%d/%m/%Y'), "
            + "l.F_FolLot, l.F_Ubica, l.F_ExiLot, IFNULL(p.F_DesProy, ''), l.F_IdEstatus, IFNULL(e.F_Estatus, ''), "
            + "EXISTS (SELECT 1 FROM tb_equipo q JOIN tb_lote a ON a.F_IdLote = q.F_IdLoteAlta "
            + "        WHERE a.F_ClaPro = l.F_ClaPro AND a.F_ClaLot = l.F_ClaLot) AS equipo "
            + "FROM tb_lote l JOIN tb_medica m ON m.F_ClaPro = l.F_ClaPro "
            + "LEFT JOIN tb_proyectos p ON p.F_Id = l.F_Proyecto LEFT JOIN tb_estatus_lote e ON e.F_IdEstatus = l.F_IdEstatus "
            + "WHERE (l.F_ClaPro = ? OR l.F_ClaLot LIKE ? OR l.F_FolLot = ?) AND l.F_ClaLot <> 'X' "
            + "ORDER BY l.F_ExiLot > 0 DESC, l.F_ClaPro, l.F_ClaLot, l.F_Ubica LIMIT 200";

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
            json(res, 403, Map.of("error", "No tiene permiso para cambiar el estado de los lotes."));
            return;
        }
        try (Connection c = BaseDatos.GENERAL.conexion()) {
            switch (String.valueOf(req.getParameter("accion"))) {
                case "catalogo" -> json(res, 200, Map.of(
                        "medicamento", EstatusLote.lista(c, EstatusLote.MEDICAMENTO),
                        "equipo", EstatusLote.lista(c, EstatusLote.EQUIPO)));
                case "buscar" -> {
                    String texto = req.getParameter("texto") == null ? "" : req.getParameter("texto").trim();
                    if (texto.length() < 2 || texto.length() > 60) {
                        json(res, 400, Map.of("error", "Escriba de 2 a 60 caracteres: clave, lote o folio."));
                        return;
                    }
                    int folio;
                    try {
                        folio = Integer.parseInt(texto);
                    } catch (NumberFormatException e) {
                        folio = -999999;
                    }
                    List<Map<String, Object>> l = new ArrayList<>();
                    for (Fila f : Consultas.lista(c, BUSCAR, texto, texto.replace("%", "") + "%", folio)) {
                        Map<String, Object> m = new LinkedHashMap<>();
                        m.put("id", f.get(1));
                        m.put("clave", f.get(2));
                        m.put("descripcion", f.get(3));
                        m.put("lote", f.get(4));
                        m.put("caducidad", f.get(5));
                        m.put("folio", f.get(6));
                        m.put("ubicacion", f.get(7));
                        m.put("existencia", f.get(8));
                        m.put("proyecto", f.get(9));
                        m.put("estatus", f.get(10));
                        m.put("estatusNombre", f.get(11));
                        m.put("equipo", "1".equals(f.get(12)));
                        l.add(m);
                    }
                    json(res, 200, Map.of("lotes", l));
                }
                default -> json(res, 400, Map.of("error", "Acción no válida."));
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Estado de lote", e);
            json(res, 500, Map.of("error", "No se pudo consultar la base de datos. ¿Ya se aplicó despliegue/estatus_lote.sql?"));
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
        req.setCharacterEncoding("UTF-8");
        HttpSession s = req.getSession(false);
        if (!autorizado(s)) {
            json(res, 403, Map.of("error", "No tiene permiso para cambiar el estado de los lotes."));
            return;
        }
        if (!igual(token(s), req.getParameter("token"))) {
            json(res, 403, Map.of("error", "La página caducó. Recárguela e intente de nuevo."));
            return;
        }
        if (!"cambiar".equals(req.getParameter("accion"))) {
            json(res, 400, Map.of("error", "Acción no válida."));
            return;
        }
        int id;
        try {
            id = Integer.parseInt(String.valueOf(req.getParameter("id")));
        } catch (NumberFormatException e) {
            json(res, 400, Map.of("error", "Lote no válido."));
            return;
        }
        try (Connection c = BaseDatos.GENERAL.conexion()) {
            List<Fila> lote = Consultas.lista(c, "SELECT l.F_ClaPro, l.F_ClaLot, l.F_FolLot, EXISTS (SELECT 1 FROM tb_equipo q "
                    + "JOIN tb_lote a ON a.F_IdLote = q.F_IdLoteAlta WHERE a.F_ClaPro = l.F_ClaPro AND a.F_ClaLot = l.F_ClaLot) "
                    + "FROM tb_lote l WHERE l.F_IdLote = ?", id);
            if (lote.isEmpty()) {
                json(res, 404, Map.of("error", "El lote ya no existe."));
                return;
            }
            String tipo = "1".equals(lote.get(0).get(4)) ? EstatusLote.EQUIPO : EstatusLote.MEDICAMENTO;
            String valor = req.getParameter("estatus");
            Integer estatus = valor == null || valor.isBlank() ? null : EstatusLote.elegido(c, valor, tipo);
            if (estatus == null) {
                json(res, 400, Map.of("error", "Ese estado no aplica a un lote de " + (EstatusLote.EQUIPO.equals(tipo) ? "equipo." : "medicamento.")));
                return;
            }
            try (PreparedStatement ps = c.prepareStatement("UPDATE tb_lote SET F_IdEstatus = ? WHERE F_IdLote = ?")) {
                ps.setInt(1, estatus);
                ps.setInt(2, id);
                ps.executeUpdate();
            }
            LOG.log(Level.INFO, "Estado de lote: {0} cambió el lote {1} (clave {2}, folio {3}) al estado {4}",
                    new Object[]{s.getAttribute("nombre"), id, lote.get(0).get(1), lote.get(0).get(3), estatus});
            String nombre = Consultas.lista(c, "SELECT F_Estatus FROM tb_estatus_lote WHERE F_IdEstatus = ?", estatus).get(0).get(1);
            json(res, 200, Map.of("ok", true, "estatus", estatus, "estatusNombre", nombre));
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Estado de lote", e);
            json(res, 500, Map.of("error", "No se pudo guardar el estado."));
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
