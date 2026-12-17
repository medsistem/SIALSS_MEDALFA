/*
 * Document   : ModificacionesHH
 * Created on : 26/02/2025
 * Author     : sistemas_cedis
 * Updated on : 16/12/2026
 */
package handheld.entradas;

import conn.ConectionDB;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * Modificaciones de registro de compras por HH
 *
 * @author sistemas_cedis
 * @version 1.40
 */
public class ModificacionesHH extends HttpServlet {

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
        DateFormat df = new SimpleDateFormat("yyyyMMddhhmmss");
        DateFormat df2 = new SimpleDateFormat("yyyy-MM-dd");
        DateFormat df3 = new SimpleDateFormat("dd/MM/yyyy");
        ConectionDB con = new ConectionDB();
        response.setContentType("text/html;charset=UTF-8");
        // Seguridad: estas consultas arman el SQL con texto; se rechaza cualquier parámetro con signos de SQL.
        if (mx.medalfa.sialss.seguridad.Entrada.revisarTodos(request) != null) {
            response.sendError(400, "Hay un dato con caracteres no válidos.");
            return;
        }
        PrintWriter out = response.getWriter();
        HttpSession sesion = request.getSession(true);
        // Caducidad mínima del proyecto (Reglas por Proyecto) al editar el lote o la caducidad de un renglón.
        if (java.util.Set.of("actualizar", "actualizarCompraAuto", "actualizarVerifica").contains(String.valueOf(request.getParameter("accion")))) {
            String avisoCaducidad = mx.medalfa.sialss.reglas.CaducidadMinima.deEdicion(request.getParameter("id"),
                    request.getParameter("Lote"), request.getParameter("Caducidad"));
            if (avisoCaducidad != null) {
                out.println("<script>alert('" + mx.medalfa.sialss.reglas.CaducidadMinima.paraScript(avisoCaducidad) + "'); history.back();</script>");
                return;
            }
        }
        try {
            if (request.getParameter("accion").equals("modificarVerifica")) {
                System.out.println("modificar");
                request.getSession().setAttribute("id", request.getParameter("id"));
                response.sendRedirect("editaClaveVerifica.jsp");
            }
            if (request.getParameter("accion").equals("eliminarVerifica")) {
                System.out.println("hola");
                try {
                    con.conectar();
                    con.borrar2("delete from tb_compratemp where F_IdCom = '" + request.getParameter("id") + "'");
                    mx.medalfa.sialss.inventario.RegistroSanitarioCaptura.quitarCancelados(); // vínculo del registro sanitario de lo cancelado
                    con.cierraConexion();
                } catch (SQLException e) {
                    System.out.println(e.getMessage());
                }
                response.sendRedirect("verificarCompraAuto.jsp");
            }
            
            if (request.getParameter("accion").equals("verificarCompraAuto")) {
                // Cada remisión capturada debe tener su remisión o factura en PDF (tb_carta_proveedor REMISION/FACTURA).
                String faltan;
                try (java.sql.Connection cd = mx.medalfa.sialss.config.BaseDatos.GENERAL.conexion()) {
                    java.util.List<String> sin = mx.medalfa.sialss.inventario.CartasProveedorServlet
                            .remisionesSinDocumento(cd, request.getParameter("fol_gnkl"));
                    faltan = sin.isEmpty() ? null : "Falta cargar el PDF de la remisión o factura de: " + String.join(", ", sin) + ".";
                } catch (SQLException e) {
                    java.util.logging.Logger.getLogger(ModificacionesHH.class.getName()).log(java.util.logging.Level.SEVERE, "Documento del ingreso", e);
                    faltan = "No se pudo revisar el PDF de la remisión o factura. ¿Ya se aplicó despliegue/documento_ingreso.sql?";
                }
                if (faltan != null) {
                    out.println("<script>alert('" + faltan.replace("\\", "\\\\").replace("'", "\\'") + "'); window.location='hh/compraAuto3.jsp';</script>");
                    return;
                }
                try {
                    con.conectar();
                    try {
                        con.insertar("update tb_compratemp set F_Estado = '2' where F_OrdCom = '" + request.getParameter("fol_gnkl") + "' ");
                    } catch (Exception e) {
                        System.out.println(e.getMessage());
                    }
                    con.cierraConexion();

                    sesion.setAttribute("CodBar", "");
                    sesion.setAttribute("Lote", "");
                    sesion.setAttribute("Cadu", "");
                    response.sendRedirect("hh/compraAuto3.jsp");
                } catch (Exception e) {
                    System.out.println(e.getMessage());
                }
            }
            if (request.getParameter("accion").equals("eliminarCompraAuto")) {
                System.out.println("eliminar");
                try {
                    con.conectar();
                    con.borrar2("delete from volumetria where id = (SELECT F_IdVolumetria from tb_compratemp where F_IdCom = '" + request.getParameter("id") + "')");
                    con.borrar2("delete from tb_compratemp where F_IdCom = '" + request.getParameter("id") + "'");
                    mx.medalfa.sialss.inventario.RegistroSanitarioCaptura.quitarCancelados(); // vínculo del registro sanitario de lo cancelado
                    con.cierraConexion();
                } catch (SQLException e) {
                    System.out.println(e.getMessage());
                }

                sesion.setAttribute("CodBar", "");
                sesion.setAttribute("Lote", "");
                sesion.setAttribute("Cadu", "");
                response.sendRedirect("hh/compraAuto3.jsp");
            }
            if (request.getParameter("accion").equals("modificarCompraAuto")) {
                System.out.println("modificar");
                request.getSession().setAttribute("id", request.getParameter("id"));
                response.sendRedirect("hh/editaClaveCompraAutoHH.jsp");
            }
            if (request.getParameter("accion").equals("eliminar")) {
                System.out.println("eliminar");
                try {
                    con.conectar();
                    con.borrar2("delete from tb_compratemp where F_IdCom = '" + request.getParameter("id") + "'");
                    mx.medalfa.sialss.inventario.RegistroSanitarioCaptura.quitarCancelados(); // vínculo del registro sanitario de lo cancelado
                    con.cierraConexion();
                } catch (SQLException e) {
                    System.out.println(e.getMessage());
                }

                sesion.setAttribute("CodBar", "");
                sesion.setAttribute("Lote", "");
                sesion.setAttribute("Cadu", "");
                response.sendRedirect("captura.jsp");
            }
            if (request.getParameter("accion").equals("modificar")) {
                System.out.println("modificar");
                request.getSession().setAttribute("id", request.getParameter("id"));
                response.sendRedirect("edita_clave.jsp");
            }
            if (request.getParameter("accion").equals("actualizar")) {
                System.out.println("actualizar");
                int cajas = Integer.parseInt((request.getParameter("Cajas")).replace(",", ""));
                int piezas = Integer.parseInt((request.getParameter("Piezas")).replace(",", ""));
                int tarimas = Integer.parseInt((request.getParameter("Tarimas")).replace(",", ""));
                cajas = cajas * tarimas;

                try {
                    con.conectar();
                    String idTemp = "";
                    ResultSet rsetId = con.consulta("select * from tb_compratemp where F_IdCom = '" + request.getParameter("id") + "'");
                    while (rsetId.next()) {
                        ResultSet rset = con.consulta("select F_IdCom from tb_compraregistro where F_ClaPro = '" + rsetId.getString("F_ClaPro") + "' and F_Lote = '" + rsetId.getString("F_Lote") + "' and F_FecCad = '" + rsetId.getString("F_FecCad") + "' and F_FecFab = '" + rsetId.getString("F_FecFab") + "' and F_Marca = '" + rsetId.getString("F_Marca") + "' and F_Cb = '" + rsetId.getString("F_Cb") + "' and F_Pz = '" + rsetId.getString("F_Pz") + "' and F_Resto = '" + rsetId.getString("F_Resto") + "' and F_ComTot = '" + rsetId.getString("F_ComTot") + "' and F_FolRemi = '" + rsetId.getString("F_FolRemi") + "' and F_OrdCom = '" + rsetId.getString("F_OrdCom") + "' ");
                        while (rset.next()) {
                            idTemp = rset.getString(1);
                        }
                    }

                    byte[] a = request.getParameter("pres").getBytes("ISO-8859-1");
                    String pres = new String(a, "UTF-8");
                    a = request.getParameter("Marca").getBytes("ISO-8859-1");
                    String marca = new String(a, "UTF-8");
                    con.actualizar("update tb_compratemp set F_Cb = '" + request.getParameter("cb").toUpperCase() + "', F_lote = '" + request.getParameter("Lote").toUpperCase() + "', F_FecCad = '" + df2.format(df3.parse(request.getParameter("Caducidad").toUpperCase())) + "', F_Cajas= '" + cajas + "', F_Pz = '" + piezas + "', F_Resto = '" + request.getParameter("Resto") + "', F_Tarimas='" + tarimas + "', F_TarimasI='" + request.getParameter("TarimasI") + "', F_CajasI = '" + request.getParameter("CajasxTI") + "', F_FecFab='" + df2.format(df3.parse(request.getParameter("FecFab").toUpperCase())) + "', F_Cb = '" + request.getParameter("cb") + "' where F_IdCom = '" + request.getParameter("id") + "' ");

                    con.actualizar("update tb_compraregistro set F_Cb = '" + request.getParameter("cb").toUpperCase() + "', F_lote = '" + request.getParameter("Lote").toUpperCase() + "', F_FecCad = '" + df2.format(df3.parse(request.getParameter("Caducidad").toUpperCase())) + "', F_Cajas= '" + cajas + "', F_Pz = '" + piezas + "', F_Resto = '" + request.getParameter("Resto") + "', F_Tarimas='" + tarimas + "', F_TarimasI='" + request.getParameter("TarimasI") + "', F_CajasI = '" + request.getParameter("CajasxTI") + "', F_FecFab='" + df2.format(df3.parse(request.getParameter("FecFab").toUpperCase())) + "', F_User = '" + sesion.getAttribute("nombre") + "', F_Cb = '" + request.getParameter("cb") + "'   where F_IdCom = '" + idTemp + "' ");
                    con.cierraConexion();
                    con.cierraConexion();
                    out.println("<script>alert('Modificación Correcta')</script>");
                    out.println("<script>window.location='captura.jsp'</script>");
                } catch (Exception e) {
                    System.out.println("----" + e.getMessage());
                    out.println("<script>alert('Modificación incorrecta!!')</script>");
                    out.println("<script>window.location='edita_clave.jsp'</script>");
                }
            }

            if (request.getParameter("accion").equals("actualizarCompraAuto")) {
                System.out.println("actualizar");
                int cajas = Integer.parseInt((request.getParameter("CajasxTC")).replace(",", ""));
                int piezas = Integer.parseInt((request.getParameter("Piezas")).replace(",", ""));
                int tarimas = Integer.parseInt((request.getParameter("Tarimas")).replace(",", ""));
                int piezasxCaja = Integer.parseInt((request.getParameter("PzsxCC")).replace(",",""));
                int tarimasC = Integer.parseInt((request.getParameter("TarimasC")).replace(",", ""));
                
                cajas = cajas * tarimasC;
                try {
                    con.conectar();
                    String idTemp = "";
                    int TarimasI = 0;

                    String Resto = request.getParameter("Resto");
                    if (Resto.equals("")) {
                        Resto = "0";
                    }
                    Resto = Resto.replace(",", "");
                    String ordenSuministro = request.getParameter("ordenSuministro");
                    if (ordenSuministro == null){
                        ordenSuministro = "";
                    }
                    String unidadFonsabi = request.getParameter("unidadFonsabi");
                    if(unidadFonsabi == null){
                        unidadFonsabi = "";
                    }
                    
                    String CostoU = request.getParameter("CostoU");
                    if (CostoU.equals("")) {
                        CostoU = "0";
                    }
                    CostoU = CostoU.replace(",", "");

                    String CajasxTI = request.getParameter("CajasxTI");

                    if (CajasxTI.equals("")) {
                        CajasxTI = "0";
                    }
                    CajasxTI = CajasxTI.replace(",", "");
                    int TotalCajasInc = Integer.parseInt(CajasxTI);

                    if (TotalCajasInc > 0) {
                        tarimas = tarimas - 1;
                        TarimasI = 1;
                    }

                    ResultSet rsetId = con.consulta("select * from tb_compratemp where F_IdCom = '" + request.getParameter("id") + "'");
                    while (rsetId.next()) {
                        ResultSet rset = con.consulta("select F_IdCom from tb_compraregistro where F_ClaPro = '" + rsetId.getString("F_ClaPro") + "' and F_Lote = '" + rsetId.getString("F_Lote") + "' and F_FecCad = '" + rsetId.getString("F_FecCad") + "' and F_FecFab = '" + rsetId.getString("F_FecFab") + "' and F_Marca = '" + rsetId.getString("F_Marca") + "' and F_Cb = '" + rsetId.getString("F_Cb") + "' and F_Pz = '" + rsetId.getString("F_Pz") + "' and F_Resto = '" + rsetId.getString("F_Resto") + "' and F_ComTot = '" + rsetId.getString("F_ComTot") + "' and F_FolRemi = '" + rsetId.getString("F_FolRemi") + "' and F_OrdCom = '" + rsetId.getString("F_OrdCom") + "' ");
                        while (rset.next()) {
                            idTemp = rset.getString(1);
                        }
                    }

                    byte[] a = request.getParameter("pres").getBytes("ISO-8859-1");
                    String pres = new String(a, "UTF-8");
                    a = request.getParameter("Marca").getBytes("ISO-8859-1");
                    String marca = new String(a, "UTF-8");
                    System.out.println("unidadfonsabi" + unidadFonsabi);
                    con.actualizar("update tb_compratemp set F_Cb = '" + request.getParameter("cb").toUpperCase() + "', F_lote = '" + request.getParameter("Lote").toUpperCase() + "', F_FecCad = '" + df2.format(df3.parse(request.getParameter("Caducidad").toUpperCase())) + "', F_Cajas= '" + cajas + "', F_Pz = '" + piezas + "', F_Resto = '" + Resto + "', F_Tarimas='" + tarimas + "', F_TarimasI='" + TarimasI + "', F_CajasI = '" + CajasxTI + "', F_PzaCaja = '"+piezasxCaja+"', F_FecFab='" + df2.format(df3.parse(request.getParameter("FecFab").toUpperCase())) + "', F_Cb = '" + request.getParameter("cb") + "', F_FolRemi = '" + request.getParameter("folio_remi") + "', F_ComTot='" + (piezas * Double.parseDouble(CostoU)) + "', F_OrdenSuministro= '" + ordenSuministro + "', F_unidadFonsabi = '" + unidadFonsabi + "'  WHERE F_IdCom = '" + request.getParameter("id") + "';");

                    con.actualizar("update tb_compraregistro set F_Cb = '" + request.getParameter("cb").toUpperCase() + "', F_lote = '" + request.getParameter("Lote").toUpperCase() + "', F_FecCad = '" + df2.format(df3.parse(request.getParameter("Caducidad").toUpperCase())) + "', F_Cajas= '" + cajas + "', F_Pz = '" + piezas + "', F_Resto = '" + Resto + "', F_Tarimas='" + tarimas + "', F_TarimasI='" + TarimasI + "', F_CajasI = '" + CajasxTI + "', F_FecFab='" + df2.format(df3.parse(request.getParameter("FecFab").toUpperCase())) + "', F_User = '" + sesion.getAttribute("nombre") + "', F_Cb = '" + request.getParameter("cb") + "', F_FolRemi = '" + request.getParameter("folio_remi") + "'  where F_IdCom = '" + idTemp + "' ");
                    con.cierraConexion();
                    out.println("<script>alert('Modificación Correcta')</script>");
                    out.println("<script>window.location='hh/compraAuto3.jsp'</script>");
                } catch (Exception e) {
                    System.out.println("----" + e.getMessage());
                    out.println("<script>alert('Modificación incorrecta!!')</script>");
                    out.println("<script>window.location='hh/editaClaveCompraAuto.jsp'</script>");
                }
            }

            if (request.getParameter("accion").equals("actualizarVerifica")) {
                System.out.println("actualizar");
                int cajas = Integer.parseInt((request.getParameter("Cajas")).replace(",", ""));
                int piezas = Integer.parseInt((request.getParameter("Piezas")).replace(",", ""));
                int tarimas = Integer.parseInt((request.getParameter("Tarimas")).replace(",", ""));

                try {
                    con.conectar();
                    String idTemp = "";
                    ResultSet rsetId = con.consulta("select * from tb_compratemp where F_IdCom = '" + request.getParameter("id") + "'");
                    while (rsetId.next()) {
                        ResultSet rset = con.consulta("select F_IdCom from tb_compraregistro where F_ClaPro = '" + rsetId.getString("F_ClaPro") + "' and F_Lote = '" + rsetId.getString("F_Lote") + "' and F_FecCad = '" + rsetId.getString("F_FecCad") + "' and F_FecFab = '" + rsetId.getString("F_FecFab") + "' and F_Marca = '" + rsetId.getString("F_Marca") + "' and F_Cb = '" + rsetId.getString("F_Cb") + "' and F_Pz = '" + rsetId.getString("F_Pz") + "' and F_Resto = '" + rsetId.getString("F_Resto") + "' and F_ComTot = '" + rsetId.getString("F_ComTot") + "' and F_FolRemi = '" + rsetId.getString("F_FolRemi") + "' and F_OrdCom = '" + rsetId.getString("F_OrdCom") + "' ");
                        while (rset.next()) {
                            idTemp = rset.getString(1);
                        }
                    }

                    byte[] a = request.getParameter("pres").getBytes("ISO-8859-1");
                    String pres = new String(a, "UTF-8");
                    a = request.getParameter("Marca").getBytes("ISO-8859-1");
                    String marca = new String(a, "UTF-8");

                    con.actualizar("update tb_compratemp set F_Cb = '" + request.getParameter("cb").toUpperCase() + "', F_lote = '" + request.getParameter("Lote").toUpperCase() + "', F_FecCad = '" + df2.format(df3.parse(request.getParameter("Caducidad").toUpperCase())) + "', F_Cajas= '" + cajas + "', F_Pz = '" + piezas + "', F_Resto = '" + request.getParameter("Resto") + "', F_Tarimas='" + tarimas + "', F_TarimasI='" + request.getParameter("TarimasI") + "', F_CajasI = '" + request.getParameter("CajasxTI") + "', F_FecFab='" + df2.format(df3.parse(request.getParameter("FecFab").toUpperCase())) + "', F_Cb = '" + request.getParameter("cb") + "', F_FolRemi = '" + request.getParameter("folio_remi") + "' where F_IdCom = '" + request.getParameter("id") + "' ");
                    con.actualizar("update tb_compraregistro set F_Cb = '" + request.getParameter("cb").toUpperCase() + "', F_lote = '" + request.getParameter("Lote").toUpperCase() + "', F_FecCad = '" + df2.format(df3.parse(request.getParameter("Caducidad").toUpperCase())) + "', F_Cajas= '" + cajas + "', F_Pz = '" + piezas + "', F_Resto = '" + request.getParameter("Resto") + "', F_Tarimas='" + tarimas + "', F_TarimasI='" + request.getParameter("TarimasI") + "', F_CajasI = '" + request.getParameter("CajasxTI") + "', F_FecFab='" + df2.format(df3.parse(request.getParameter("FecFab").toUpperCase())) + "', F_User = '" + sesion.getAttribute("nombre") + "', F_Cb = '" + request.getParameter("cb") + "', F_FolRemi = '" + request.getParameter("folio_remi") + "'  where F_IdCom = '" + idTemp + "' ");
                    con.cierraConexion();
                    out.println("<script>alert('Modificación Correcta')</script>");
                    out.println("<script>window.location='verificarCompraAuto.jsp'</script>");
                } catch (Exception e) {
                    System.out.println("----" + e.getMessage());
                    out.println("<script>alert('Modificación incorrecta!!')</script>");
                    out.println("<script>window.location='editaClaveVerifica.jsp'</script>");
                }
            }
        } catch (Exception e) {
            System.out.println(e.getMessage());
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
