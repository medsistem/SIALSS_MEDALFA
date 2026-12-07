/*
 * Document   : CitasServlet
 * Created on : 02/12/2026
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package mx.medalfa.sialss.citas;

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
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import mx.medalfa.sialss.citas.CitasDao.CitaException;
import mx.medalfa.sialss.citas.CitasDao.CruceException;
import mx.medalfa.sialss.config.BaseDatos;
import mx.medalfa.sialss.inventario.SesionAlmacen;
import mx.medalfa.sialss.menu.MenuSialss;
import mx.medalfa.sialss.seguridad.PoliticaSesion;

/**
 * Agenda de citas de entrega de proveedores (CitasEntrega.jsp), en JSON.
 * GET  accion=inicio | oc (oc, vehiculo, minutos, excluir) | mes (anio, mes) | dia (fecha) | inhabiles (anio)
 * POST accion=guardar (id, oc, fecha, hora, vehiculo, minutos, piezas, obs, aceptaCruce) | cancelar (id, motivo)
 *      | inhabil (fecha, descripcion) | quitarInhabil (fecha)
 * Pide sesión de Almacén y la opción del menú; el POST pasa además por la revisión de origen de SesionFilter.
 */
@WebServlet("/CitasEntrega")
public class CitasServlet extends HttpServlet {

    static final String PAGINA = "CitasEntrega.jsp";
    private static final Logger LOG = Logger.getLogger(CitasServlet.class.getName());
    private static final Gson GSON = new Gson();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException {
        atender(req, res, false);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
        req.setCharacterEncoding("UTF-8");
        atender(req, res, true);
    }

    private void atender(HttpServletRequest req, HttpServletResponse res, boolean escribe) throws IOException {
        HttpSession sesion = req.getSession(false);
        SesionAlmacen s = SesionAlmacen.de(sesion);
        if (s == null) {
            json(res, 401, Map.of("error", "Su sesión terminó o no es de Almacén. Vuelva a iniciar sesión."));
            return;
        }
        if (!MenuSialss.tieneOpcion(s.acceso(), PoliticaSesion.perfil(sesion), s.idUsuario(), PAGINA)) {
            json(res, 403, Map.of("error", "Su usuario no tiene la Agenda de citas en su menú."));
            return;
        }
        String accion = String.valueOf(req.getParameter("accion"));
        LocalDate hoy = LocalDate.now();
        LocalTime ahora = LocalTime.now();
        try (Connection c = BaseDatos.GENERAL.conexion()) {
            CitasDao dao = new CitasDao(c);
            Object r;
            if (!escribe) {
                r = switch (accion) {
                    case "inicio" -> Map.of("vehiculos", dao.vehiculos().stream().map(v -> CitasDao.mapa("id", v.id(), "nombre",
                            v.nombre(), "minutos", v.minutos(), "piezasMax", v.piezasMax())).toList(), "ordenes", dao.ordenes(),
                            "hoy", hoy.toString(), "inicio", ReglasCita.INICIO.toString(), "fin", ReglasCita.FIN.toString(),
                            "paso", ReglasCita.PASO);
                    case "ordenes" -> Map.of("ordenes", dao.ordenes());
                    case "oc" -> dao.detalle(texto(req, "oc", 50), entero(req, "vehiculo"), entero(req, "minutos"),
                            entero(req, "excluir"), hoy, ahora);
                    case "mes" -> dao.mes(rango(entero(req, "anio"), 2000, 2100, "Año"), rango(entero(req, "mes"), 1, 12, "Mes"));
                    case "dia" -> Map.of("citas", dao.citas("WHERE ce.F_Fecha = ? ORDER BY ce.F_Status, ce.F_HoraIni", fecha(req, "fecha")));
                    case "inhabiles" -> Map.of("dias", dao.listaInhabiles(rango(entero(req, "anio"), 2000, 2100, "Año")));
                    default -> throw new CitaException("Acción no válida.");
                };
            } else {
                r = switch (accion) {
                    case "guardar" -> dao.guardar(entero(req, "id"), texto(req, "oc", 50), fecha(req, "fecha"), hora(req, "hora"),
                            obligatorio(entero(req, "vehiculo"), "Elija el tipo de vehículo."), entero(req, "minutos"),
                            entero(req, "piezas") == null ? 0 : entero(req, "piezas"), req.getParameter("obs"),
                            "1".equals(req.getParameter("aceptaCruce")), s.idUsuario(), hoy, ahora);
                    case "cancelar" -> {
                        dao.cancelar(obligatorio(entero(req, "id"), "Falta la cita."), req.getParameter("motivo"), s.idUsuario());
                        yield Map.of("texto", "La cita se canceló.");
                    }
                    case "inhabil" -> {
                        LocalDate d = fecha(req, "fecha");
                        dao.agregarInhabil(d, req.getParameter("descripcion"), s.idUsuario());
                        yield Map.of("texto", "El " + CitasDao.fecha(d) + " quedó como día inhábil.");
                    }
                    case "quitarInhabil" -> {
                        LocalDate d = fecha(req, "fecha");
                        yield Map.of("texto", dao.quitarInhabil(d) ? "El " + CitasDao.fecha(d) + " vuelve a ser día hábil."
                                : "Ese día no estaba en la lista de inhábiles.");
                    }
                    default -> throw new CitaException("Acción no válida.");
                };
            }
            json(res, 200, r);
        } catch (CruceException e) {
            json(res, 409, Map.of("error", e.getMessage(), "cruces", e.cruces));
        } catch (CitaException e) {
            json(res, 400, Map.of("error", e.getMessage()));
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Agenda de citas: " + accion, e);
            String m = e.getMessage() != null && e.getMessage().contains("tb_cita_")
                    ? "Faltan las tablas de la agenda: ejecute despliegue/citas_entrega.sql."
                    : "No se pudo consultar la base de datos.";
            json(res, 500, Map.of("error", m));
        }
    }

