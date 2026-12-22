/*
 * Document   : ImprimeFolioCostos
 * Created on : 26/02/2025
 * Author     : sistemas_cedis
 * Updated on : 22/12/2026
 */
package Impresiones;

import NumeroLetra.Numero_a_Letra;
import conn.ConectionDB;
import java.io.File;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import net.sf.jasperreports.engine.JasperRunManager;

/**
 * Imprime la remisión con costos (Reimpresión con costos, reimp_costos.jsp). Como Administración de Remisiones: un solo
 * reporte (reportes/ImprimeFoliosCostos.jasper) que trae sus datos con {@code CALL imprimefolio_costos(folio, proyecto)}
 * (script despliegue/imprimefolio_costos.sql), para todos los proyectos.
 * <p>
 * Antes llenaba la tabla temporal tb_imprefolio con reglas distintas por proyecto y usaba reportes que no existían en
 * el sistema (ImprimeFoliosMic, ImprimeFolios2Mic, ImprimeFolios, ImprimeFolios2, ImprimeFoliosIsemReceta2), así que el
 * proyecto 2 y otros no imprimían. Reglas de costo, monto e IVA: ver el script.
 *
 * @author sistemas_cedis
 */
@WebServlet(name = "ImprimeFolioCostos", urlPatterns = {"/ImprimeFolioCostos"})
public class ImprimeFolioCostos extends HttpServlet {

    static final String REPORTE = "/reportes/ImprimeFoliosCostos.jasper";

    protected void processRequest(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        response.setContentType("text/html;charset=UTF-8");
        HttpSession sesion = request.getSession(true);
        ServletContext context = request.getServletContext();
        String remis = request.getParameter("fol_gnkl");
        String IdProyecto = request.getParameter("idProyecto");
        if (IdProyecto == null || IdProyecto.isBlank()) {
            IdProyecto = request.getParameter("Proyecto");
        }
        String usua = (String) sesion.getAttribute("nombre");
        ConectionDB con = new ConectionDB();
        Connection conexion = null;
        try {
            int folio = Integer.parseInt(remis == null ? "" : remis.trim());
            int proyecto = Integer.parseInt(IdProyecto == null ? "" : IdProyecto.trim());
            conexion = con.getConn();
            if (conexion == null) {
                throw new SQLException("No se pudo abrir la conexión a la base de datos.");
            }

            String obs = "";
            try (PreparedStatement ps = conexion.prepareStatement(
                    "SELECT CONCAT(F_Obser, ' - ', F_Tipo) FROM tb_obserfact WHERE F_IdFact = ? AND F_Proyecto = ? LIMIT 1")) {
                ps.setInt(1, folio);
                ps.setInt(2, proyecto);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next() && rs.getString(1) != null) {
                        obs = rs.getString(1);
                    }
                }
            }

            // Si todo lo surtido es controlado firma el responsable sanitario; si no, el de almacén (como antes).
            int noControlados = 0;
            try (PreparedStatement ps = conexion.prepareStatement(
                    "SELECT COUNT(*) - SUM(F_Ubicacion = 'CONTROLADO') FROM tb_factura WHERE F_ClaDoc = ? AND F_Proyecto = ?")) {
                ps.setInt(1, folio);
                ps.setInt(2, proyecto);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        noControlados = rs.getInt(1);
                    }
                }
            }
            String imagenControlado, cargoResponsable, nombreResponsable;
            if (noControlados == 0) {
                imagenControlado = "Controlado.jpg";
                cargoResponsable = "RESPONSABLE SANITARIO MEDALFA";
                nombreResponsable = "Q.F.B. ANA MARGARITA REYES NAVA";
            } else {
                imagenControlado = "NoControlado.jpg";
                cargoResponsable = "RESP. DE ALMACEN MEDALFA";
                nombreResponsable = "JORGE HERNÁNDEZ";
            }

            int redFria = 0;
            try (PreparedStatement ps = conexion.prepareStatement("SELECT COUNT(*) FROM tb_redfria r INNER JOIN tb_factura f "
                    + "ON r.F_ClaPro = f.F_ClaPro WHERE f.F_StsFact = 'A' AND f.F_ClaDoc = ? AND f.F_CantSur > 0 AND f.F_Proyecto = ?")) {
                ps.setInt(1, folio);
                ps.setInt(2, proyecto);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        redFria = rs.getInt(1);
                    }
                }
            }

            // Total con letra: el procedimiento da el total; la letra se arma aquí, como antes.
            Double total = null;
            String claDoc = "";
            try (PreparedStatement ps = conexion.prepareStatement("CALL imprimefolio_costos(?, ?)")) {
                ps.setInt(1, folio);
                ps.setInt(2, proyecto);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        total = rs.getDouble("F_TotalNum");
                        claDoc = rs.getString("F_ClaDoc");
                    }
                }
            }
            if (total == null) {
                ImprimeFolio.mostrarError(response, remis,
                        new IllegalStateException("La remisión " + folio + " no tiene renglones en el proyecto " + proyecto + "."),
                        Long.toString(System.currentTimeMillis(), 36).toUpperCase());
                return;
            }
            String letra = letra(total);

            Map<String, Object> parameters = new HashMap<>();
            parameters.put("Folio", folio);
            parameters.put("Proyecto", proyecto);
            parameters.put("Letra", letra);
            parameters.put("Folfact", claDoc);
            parameters.put("Usuario", usua);
            parameters.put("F_Obs", obs);
            parameters.put("RedFria", redFria > 0 ? "image/red_fria.jpg" : "image/Nored_fria.jpg");
            parameters.put("ImagenControlado", imagenControlado);
            parameters.put("CargoResponsable", cargoResponsable);
            parameters.put("NombreResponsable", nombreResponsable);
            parameters.put(mx.medalfa.sialss.empresa.Empresas.PARAMETRO,
                    mx.medalfa.sialss.empresa.Empresas.logoRemision(context, remis)); // logo de la empresa del proyecto

            File reportFile = new File(context.getRealPath(REPORTE));
            byte[] bytes = JasperRunManager.runReportToPdf(reportFile.getPath(), parameters, conexion);
            response.setContentType("application/pdf");
            response.setContentLength(bytes.length);
            ServletOutputStream ouputStream = response.getOutputStream();
            ouputStream.write(bytes, 0, bytes.length);
            ouputStream.flush();
            ouputStream.close();
        } catch (Exception e) {
            // Antes solo se imprimía la traza (página en blanco) y la conexión no se cerraba si fallaba.
            String referencia = Long.toString(System.currentTimeMillis(), 36).toUpperCase();
            java.util.logging.Logger.getLogger(ImprimeFolioCostos.class.getName()).log(java.util.logging.Level.SEVERE,
                    "Referencia " + referencia + ": no se pudo imprimir con costos el folio " + remis + " (proyecto " + IdProyecto + ")", e);
            ImprimeFolio.mostrarError(response, remis, e, referencia);
        } finally {
            if (conexion != null) {
                try {
                    conexion.close();
                } catch (SQLException e) {
                    // la conexión ya estaba cerrada
                }
            }
        }
    }

    /** Total con letra en mayúsculas ("MIL DOSCIENTOS PESOS 50/100 M.N." según Numero_a_Letra). */
    static String letra(double total) {
        String t = new Numero_a_Letra().Convertir(String.format(Locale.ROOT, "%.2f", total), true);
        return t == null ? "" : t.toUpperCase(Locale.ROOT);
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        processRequest(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        processRequest(request, response);
    }

    @Override
    public String getServletInfo() {
        return "Remisión con costos (CALL imprimefolio_costos)";
    }
}
