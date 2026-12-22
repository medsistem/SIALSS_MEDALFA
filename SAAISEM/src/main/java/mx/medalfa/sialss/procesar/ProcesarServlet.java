/*
 * Document   : ProcesarServlet
 * Created on : 21/12/2026
 * Author     : sistemas_cedis
 * Updated on : 21/12/2026
 */
package mx.medalfa.sialss.procesar;

import com.google.gson.Gson;
import jakarta.activation.DataHandler;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeBodyPart;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;
import jakarta.mail.util.ByteArrayDataSource;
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
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import mx.medalfa.sialss.config.BaseDatos;
import mx.medalfa.sialss.config.CuentaCorreo;
import mx.medalfa.sialss.config.ErrorBase;
import mx.medalfa.sialss.menu.MenuSialss;
import mx.medalfa.sialss.seguridad.PoliticaSesion;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

/**
 * Menú PROCESAR: {@code /ProcesarFarmacia} (pantalla procesarFarmacia.jsp) y {@code /GenerarConcentrado}
 * (generarConcentrado.jsp). Solo para quien tiene la opción en su menú (Menús por perfil y usuario). Los cambios van
 * por POST con el token {@code X-SIALSS-Token}.
 * <ul>
 * <li>/ProcesarFarmacia GET accion=lista | unidades | excel; POST accion=procesar.</li>
 * <li>/GenerarConcentrado GET accion=fechas | detalle | excel | pdf; POST accion=enviar.</li>
 * </ul>
 */
