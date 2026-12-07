/*
 * Document   : AbastoGNKLite
 * Created on : 26/02/2025
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package Abastos;

import java.io.IOException;
import java.io.PrintWriter;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.servlet.http.HttpSession;

/**
 * Proceso para generar abasto SGW
 *
 * @author sistemas_cedis
 * @version 1.40
 */
public class AbastoGNKLite extends HttpServlet {

    AbastoGNKLitExport Abasto = new AbastoGNKLitExport();
    ExportarBd bd = new ExportarBd();

    public void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        PrintWriter out = response.getWriter();
        HttpSession sesion = request.getSession(true);
        String mensaje = "";
        String Folio = request.getParameter("accion");
        System.out.println("Folio--> " + Folio);
        try {
            mensaje = bd.Exportar((String) sesion.getAttribute("id_usu"), (String) Folio);
        } catch (SQLException ex) {
            Logger.getLogger(AbastoGNKLite.class.getName()).log(Level.SEVERE, null, ex);
        }

        out.println("<script>alert('" + mensaje + "')</script>");
        out.println("<script>window.location='facturacion/reimp_transferencia.jsp'</script>");
    }

}
