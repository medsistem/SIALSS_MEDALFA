/*
 * Document   : TableroServlet
 * Created on : 24/11/2026
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package mx.medalfa.sialss.tablero;

import com.google.gson.Gson;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import mx.medalfa.sialss.config.BaseDatos;
import mx.medalfa.sialss.dao.Consultas;
import mx.medalfa.sialss.inventario.SesionAlmacen;
import mx.medalfa.sialss.menu.MenuSialss;
import mx.medalfa.sialss.seguridad.PoliticaSesion;

/**
 * Datos de los tableros (Dashboard) de entradas y salidas del almacén, en JSON. Solo lectura.
 * GET /TableroAlmacen?tipo=entradas|salidas&desde=aaaa-mm-dd&hasta=aaaa-mm-dd&proyecto=id
 * GET /TableroAlmacen?accion=proyectos
 * Pide sesión de Almacén y que el usuario tenga en su menú la opción del tablero.
 */
@WebServlet("/TableroAlmacen")
public class TableroServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(TableroServlet.class.getName());
    private static final Gson GSON = new Gson();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException {
        HttpSession sesion = req.getSession(false);
        SesionAlmacen s = SesionAlmacen.de(sesion);
        if (s == null) {
            json(res, 401, Map.of("error", "Su sesión terminó o no es de Almacén. Vuelva a iniciar sesión."));
            return;
        }
        String perfil = PoliticaSesion.perfil(sesion);
        boolean proyectos = "proyectos".equals(req.getParameter("accion"));
        TableroDao.Tipo tipo = TableroDao.Tipo.de(req.getParameter("tipo"));
        if (!proyectos && tipo == null) {
            json(res, 400, Map.of("error", "Indique si el tablero es de entradas o de salidas."));
            return;
        }
        boolean permitido = proyectos
                ? MenuSialss.tieneOpcion(s.acceso(), perfil, s.idUsuario(), TableroDao.Tipo.ENTRADAS.pagina)
                  || MenuSialss.tieneOpcion(s.acceso(), perfil, s.idUsuario(), TableroDao.Tipo.SALIDAS.pagina)
                : MenuSialss.tieneOpcion(s.acceso(), perfil, s.idUsuario(), tipo.pagina);
        if (!permitido) {
            json(res, 403, Map.of("error", "Su usuario no tiene este tablero en su menú."));
            return;
        }
        Rango rango = null;
        Integer proyecto = null;
        if (!proyectos) {
            try {
                rango = Rango.de(req.getParameter("desde"), req.getParameter("hasta"), LocalDate.now());
                String p = req.getParameter("proyecto");
                if (p != null && !p.isBlank()) {
                    if (!p.matches("\\d{1,9}")) {
                        throw new IllegalArgumentException("Proyecto no válido.");
                    }
                    proyecto = Integer.valueOf(p);
                }
            } catch (IllegalArgumentException e) {
                json(res, 400, Map.of("error", e.getMessage()));
                return;
            }
        }
        try (Connection c = BaseDatos.GENERAL.conexion()) {
            if (proyectos) {
                List<Map<String, Object>> l = Consultas.lista(c, "SELECT F_Id AS id, F_DesProy AS nombre FROM tb_proyectos ORDER BY F_DesProy")
                        .stream().map(f -> Map.<String, Object>of("id", f.get("id"), "nombre", f.get("nombre"))).toList();
                json(res, 200, Map.of("proyectos", l));
            } else {
                json(res, 200, new TableroDao(c).datos(tipo, rango, proyecto));
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Tablero de almacén", e);
            json(res, 500, Map.of("error", "No se pudo consultar la base de datos."));
        }
    }

    private static void json(HttpServletResponse res, int estado, Object cuerpo) throws IOException {
        res.setStatus(estado);
        res.setContentType("application/json;charset=UTF-8");
        res.setHeader("Cache-Control", "no-store");
        res.getWriter().write(GSON.toJson(cuerpo));
    }
}