@WebServlet({"/ProcesarFarmacia", "/GenerarConcentrado"})
public class ProcesarServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(ProcesarServlet.class.getName());
    private static final String TOKEN = "sialss.procesar.token";
    private static final Gson GSON = new Gson();
    public static final String PAGINA_FARMACIA = "procesarFarmacia.jsp";
    public static final String PAGINA_CONCENTRADO = "generarConcentrado.jsp";
    private static final String XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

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

    static boolean tokenValido(HttpSession s, String recibido) {
        return recibido != null && MessageDigest.isEqual(token(s).getBytes(StandardCharsets.UTF_8),
                recibido.getBytes(StandardCharsets.UTF_8));
    }

    /** Tiene la opción en su menú (perfil + permisos por usuario). */
    public static boolean permitido(HttpSession s, String pagina) {
        return s != null && s.getAttribute("nombre") != null && PoliticaSesion.acceso(s) != null
                && MenuSialss.tieneOpcion(PoliticaSesion.acceso(s), PoliticaSesion.perfil(s),
                        MenuSialss.idUsuario(s.getAttribute("IdUsu")), pagina);
    }

    private static String pagina(HttpServletRequest req) {
        return "/GenerarConcentrado".equals(req.getServletPath()) ? PAGINA_CONCENTRADO : PAGINA_FARMACIA;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException {
        HttpSession s = req.getSession(false);
        if (s == null || s.getAttribute("nombre") == null) {
            json(res, 401, Map.of("error", "Su sesión terminó. Vuelva a entrar."));
            return;
        }
        String pagina = pagina(req);
        if (!permitido(s, pagina)) {
            json(res, 403, Map.of("error", "Su usuario no tiene esta opción en su menú."));
            return;
        }
        String accion = req.getParameter("accion") == null ? "" : req.getParameter("accion");
        try (Connection c = BaseDatos.GENERAL.conexion()) {
            if (PAGINA_FARMACIA.equals(pagina)) {
                getFarmacia(req, res, c, accion);
            } else {
                getConcentrado(req, res, c, accion, (String) s.getAttribute("nombre"));
            }
        } catch (IllegalArgumentException e) {
            json(res, 400, Map.of("error", e.getMessage()));
        } catch (SQLException e) {
            json(res, 500, Map.of("error", ErrorBase.mensaje(e)));
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Procesar " + accion, e);
            json(res, 500, Map.of("error", "No se pudo completar la consulta. Intente de nuevo."));
        }
    }

    private void getFarmacia(HttpServletRequest req, HttpServletResponse res, Connection c, String accion)
            throws SQLException, IOException {
        switch (accion) {
            case "unidades" -> json(res, 200, Map.of("unidades", ProcesarFarmacia.unidades(c)));
            case "lista" -> {
                LocalDate e1 = ProcesarFarmacia.fecha(req.getParameter("entrega1"), "fecha de entrega inicial");
                LocalDate e2 = ProcesarFarmacia.fecha(req.getParameter("entrega2"), "fecha de entrega final");
                LocalDate c1 = ProcesarFarmacia.fecha(req.getParameter("carga1"), "fecha de carga inicial");
                LocalDate c2 = ProcesarFarmacia.fecha(req.getParameter("carga2"), "fecha de carga final");
                ProcesarFarmacia.rango(e1, e2, "entrega");
                ProcesarFarmacia.rango(c1, c2, "carga");
                ProcesarFarmacia.Filtros f = new ProcesarFarmacia.Filtros(ProcesarFarmacia.unidad(req.getParameter("unidad")),
                        e1, e2, c1, c2, ProcesarFarmacia.Filtro.de(req.getParameter("estatus")));
                List<ProcesarFarmacia.Grupo> grupos = ProcesarFarmacia.lista(c, f);
                Map<String, Object> r = new LinkedHashMap<>();
                r.put("tope", grupos.size() > ProcesarFarmacia.MAXIMO);
                r.put("grupos", grupos.size() > ProcesarFarmacia.MAXIMO ? grupos.subList(0, ProcesarFarmacia.MAXIMO) : grupos);
                r.put("maximo", ProcesarFarmacia.MAXIMO);
                json(res, 200, r);
            }
            case "excel" -> {
                Grupo g = grupo(req);
                List<ProcesarFarmacia.Detalle> det = ProcesarFarmacia.detalle(c, g.unidad, g.entrega, g.estatus, g.tipoMed);
                byte[] xlsx = excelDetalle(det);
                archivo(res, xlsx, XLSX, "Requerimiento_" + g.unidad + "_" + g.entrega + ".xlsx");
            }
            default -> json(res, 400, Map.of("error", "Acción no válida."));
        }
    }

    private void getConcentrado(HttpServletRequest req, HttpServletResponse res, Connection c, String accion, String usuario)
            throws Exception {
        switch (accion) {
            case "fechas" -> json(res, 200, Map.of("fechas", Concentrado.fechas(c)));
            case "detalle", "excel", "pdf" -> {
                LocalDate f = fechaRequerida(req);
                List<Concentrado.Renglon> det = Concentrado.detalle(c, f);
                if (det.isEmpty()) {
                    json(res, 404, Map.of("error", "No hay requerimientos procesados con entrega " + f.format(Concentrado.DMA) + "."));
                } else if ("detalle".equals(accion)) {
                    json(res, 200, Map.of("renglones", det));
                } else if ("excel".equals(accion)) {
                    archivo(res, Concentrado.excel(f, det), XLSX, Concentrado.nombreArchivo(f, "xlsx"));
                } else {
                    byte[] pdf = Concentrado.pdf(f, det, usuario);
                    res.setContentType("application/pdf");
                    res.setHeader("Content-Disposition", "inline; filename=\"" + Concentrado.nombreArchivo(f, "pdf") + "\"");
                    res.setContentLength(pdf.length);
                    res.getOutputStream().write(pdf);
                }
            }
            default -> json(res, 400, Map.of("error", "Acción no válida."));
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
        req.setCharacterEncoding("UTF-8");
        HttpSession s = req.getSession(false);
        String pagina = pagina(req);
        if (!permitido(s, pagina)) {
            json(res, 403, Map.of("error", "Su usuario no tiene esta opción en su menú."));
            return;
        }
        if (!tokenValido(s, req.getHeader("X-SIALSS-Token"))) {
            json(res, 403, Map.of("error", "La página caducó. Vuelva a abrirla."));
            return;
        }
        String usuario = (String) s.getAttribute("nombre");
        String accion = req.getParameter("accion") == null ? "" : req.getParameter("accion");
        try (Connection c = BaseDatos.GENERAL.conexion()) {
            if (PAGINA_FARMACIA.equals(pagina) && "procesar".equals(accion)) {
                Grupo g = grupo(req);
                int n = ProcesarFarmacia.procesar(c, g.unidad, g.entrega, g.estatus, g.tipoMed);
                if (n == 0) {
                    json(res, 409, Map.of("error", "Ese requerimiento ya no está pendiente: otro usuario lo procesó o cambió. Actualice la lista."));
                    return;
                }
                LOG.info(() -> "Procesar Farmacia: " + usuario + " procesó " + n + " renglones de la unidad " + g.unidad
                        + ", entrega " + g.entrega + ", estatus " + g.estatus + ", tipo " + g.tipoMed);
                json(res, 200, Map.of("procesados", n, "mensaje", (n == 1 ? "Se procesó 1 clave" : "Se procesaron " + n + " claves") + " de la unidad " + g.unidad
                        + " con entrega " + g.entrega.format(Concentrado.DMA) + ". Ya se pueden remisionar."));
            } else if (PAGINA_CONCENTRADO.equals(pagina) && "enviar".equals(accion)) {
                LocalDate f = fechaRequerida(req);
                List<String> para = Concentrado.correos(req.getParameter("correos"));
                List<Concentrado.Renglon> det = Concentrado.detalle(c, f);
                if (det.isEmpty()) {
                    json(res, 404, Map.of("error", "No hay requerimientos procesados con entrega " + f.format(Concentrado.DMA) + "."));
                    return;
                }
                if (!CuentaCorreo.disponible("concentrado " + f)) {
                    json(res, 503, Map.of("error", "No está configurada la cuenta de correo del sistema (CORREO_USUARIO y CORREO_CONTRASENA en el .env). Avise a sistemas."));
                    return;
                }
                enviar(f, det, para, usuario);
                LOG.info(() -> "Concentrado " + f + " enviado por " + usuario + " a " + para.size() + " correos");
                json(res, 200, Map.of("mensaje", "Concentrado del " + f.format(Concentrado.DMA) + " enviado a " + String.join(", ", para) + "."));
            } else {
                json(res, 400, Map.of("error", "Acción no válida."));
            }
        } catch (IllegalArgumentException e) {
            json(res, 400, Map.of("error", e.getMessage()));
        } catch (SQLException e) {
            json(res, 500, Map.of("error", ErrorBase.mensaje(e)));
        } catch (MessagingException e) {
            LOG.log(Level.SEVERE, "Envío del concentrado", e);
            json(res, 502, Map.of("error", "El servidor de correo rechazó el envío. Revise los correos o intente más tarde."));
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Procesar " + accion, e);
            json(res, 500, Map.of("error", "No se pudo completar. Intente de nuevo."));
        }
    }

    private static void enviar(LocalDate f, List<Concentrado.Renglon> det, List<String> para, String usuario)
            throws MessagingException, IOException {
        MimeMessage m = new MimeMessage(CuentaCorreo.sesion());
        m.setFrom(CuentaCorreo.remitente());
        for (String p : para) {
            m.addRecipient(jakarta.mail.Message.RecipientType.TO, new InternetAddress(p, true));
        }
        m.setSubject("SIALSS · Concentrado de requerimientos, entrega " + f.format(Concentrado.DMA) + " (ruta " + f.getDayOfMonth() + ")", "UTF-8");
        long req = 0, falta = 0;
        for (Concentrado.Renglon r : det) {
            req += r.requerido();
            falta += r.faltante();
        }
        MimeBodyPart texto = new MimeBodyPart();
        texto.setText("Concentrado de requerimientos procesados con entrega " + f.format(Concentrado.DMA) + ".\n"
                + "Claves: " + det.size() + "\nPiezas requeridas: " + Concentrado.miles(req)
                + "\nPiezas sin existencia: " + Concentrado.miles(falta)
                + "\n\nEl detalle va en el archivo adjunto.\nEnviado desde SIALSS por " + usuario + ".", "UTF-8");
        MimeBodyPart adjunto = new MimeBodyPart();
        adjunto.setDataHandler(new DataHandler(new ByteArrayDataSource(Concentrado.excel(f, det), XLSX)));
        adjunto.setFileName(Concentrado.nombreArchivo(f, "xlsx"));
        MimeMultipart mm = new MimeMultipart();
        mm.addBodyPart(texto);
        mm.addBodyPart(adjunto);
        m.setContent(mm);
        CuentaCorreo.enviar(CuentaCorreo.sesion(), m);
    }

    /** Grupo de Procesar Farmacia que viene en los parámetros. */
    private record Grupo(String unidad, LocalDate entrega, int estatus, int tipoMed) {
    }

    private static Grupo grupo(HttpServletRequest req) {
        String u = ProcesarFarmacia.unidad(req.getParameter("unidad"));
        LocalDate f = ProcesarFarmacia.fecha(req.getParameter("entrega"), "fecha de entrega");
        if (u == null || f == null) {
            throw new IllegalArgumentException("Falta la unidad o la fecha de entrega.");
        }
        return new Grupo(u, f, entero(req.getParameter("estatus"), 0, 6), entero(req.getParameter("tipoMed"), 1, 4));
    }

    private static LocalDate fechaRequerida(HttpServletRequest req) {
        LocalDate f = ProcesarFarmacia.fecha(req.getParameter("fecha"), "fecha de entrega");
        if (f == null) {
            throw new IllegalArgumentException("Falta la fecha de entrega.");
        }
        return f;
    }

    private static int entero(String t, int min, int max) {
        try {
            int n = Integer.parseInt(t == null ? "" : t.trim());
            if (n >= min && n <= max) {
                return n;
            }
        } catch (NumberFormatException e) {
            // abajo
        }
        throw new IllegalArgumentException("Dato no válido.");
    }

    private static byte[] excelDetalle(List<ProcesarFarmacia.Detalle> det) throws IOException {
        try (XSSFWorkbook wb = new XSSFWorkbook(); java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream()) {
            Sheet s = wb.createSheet("Requerimiento");
            String[] t = {"Clave unidad", "Nombre unidad", "Fecha de carga", "Clave", "Descripción", "Solicitado", "Fecha de entrega"};
            Row r0 = s.createRow(0);
            for (int i = 0; i < t.length; i++) {
                r0.createCell(i).setCellValue(t[i]);
            }
            int fila = 1;
            for (ProcesarFarmacia.Detalle d : det) {
                Row r = s.createRow(fila++);
                r.createCell(0).setCellValue(d.unidad());
                r.createCell(1).setCellValue(d.nombre());
                r.createCell(2).setCellValue(d.fechaCarga());
                r.createCell(3).setCellValue(d.clave());
                r.createCell(4).setCellValue(d.descripcion());
                r.createCell(5).setCellValue(d.solicitado());
                r.createCell(6).setCellValue(d.fechaEntrega());
            }
            s.setColumnWidth(1, 40 * 256);
            s.setColumnWidth(4, 60 * 256);
            wb.write(out);
            return out.toByteArray();
        }
    }

    private static void archivo(HttpServletResponse res, byte[] datos, String tipo, String nombre) throws IOException {
        res.setContentType(tipo);
        res.setHeader("Content-Disposition", "attachment; filename=\"" + nombre.replaceAll("[^A-Za-z0-9._-]", "_") + "\"");
        res.setContentLength(datos.length);
        res.getOutputStream().write(datos);
    }

    private static void json(HttpServletResponse res, int estado, Object cuerpo) throws IOException {
        res.setStatus(estado);
        res.setContentType("application/json;charset=UTF-8");
        res.setHeader("Cache-Control", "no-store");
        res.getWriter().write(GSON.toJson(cuerpo));
    }
}