    // ---------------------------------------------------------------- lectura de parámetros

    private static String texto(HttpServletRequest req, String nombre, int largo) throws CitaException {
        String v = req.getParameter(nombre);
        if (v == null || v.isBlank()) {
            throw new CitaException("Elija la orden de compra.");
        }
        v = v.trim();
        if (v.length() > largo) {
            throw new CitaException("Orden de compra no válida.");
        }
        return v;
    }

    static Integer entero(HttpServletRequest req, String nombre) throws CitaException {
        String v = req.getParameter(nombre);
        if (v == null || v.isBlank()) {
            return null;
        }
        if (!v.trim().matches("\\d{1,9}")) {
            throw new CitaException("Valor no válido en " + nombre + ".");
        }
        return Integer.valueOf(v.trim());
    }

    private static int obligatorio(Integer v, String mensaje) throws CitaException {
        if (v == null) {
            throw new CitaException(mensaje);
        }
        return v;
    }

    private static int rango(Integer v, int min, int max, String nombre) throws CitaException {
        if (v == null || v < min || v > max) {
            throw new CitaException(nombre + " no válido.");
        }
        return v;
    }

    private static LocalDate fecha(HttpServletRequest req, String nombre) throws CitaException {
        try {
            return LocalDate.parse(String.valueOf(req.getParameter(nombre)).trim());
        } catch (DateTimeParseException e) {
            throw new CitaException("Elija una fecha válida.");
        }
    }

    private static LocalTime hora(HttpServletRequest req, String nombre) throws CitaException {
        String v = req.getParameter(nombre);
        if (v == null || !v.trim().matches("\\d{2}:\\d{2}")) {
            throw new CitaException("Elija la hora de la cita.");
        }
        try {
            return LocalTime.parse(v.trim());
        } catch (DateTimeParseException e) {
            throw new CitaException("Elija la hora de la cita.");
        }
    }

    private static void json(HttpServletResponse res, int estado, Object cuerpo) throws IOException {
        res.setStatus(estado);
        res.setContentType("application/json;charset=UTF-8");
        res.setHeader("Cache-Control", "no-store");
        res.getWriter().write(GSON.toJson(cuerpo));
    }
}
