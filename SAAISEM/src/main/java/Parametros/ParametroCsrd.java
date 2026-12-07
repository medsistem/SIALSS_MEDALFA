/*
 * Document   : ParametroCsrd
 * Created on : 26/02/2025
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package Parametros;

import conn.ConectionDB;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.ResultSet;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * Modificación de parametros para la facturación
 *
 * @author sistemas_cedis
 * @version 1.40
 */
public class ParametroCsrd extends HttpServlet {

    /**
     * Processes requests for both HTTP <code>GET</code> and <code>POST</code>
     * methods.
     *
     * @param request servlet request
     * @param response servlet response
     * @throws ServletException if a servlet-specific error occurs
     * @throws IOException if an I/O error occurs
     */
    protected void processRequest(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        response.setContentType("text/html;charset=UTF-8");
        PrintWriter out = response.getWriter();
        ConectionDB con = new ConectionDB();
        HttpSession sesion = request.getSession(true);
        /**
         * *PARAMERS DE FACTURACIÓN CSRD**
         */
        try {
            con.conectar();
//            if (request.getParameter("accion").equals("ActualizarP")) {
//                int radio = Integer.parseInt(request.getParameter("SltParametro"));
//                String Datos = "";
//                if (radio == 1) {
//                    Datos = "MODULA,A0S,APE,DENTAL";
//                    con.insertar("UPDATE tb_parametro SET F_Id='" + radio + "', F_Parametro='" + Datos + "', F_Usuario='" + sesion.getAttribute("nombre") + "', F_Date=NOW()");
//                } else if (radio == 2) {
//                    Datos = "MODULA2,A0S,APE,DENTAL";
//                    con.insertar("UPDATE tb_parametro SET F_Id='" + radio + "', F_Parametro='" + Datos + "', F_Usuario='" + sesion.getAttribute("nombre") + "', F_Date=NOW()");
//                } else if (radio == 3) {
//                    Datos = "AF,A0S,APE,DENTAL";
//                    con.insertar("UPDATE tb_parametro SET F_Id='" + radio + "', F_Parametro='" + Datos + "', F_Usuario='" + sesion.getAttribute("nombre") + "', F_Date=NOW()");
//                } else {
//                    con.insertar("UPDATE tb_parametro SET F_Id='" + radio + "', F_Parametro='" + Datos + "', F_Usuario='" + sesion.getAttribute("nombre") + "', F_Date=NOW()");
//                    Datos = "A0S,APE,DENTAL";
//                }
//                System.out.println("m: " + Datos);
//                Datos = "";
//
//                out.println("<script>alert('Datos Actualizados')</script>");
//                out.println("<script>window.location='Parametrofactura.jsp'</script>");
//
//            }

            if ("ActualizarU".equals(request.getParameter("accion"))) {
                // Ubicación (tb_ubicafact), proyecto y tipo de remisión del usuario. Parámetro y proyecto son obligatorios.
                String usuario = (String) sesion.getAttribute("nombre");
                int radio = entero(request.getParameter("SltParametro"));
                int Proyecto = entero(request.getParameter("SltProyecto"));
                mx.medalfa.sialss.facturacion.ReglaRemision.Tipo tipoRemision =
                        mx.medalfa.sialss.facturacion.ReglaRemision.Tipo.de(request.getParameter("SltTipoRemision"));
                java.sql.Connection c = con.getConn();
                boolean existe = false;
                try (java.sql.PreparedStatement ps = c.prepareStatement("SELECT 1 FROM tb_parametrousuario WHERE F_Usuario = ? LIMIT 1")) {
                    ps.setString(1, usuario);
                    try (ResultSet rs = ps.executeQuery()) {
                        existe = rs.next();
                    }
                }
                // Parámetro y proyecto son obligatorios: "-- Seleccione --" (0) o un id que no exista se rechazan.
                boolean proyectoValido = false;
                if (Proyecto > 0) {
                    try (java.sql.PreparedStatement ps = c.prepareStatement("SELECT 1 FROM tb_proyectos WHERE F_Id = ?")) {
                        ps.setInt(1, Proyecto);
                        try (ResultSet rs = ps.executeQuery()) {
                            proyectoValido = rs.next();
                        }
                    }
                }
                String Datos = null;
                try (java.sql.PreparedStatement ps = c.prepareStatement("SELECT F_UbicaFact FROM tb_ubicafact WHERE F_idUbicaFac = ?")) {
                    ps.setInt(1, radio);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            Datos = rs.getString(1);
                        }
                    }
                }
                if (Datos == null) {
                    out.println("<script>alert('Seleccione el nuevo parámetro (ubicación de facturación).')</script>");
                } else if (!proyectoValido) {
                    out.println("<script>alert('Seleccione el nuevo proyecto.')</script>");
                } else {
                    String sql = existe
                            ? "UPDATE tb_parametrousuario SET F_Id = ?, F_Parametro = ?, F_Proyecto = ?, F_TipoRemision = ?, F_Date = NOW() WHERE F_Usuario = ?"
                            : "INSERT INTO tb_parametrousuario (F_Id, F_Parametro, F_Proyecto, F_TipoRemision, F_Usuario, F_Date) VALUES (?, ?, ?, ?, ?, NOW())";
                    try (java.sql.PreparedStatement ps = c.prepareStatement(sql)) {
                        ps.setInt(1, radio);
                        ps.setString(2, Datos);
                        ps.setInt(3, Proyecto);
                        ps.setString(4, tipoRemision.name());
                        ps.setString(5, usuario);
                        ps.executeUpdate();
                    } catch (java.sql.SQLException e) {
                        java.util.logging.Logger.getLogger(ParametroCsrd.class.getName()).log(java.util.logging.Level.SEVERE, "Parámetro de facturación", e);
                        out.println("<script>alert('No se pudo guardar el parámetro. ¿Ya se aplicó despliegue/tipo_remision.sql?'); window.location='ParametrofacturaU.jsp';</script>");
                        con.cierraConexion();
                        return;
                    }
                    sesion.setAttribute("F_IndGlobal", null);
                    // Las consultas toman este proyecto como el del usuario (mx.medalfa.sialss.config.ProyectoUsuario).
                    mx.medalfa.sialss.config.ProyectoUsuario.guardar(sesion, Proyecto);
                    out.println("<script>alert('Datos actualizados. Tipo de remisión: " + tipoRemision.nombre + "')</script>");
                }
                out.println("<script>window.location='ParametrofacturaU.jsp'</script>");

            }
            /**
             * *FIN PARAMERS DE FACTURACIÓN CSRD**
             */
            con.cierraConexion();
        } catch (Exception e) {
            System.out.println(e.getMessage());
        }

    }

    private static int entero(String valor) {
        try {
            return valor == null ? 0 : Integer.parseInt(valor.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    // <editor-fold defaultstate="collapsed" desc="HttpServlet methods. Click on the + sign on the left to edit the code.">
    /**
     * Handles the HTTP <code>GET</code> method.
     *
     * @param request servlet request
     * @param response servlet response
     * @throws ServletException if a servlet-specific error occurs
     * @throws IOException if an I/O error occurs
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        processRequest(request, response);
    }

    /**
     * Handles the HTTP <code>POST</code> method.
     *
     * @param request servlet request
     * @param response servlet response
     * @throws ServletException if a servlet-specific error occurs
     * @throws IOException if an I/O error occurs
     */
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        processRequest(request, response);
    }

    /**
     * Returns a short description of the servlet.
     *
     * @return a String containing servlet description
     */
    @Override
    public String getServletInfo() {
        return "Short description";
    }// </editor-fold>

}
