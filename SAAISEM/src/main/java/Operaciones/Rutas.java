/*
 * Document   : Rutas
 * Created on : 26/02/2025
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package Operaciones;

import conn.ConectionDB;
import java.io.IOException;
import java.io.PrintWriter;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Crea y elimina ruta de operaciones
 *
 * @author sistemas_cedis
 * @version 1.40
 */
public class Rutas extends HttpServlet {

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
        // Seguridad: estas consultas arman el SQL con texto; se rechaza cualquier parámetro con signos de SQL.
        if (mx.medalfa.sialss.seguridad.Entrada.revisarTodos(request) != null) {
            response.sendError(400, "Hay un dato con caracteres no válidos.");
            return;
        }
        PrintWriter out = response.getWriter();
        ConectionDB con = new ConectionDB();
        try {
            if (request.getParameter("accion").equals("guardaRuta")) {
                con.conectar();
                con.insertar("insert into tb_fecharuta values ('" + request.getParameter("F_ClaCli") + "','" + request.getParameter("F_FecSur") + "','0')");
                con.cierraConexion();
            }
            if (request.getParameter("accion").equals("eliminaRuta")) {
                con.conectar();
                con.insertar("delete from tb_fecharuta where F_ClaUni = '" + request.getParameter("F_ClaCli") + "' and F_Fecha = '" + request.getParameter("F_FecSur") + "'");
                con.cierraConexion();
            }
        } catch (Exception e) {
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
