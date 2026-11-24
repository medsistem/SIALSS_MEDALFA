/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package servlets;

import conn.*;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.ResultSet;
import java.sql.SQLException;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 *
 * @author Americo
 */
public class Proveedor extends HttpServlet {

    ConectionDB con = new ConectionDB();
    //ConectionDB_SQLServer consql = new ConectionDB_SQLServer();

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
        HttpSession sesion = request.getSession(true);
        try {
            /*
             *Para actualizar Registros
             */
            if (request.getParameter("accion").equals("actualizar")) {
                //consql.conectar();
                con.conectar();
                try {
                    String clave = request.getParameter("Clave");
                    try {
                        int largoClave = request.getParameter("Clave").length();
                        int espacios = 5 - largoClave;
                        for (int i = 1; i <= espacios; i++) {
                            clave = " " + clave;
                        }
                    } catch (Exception e) {
                    }
                    //consql.actualizar("update TB_Provee set F_ClaPrv='" + clave + "', F_NomPrv='" + request.getParameter("Nombre").toUpperCase() + "', F_Dir='" + request.getParameter("Direccion").toUpperCase() + "', F_Col='" + request.getParameter("Colonia").toUpperCase() + "', F_Pob='" + request.getParameter("Poblacion").toUpperCase() + "', F_CP='" + request.getParameter("CP").toUpperCase() + "', F_RFC='" + request.getParameter("RFC").toUpperCase() + "', F_Con='" + request.getParameter("CON").toUpperCase() + "', F_Cls='" + request.getParameter("CLS").toUpperCase() + "', F_Tel='" + request.getParameter("Telefono").toUpperCase() + "', F_Fax='" + request.getParameter("FAX").toUpperCase() + "', F_Mail='" + request.getParameter("Mail").toUpperCase() + "', F_Obs='" + request.getParameter("Observaciones").toUpperCase() + "' where F_ClaPrv='" + request.getParameter("id").toUpperCase() + "';");

                    java.sql.PreparedStatement psUpd = con.getConn().prepareStatement("update provee_all set F_ClaPrv=?, F_nomprov=?, F_Dir=?, F_Col=?, F_Pob=?, F_CP=?, F_RFC=?, F_Con=?, F_Cls=?, F_Tel=?, F_Fax=?, F_Mail=?, F_Obs=? where F_ClaPrv=?");
                    java.util.function.Function<String, String> may = x -> request.getParameter(x) == null ? "" : request.getParameter(x).toUpperCase();
                    psUpd.setString(1, clave);
                    psUpd.setString(2, may.apply("Nombre"));
                    psUpd.setString(3, may.apply("Direccion"));
                    psUpd.setString(4, may.apply("Colonia"));
                    psUpd.setString(5, may.apply("Poblacion"));
                    psUpd.setString(6, may.apply("CP"));
                    psUpd.setString(7, may.apply("RFC"));
                    psUpd.setString(8, may.apply("CON"));
                    psUpd.setString(9, may.apply("CLS"));
                    psUpd.setString(10, may.apply("Telefono"));
                    psUpd.setString(11, may.apply("FAX"));
                    psUpd.setString(12, may.apply("Mail"));
                    psUpd.setString(13, may.apply("Observaciones"));
                    psUpd.setString(14, may.apply("id"));
                    psUpd.executeUpdate();

                } catch (Exception e) {
                    System.out.println(e.getMessage());

                    out.println("<script>alert('Ya esta registrado ese proveedor')</script>");
                    out.println("<script>window.location='editar_proveedor.jsp'</script>");
                }
                con.cierraConexion();
                //consql.cierraConexion();

                out.println("<script>alert('Proveedor actualizado correctamente.')</script>");
                out.println("<script>window.location='catalogo.jsp'</script>");
            }
            /*
             *Manda al jsp el id del registro a editar
             */
            if (request.getParameter("accion").equals("editar")) {
                request.getSession().setAttribute("id", request.getParameter("id"));
                response.sendRedirect("editar_proveedor.jsp");
            }
            /*
             *Para eliminar registro
             */
            if (request.getParameter("accion").equals("eliminar")) {
                //consql.conectar();
                con.conectar();
                try {
                    //consql.insertar("delete from TB_Provee where F_ClaPrv = '" + request.getParameter("id") + "' ");
                    java.sql.PreparedStatement psDel = con.getConn().prepareStatement("delete from provee_all where F_ClaPrv = ?");
                    psDel.setString(1, request.getParameter("id"));
                    psDel.executeUpdate();
                } catch (SQLException e) {
                    System.out.println(e.getMessage());

                    out.println("<script>alert('Error al eliminar')</script>");
                    out.println("<script>window.location='catalogo.jsp'</script>");
                }
                con.cierraConexion();
                //consql.cierraConexion();

                out.println("<script>alert('Se elimino el proveedor correctamente')</script>");
                out.println("<script>window.location='catalogo.jsp'</script>");
            }
            /*
             *Guarda Registros
             */
            if (request.getParameter("accion").equals("guardar")) {
                try {
                    String Nombre = "";
                    //consql.conectar();
                    con.conectar();
                    try {
                        java.sql.PreparedStatement psSel = con.getConn().prepareStatement("SELECT F_NomPro FROM tb_proveedor WHERE F_NomPro = ?");
                        psSel.setString(1, request.getParameter("Nombre") == null ? "" : request.getParameter("Nombre").toUpperCase());
                        ResultSet rst_prov = psSel.executeQuery();
                        while (rst_prov.next()) {
                            Nombre = rst_prov.getString("F_NomPro");
                        }
                        if (!(Nombre.equals(""))) {
                            out.println("<script>alert('Ya esta registrado ese proveedor')</script>");
                            out.println("<script>window.location='catalogo.jsp'</script>");

                        } else {
                            java.sql.PreparedStatement psIns = con.getConn().prepareStatement("insert into tb_proveedor values (0, ?, ?, ?, ?, ?, ?, ?, ?, '', '')");
                            java.util.function.Function<String, String> mayP = x -> request.getParameter(x) == null ? "" : request.getParameter(x).toUpperCase();
                            psIns.setString(1, mayP.apply("Nombre"));
                            psIns.setString(2, mayP.apply("Direccion"));
                            psIns.setString(3, mayP.apply("Colonia"));
                            psIns.setString(4, mayP.apply("CP"));
                            psIns.setString(5, mayP.apply("Telefono"));
                            psIns.setString(6, mayP.apply("RFC"));
                            psIns.setString(7, mayP.apply("FAX"));
                            psIns.setString(8, mayP.apply("Mail"));
                            psIns.executeUpdate();
                            //consql.insertar("insert into TB_Provee values ('" + request.getParameter("Nombre").toUpperCase() + "', '" + request.getParameter("Direccion").toUpperCase() + "', '" + request.getParameter("Colonia").toUpperCase() + "', '" + request.getParameter("CP").toUpperCase() + "', '" + request.getParameter("Telefono").toUpperCase() + "', '" + request.getParameter("RFC").toUpperCase() + "', '" + request.getParameter("FAX").toUpperCase() + "', '" + request.getParameter("Mail").toUpperCase() + "','');");
                        }
                    } catch (SQLException e) {
                        System.out.println(e.getMessage());
                    }
                    con.cierraConexion();
                    // consql.cierraConexion();
                    out.println("<script>alert('Proveedor capturado correctamente.')</script>");
                    out.println("<script>window.location='catalogo.jsp'</script>");
                } catch (Exception e) {
                    System.out.println(e.getMessage());
                }

            }
            
            if (request.getParameter("accion").equals("guardarProveedor")) {
                try {
                    String Nombre = "";
                    //consql.conectar();
                    con.conectar();
                    try {
                        java.sql.PreparedStatement psSel = con.getConn().prepareStatement("SELECT F_NomPro FROM tb_proveedor WHERE F_NomPro = ?");
                        psSel.setString(1, request.getParameter("Nombre") == null ? "" : request.getParameter("Nombre").toUpperCase());
                        ResultSet rst_prov = psSel.executeQuery();
                        while (rst_prov.next()) {
                            Nombre = rst_prov.getString("F_NomPro");
                        }
                        if (!(Nombre.equals(""))) {
                            out.println("<script>alert('Ya esta registrado ese proveedor')</script>");
                            out.println("<script>window.location='catalogoProveedor.jsp'</script>");

                        } else {
                            java.sql.PreparedStatement psIns = con.getConn().prepareStatement("insert into tb_proveedor values (0, ?, ?, ?, ?, ?, ?, ?, ?, '', '')");
                            java.util.function.Function<String, String> mayP = x -> request.getParameter(x) == null ? "" : request.getParameter(x).toUpperCase();
                            psIns.setString(1, mayP.apply("Nombre"));
                            psIns.setString(2, mayP.apply("Direccion"));
                            psIns.setString(3, mayP.apply("Colonia"));
                            psIns.setString(4, mayP.apply("CP"));
                            psIns.setString(5, mayP.apply("Telefono"));
                            psIns.setString(6, mayP.apply("RFC"));
                            psIns.setString(7, mayP.apply("FAX"));
                            psIns.setString(8, mayP.apply("Mail"));
                            psIns.executeUpdate();
                            
                        }
                    } catch (SQLException e) {
                        System.out.println(e.getMessage());
                    }
                    con.cierraConexion();
                    // consql.cierraConexion();
                    out.println("<script>alert('Proveedor capturado correctamente.')</script>");
                    out.println("<script>window.location='catalogoProveedor.jsp'</script>");
                } catch (Exception e) {
                    System.out.println(e.getMessage());
                }

            }

            if (request.getParameter("accion").equals("obtieneProvee")) {
                try {
                    proveedores();
                    out.println("<script>alert('Se obtuvieron los Proveedores Correctamente')</script>");
                } catch (Exception e) {
                    out.println("<script>alert('Error al obtener proveedores')</script>");
                }
                out.println("<script>window.location='catalogo.jsp'</script>");
            }
        } catch (SQLException e) {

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

    public void proveedores() {
        try {
            //consql.conectar();
            con.conectar();
            try {
                /*con.insertar("truncate table provee_all");
                 ResultSet rset = consql.consulta("select * from TB_Provee;");
                 while (rset.next()) {
                 con.insertar("insert into provee_all values ('" + rset.getString(1) + "', '" + rset.getString(2) + "', '" + rset.getString(3) + "', '" + rset.getString(4) + "', '" + rset.getString(5) + "', '" + rset.getString(6) + "', '" + rset.getString(7) + "', '" + rset.getString(8) + "' ,'" + rset.getString(9) + "', '" + rset.getString(10) + "', '" + rset.getString(11) + "', '" + rset.getString(12) + "', '" + rset.getString(13) + "')");
                 }*/
            } catch (Exception e) {
            }
            con.cierraConexion();
            //consql.cierraConexion();
        } catch (Exception e) {
        }
    }

}
