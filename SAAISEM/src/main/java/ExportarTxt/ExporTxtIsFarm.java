/*
 * Document   : ExporTxtIsFarm
 * Created on : 26/02/2025
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package ExportarTxt;

import java.io.IOException;
import java.io.PrintWriter;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * Exportar catálogo isem farmacia
 *
 * @author sistemas_cedis
 * @version 1.40
 */
public class ExporTxtIsFarm extends HttpServlet {

    ExporTxtFarm TxT = new ExporTxtFarm();
    ExporTxtCancelFarm Cancel = new ExporTxtCancelFarm();

    public void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        PrintWriter out = response.getWriter();
        HttpSession sesion = request.getSession(true);
        String mensaje = "";
        String fecha1 = request.getParameter("fecha_ini");
        String fecha2 = request.getParameter("fecha_fin");
        String radio = request.getParameter("radio");

        if ((radio.equals("txt") && (fecha1 != "") && (fecha2 != ""))) {
            mensaje = TxT.Exportar((String) sesion.getAttribute("cla_uni"), (String) sesion.getAttribute("id_usu"), (String) fecha1, (String) fecha2);
        } else {
            mensaje = "Favor de Seleccionar Fechas";
        }
        if (radio.equals("txtc")) {
            mensaje = Cancel.Exportar((String) sesion.getAttribute("cla_uni"), (String) sesion.getAttribute("id_usu"), (String) fecha1, (String) fecha2);

        }
        out.println("<script>alert('" + mensaje + "')</script>");
        out.println("<script>window.location='CatalogoIsem/TxtFar.jsp'</script>");
    }

}
