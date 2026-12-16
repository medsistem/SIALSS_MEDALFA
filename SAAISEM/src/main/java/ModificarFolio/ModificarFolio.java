/*
 * Document   : ModificarFolio
 * Created on : 26/02/2025
 * Author     : sistemas_cedis
 * Updated on : 16/12/2026
 */
package ModificarFolio;

import conn.ConectionDB;
import in.co.sneh.service.AbastoService;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import modelos.DevolucionesFact;
import mx.medalfa.sialss.config.ErrorBase;
import mx.medalfa.sialss.facturacion.RevisionEstadoLote;

/**
 *
 * @author sistemas_cedis
 */
@WebServlet(name = "ModificarFolio", urlPatterns = {"/ModificarFolio"})
public class ModificarFolio extends HttpServlet {

    // Con la lista de columnas: agregar una columna a la tabla ya no rompe el guardado.
    static final String INSERTA_LOTE = "INSERT INTO tb_lote (F_IdLote,F_ClaPro,F_ClaLot,F_FecCad,F_ExiLot,F_FolLot,F_ClaOrg,F_Ubica,F_FecFab,F_Cb,F_ClaMar,F_Origen,F_ClaPrv,F_tarima,F_Proyecto) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?);";
    static final String INSERTA_MOVIMIENTO = "INSERT INTO tb_movinv (F_IdMov,F_FecMov,F_DocMov,F_ConMov,F_ProMov,F_CantMov,F_CostMov,F_TotMov,F_SigMov,F_LotMov,F_UbiMov,F_ClaProve,F_hora,F_User,F_Comentarios) VALUES (?,CURDATE(),?,?,?,?,?,?,?,?,?,?,CURTIME(),?,'');";
    static final String INSERTA_ABASTO = "INSERT INTO tb_abastos (F_ClaCli,F_Proyecto,F_ClaDoc,F_Clave,F_DesPro,F_Lote,F_Caducidad,F_Cantidad,F_Origen,F_Cb,F_Fecha,F_Usuario,F_Sts,F_Id,F_FactorEmpaque) VALUES (?,?,?,?,?,?,?,?,?,?,NOW(),?,0,0,?);";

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
        Date fechaActual = new Date();
        SimpleDateFormat formateador = new SimpleDateFormat("dd/MM/yyyy");
        SimpleDateFormat formateador2 = new SimpleDateFormat("yyyy-MM-dd");
        String fechaSistema = formateador.format(fechaActual);
        String fechaSistema2 = formateador2.format(fechaActual);
        ConectionDB con = new ConectionDB();
        HttpSession sesion = request.getSession(true);
        List<DevolucionesFact> Listaremisiones = new ArrayList<DevolucionesFact>();
        DevolucionesFact remisiones;
        List<DevolucionesFact> DatosUnidad = new ArrayList<DevolucionesFact>();
        DevolucionesFact Unidad;
        List<DevolucionesFact> ListaDevolucion = new ArrayList<DevolucionesFact>();
        DevolucionesFact Devolucion;
        PreparedStatement ps = null;
        ResultSet rs = null;
        PreparedStatement ps2 = null;
         PreparedStatement ps3 = null;
        ResultSet rs2 = null;
        String Consulta = "", Consulta2 = "";
        String TipoFact = "", usua = "", Concepto = "";
        boolean enTransaccion = false;
        try {
            usua = (String) sesion.getAttribute("nombre");
            String Accion = request.getParameter("Accion");

            con.conectar();

            if (Accion.equals("ListaRemision")) {
                request.getRequestDispatcher("/ModificarFolio.jsp").forward(request, response);
            }
            ///MOSTRAR DATOS PAARA MODIFICAR FOLIO//
            if (Accion.equals("btnMostrar")) {
                int Proyectos = 0;
                String Folio = request.getParameter("Folio");
                String Proyecto = request.getParameter("Nombre");
                if ((Proyecto == null) || (Proyecto.equals("")) || (Proyecto.equals("--Selecciona Proyecto--"))) {
                    Proyectos = 0;
                } else {
                    Proyectos = Integer.parseInt(Proyecto);
                }

                /*Consulta2 = "DELETE FROM tb_modificacionfolio WHERE F_ClaDoc=?;";
                ps2 = con.actual().prepareStatement(Consulta2);
                ps2.setString(1, Folio);
                ps2.execute();

                Consulta = "SELECT F.F_ClaPro, SUBSTR(M.F_DesPro, 1, 60) AS F_DesPro, L.F_ClaLot, F_FecCad, F.F_CantReq, F.F_Ubicacion, F.F_CantSur, F.F_Costo, F.F_Monto, F.F_ClaDoc, L.F_Origen, L.F_Proyecto, F.F_IdFact FROM tb_factura F INNER JOIN tb_medica M ON F.F_ClaPro = M.F_ClaPro INNER JOIN tb_lote L ON F.F_Lote = L.F_FolLot AND F.F_ClaPro = L.F_ClaPro AND F.F_Ubicacion = L.F_Ubica WHERE F.F_ClaDoc = ? AND F_CantSur>0 AND F.F_StsFact='A' GROUP BY F.F_IdFact ORDER BY F.F_IdFact+0;";
                ps = con.actual().prepareStatement(Consulta);
                ps.setString(1, Folio);
                rs = ps.executeQuery();
                while (rs.next()) {
                    Consulta2 = "INSERT INTO tb_modificacionfolio VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?);";
                    ps2 = con.actual().prepareStatement(Consulta2);
                    ps2.setString(1, rs.getString(1));
                    ps2.setString(2, rs.getString(2));
                    ps2.setString(3, rs.getString(3));
                    ps2.setString(4, rs.getString(4));
                    ps2.setString(5, rs.getString(5));
                    ps2.setString(6, rs.getString(6));
                    ps2.setString(7, rs.getString(7));
                    ps2.setString(8, rs.getString(7));
                    ps2.setString(9, rs.getString(8));
                    ps2.setString(10, rs.getString(9));
                    ps2.setString(11, rs.getString(10));
                    ps2.setString(12, rs.getString(11));
                    ps2.setString(13, rs.getString(12));
                    ps2.setInt(14, 1);
                    ps2.setString(15, rs.getString(13));
                    ps2.execute();
                }
                 */
                Consulta = "SELECT F_ClaDoc,f.F_ClaCli,u.F_NomCli,F_FecEnt FROM tb_factura f INNER JOIN tb_uniatn u on f.F_ClaCli=u.F_ClaCli WHERE F_ClaDoc=? AND f.F_Proyecto=? GROUP BY F_ClaDoc,f.F_ClaCli;";
                ps = con.actual().prepareStatement(Consulta);
                ps.setString(1, Folio);
                ps.setString(2, Proyecto);
                rs = ps.executeQuery();
                while (rs.next()) {
                    Unidad = new DevolucionesFact();
                    Unidad.setFolio(rs.getInt(1));
                    Unidad.setClaveuni(rs.getString(2));
                    Unidad.setUnidad(rs.getString(3));
                    Unidad.setFechaentrega(rs.getString(4));
                    Unidad.setUsuario(usua);
                    Unidad.setProyectoM(Proyectos);
                    DatosUnidad.add(Unidad);
                }

//               Consulta2 = "SELECT * FROM tb_modificacionfolio WHERE F_ClaDoc=?;";
//                ps2 = con.actual().prepareStatement(Consulta2);
//                ps2.setString(1, Folio);
//                rs2 = ps2.executeQuery();
//                while (rs2.next()) {
//                    remisiones = new DevolucionesFact();
//                    remisiones.setClavepro(rs2.getString(1));
//                    remisiones.setDescripcion(rs2.getString(2));
//                    remisiones.setLote(rs2.getString(3));
//                    remisiones.setCaducidad(rs2.getString(4));
//                    remisiones.setRequerido(rs2.getString(5));
//                    remisiones.setUbicacion(rs2.getString(6));
//                    remisiones.setSurtido(rs2.getString(7));
//                    remisiones.setDevolucion(rs2.getString(8));
//                    remisiones.setCosto(rs2.getString(9));
//                    remisiones.setMonto(rs2.getString(10));
//                    remisiones.setDocumento(rs2.getString(11));
//                    remisiones.setIddocumento(rs2.getString(15));
//                    Listaremisiones.add(remisiones);
//                }
                Consulta2 = "SELECT F.F_ClaPro, SUBSTR(M.F_DesPro, 1, 60) AS F_DesPro, L.F_ClaLot, F_FecCad, F.F_CantReq, F.F_Ubicacion, F.F_CantSur, F.F_Costo, F.F_Monto, F.F_ClaDoc, L.F_Origen, L.F_Proyecto, F.F_IdFact FROM tb_factura F INNER JOIN tb_medica M ON F.F_ClaPro = M.F_ClaPro INNER JOIN tb_lote L ON F.F_Lote = L.F_FolLot AND F.F_ClaPro = L.F_ClaPro AND F.F_Ubicacion = L.F_Ubica WHERE F.F_ClaDoc = ? AND F_CantSur>0 AND F.F_StsFact='A' AND F.F_Proyecto=? GROUP BY F.F_IdFact ORDER BY F.F_IdFact+0;";
                ps2 = con.actual().prepareStatement(Consulta2);
                ps2.setString(1, Folio);
                ps2.setString(2, Proyecto);
                rs2 = ps2.executeQuery();
                while (rs2.next()) {
                    remisiones = new DevolucionesFact();
                    remisiones.setClavepro(rs2.getString(1));
                    remisiones.setDescripcion(rs2.getString(2));
                    remisiones.setLote(rs2.getString(3));
                    remisiones.setCaducidad(rs2.getString(4));
                    remisiones.setRequerido(rs2.getString(5));
                    remisiones.setUbicacion(rs2.getString(6));
                    remisiones.setSurtido(rs2.getString(7));
                    remisiones.setDevolucion(rs2.getString(7));
                    remisiones.setCosto(rs2.getString(8));
                    remisiones.setMonto(rs2.getString(9));
                    remisiones.setDocumento(rs2.getString(10));
                    remisiones.setOrigen(rs2.getInt(11));
                    remisiones.setProyecto(rs2.getInt(12));
                    remisiones.setIddocumento(rs2.getString(13));
                    remisiones.setProyectoM(Proyectos);
                    Listaremisiones.add(remisiones);
                }
                request.setAttribute("DatosUnidad", DatosUnidad);
                request.setAttribute("listaRemision", Listaremisiones);
                request.getRequestDispatcher("/ModificarFolio.jsp").forward(request, response);
            }///FIN MODIFICAR FOLIO//

            if (Accion.equals("btnAgregarFolio")) {
                String Folio = request.getParameter("foliod");
                String claveuni = request.getParameter("claveuni");
                String unidad = request.getParameter("unidad");
                String fechaentrega = request.getParameter("fechaentrega");

                sesion.setAttribute("ClaCliFM", request.getParameter("claveuni"));
                sesion.setAttribute("FechaEntFM", request.getParameter("fechaentrega"));
                sesion.setAttribute("ClaProFM", "");
                sesion.setAttribute("DesProFM", "");
                sesion.setAttribute("F_IndGlobal", request.getParameter("foliod"));
                request.getRequestDispatcher("facturacionManualFolio.jsp").forward(request, response);

            }
            
           //PARA Buscar UNIDAD//
             if (Accion.equals("btnUnidadFolio")) {
              
             
                String Folio = request.getParameter("Folio");
                String Proyecto = request.getParameter("Nombre");
               
                Consulta2 = "SELECT Count(*) FROM tb_factura f INNER JOIN tb_uniatn u on f.F_ClaCli=u.F_ClaCli WHERE F_ClaDoc=? AND f.F_Proyecto=? GROUP BY F_ClaDoc,f.F_ClaCli;";
                ps = con.actual().prepareStatement(Consulta2);
                ps.setString(1, Folio);
                ps.setString(2, Proyecto);
                rs = ps.executeQuery();
                int Cantidad = 0;
                    if(!rs.wasNull()){
                         if (rs.next()) {
                        Cantidad =  rs.getInt(1);
                    }else{
                        Cantidad = 0;
                    }
                }
                if(Cantidad > 0){
                 
                Consulta = "SELECT F_ClaDoc,f.F_ClaCli,u.F_NomCli FROM tb_factura f INNER JOIN tb_uniatn u on f.F_ClaCli=u.F_ClaCli WHERE F_ClaDoc=? AND f.F_Proyecto=? GROUP BY F_ClaDoc,f.F_ClaCli;";
                ps = con.actual().prepareStatement(Consulta);
                ps.setString(1, Folio);
                ps.setString(2, Proyecto);
                rs = ps.executeQuery();
                while (rs.next()) {
                    Unidad = new DevolucionesFact();
                    Unidad.setFolio(rs.getInt(1));
                    Unidad.setClaveuni(rs.getString(2));
                    Unidad.setUnidad(rs.getString(3));
                    DatosUnidad.add(Unidad);
                }
                    System.out.println(Folio);
                    sesion.setAttribute("ProyectoU", "");
                    request.setAttribute("DatosUnidad", DatosUnidad);
                    request.getRequestDispatcher("/facturacion/ModificarUnidadFolio.jsp").forward(request, response);
                }else{
                    request.getRequestDispatcher("/ModificarFolio.jsp").forward(request, response);
                    out.println("<script>alert('No Existe el Folio o Proyecto')</script>");
                    
                }
                 
            }
            if (Accion.equals("btnUnidadReturn")) { 
                 request.getRequestDispatcher("/ModificarFolio.jsp").forward(request, response);
            }
            
//            if (Accion.equals("obtenerunidad")) { 
//                Consulta ="SELECT * FROM  tb_uniatn  GROUP BY F_NomCli, F_ClaCli;";
//            }
             
            //PARA MODIFICAR UNIDAD//
             if (Accion.equals("btnUnidadSave")) {
                 int Proyectos = 0;
                String Folio = request.getParameter("FolioU");
                String Proyecto = request.getParameter("ProyectoU");
                String UnidadS = request.getParameter("UnidadN");
                
            if ((Proyecto == null) || (Proyecto.equals("")) || (Proyecto.equals("--Selecciona Proyecto--"))) {
                    Proyectos = 0;
                } else {
                Consulta2 = "select F_Id from tb_proyectos where F_DesProy = ? ";
                            ps = con.actual().prepareStatement(Consulta2);
                            ps.setString(1, Proyecto);
                            rs2 = ps.executeQuery();
                        while (rs2.next()) {
                        Proyectos = rs2.getInt(1);
                         }
                    }
                 System.out.println("antes del cambio");
                 System.out.println(Folio + '-'+ UnidadS +'-'+Proyectos+ '-'+ Proyecto );
                 Consulta = "UPDATE tb_factura SET F_ClaCli = ? WHERE F_ClaDoc= ? AND F_Proyecto = ?;";
                            ps = con.actual().prepareStatement(Consulta);
                            ps.setString(1, UnidadS);
                            ps.setString(2, Folio);
                            ps.setInt(3, Proyectos);
                            ps.execute();
                            
                   if(!ps.equals("")){
                  out.println("<script>alert('Unidad cambiada existosamente')</script>");
                     out.println("<script>window.history.back()</script>");
                   }
                //Mostrar los datos despues de actualizar
                 ps.clearParameters();
                  if ((Proyecto == null) || (Proyecto.equals("")) || (Proyecto.equals("--Selecciona Proyecto--"))) {
                    Proyectos = 0;
                } else {
                Consulta2 = "select F_Id from tb_proyectos where F_DesProy = ? ";
                            ps = con.actual().prepareStatement(Consulta2);
                            ps.setString(1, Proyecto);
                            rs2 = ps.executeQuery();
                        while (rs2.next()) {
                        Proyectos = rs2.getInt(1);
                         }
                    }
               Consulta = "SELECT F_ClaDoc,f.F_ClaCli,u.F_NomCli FROM tb_factura f INNER JOIN tb_uniatn u on f.F_ClaCli=u.F_ClaCli WHERE F_ClaDoc=? AND f.F_Proyecto=? GROUP BY F_ClaDoc,f.F_ClaCli;";
                ps = con.actual().prepareStatement(Consulta);
                ps.setString(1, Folio);
                ps.setInt(2, Proyectos);
                rs = ps.executeQuery();
                System.out.println("antes de la busqueda");
                 System.out.println(Folio + '-'+ Proyectos);
                while (rs.next()) {
                    Unidad = new DevolucionesFact();
                    Unidad.setFolio(rs.getInt(1));
                    Unidad.setClaveuni(rs.getString(2));
                    Unidad.setUnidad(rs.getString(3));
                    DatosUnidad.add(Unidad);
                }
                   sesion.setAttribute("ProyectoU","");
                 request.setAttribute("DatosUnidad", DatosUnidad);
                  
                request.getRequestDispatcher("/facturacion/ModificarUnidadFolio.jsp").forward(request, response);
            }
             
             //FIN MODIFICAR UNIDAD//
             
            if (Accion.equals("btnEliminar")) {
                String Folio = request.getParameter("folio");

                Consulta = "SELECT F_ClaDoc,f.F_ClaCli,u.F_NomCli,DATE_FORMAT(F_FecEnt,'%d/%m/%Y') AS F_FecEnt FROM tb_factura f INNER JOIN tb_uniatn u on f.F_ClaCli=u.F_ClaCli WHERE F_ClaDoc=? GROUP BY F_ClaDoc,f.F_ClaCli;";
                ps = con.actual().prepareStatement(Consulta);
                ps.setString(1, Folio);
                rs = ps.executeQuery();
                while (rs.next()) {
                    Unidad = new DevolucionesFact();
                    Unidad.setFolio(rs.getInt(1));
                    Unidad.setClaveuni(rs.getString(2));
                    Unidad.setUnidad(rs.getString(3));
                    Unidad.setFechaentrega(rs.getString(4));
                    Unidad.setUsuario(usua);
                    DatosUnidad.add(Unidad);
                }

                Consulta2 = "SELECT * FROM tb_modificacionfolio WHERE F_ClaDoc=?;";
                ps2 = con.actual().prepareStatement(Consulta2);
                ps2.setString(1, Folio);
                rs2 = ps2.executeQuery();
                while (rs2.next()) {
                    remisiones = new DevolucionesFact();
                    remisiones.setClavepro(rs2.getString(1));
                    remisiones.setDescripcion(rs2.getString(2));
                    remisiones.setLote(rs2.getString(3));
                    remisiones.setCaducidad(rs2.getString(4));
                    remisiones.setRequerido(rs2.getString(5));
                    remisiones.setUbicacion(rs2.getString(6));
                    remisiones.setSurtido(rs2.getString(7));
                    remisiones.setDevolucion(rs2.getString(8));
                    remisiones.setCosto(rs2.getString(9));
                    remisiones.setMonto(rs2.getString(10));
                    remisiones.setDocumento(rs2.getString(11));
                    remisiones.setIddocumento(rs2.getString(15));
                    Listaremisiones.add(remisiones);
                }
                request.setAttribute("DatosUnidad", DatosUnidad);
                request.setAttribute("listaRemision", Listaremisiones);
                request.getRequestDispatcher("/ModificarFolio.jsp").forward(request, response);

            }

            if (Accion.equals("btnModificar")) {
                int Cantidad = 0, Diferencia = 0, ExiLot = 0, IndLote = 0;
                String FolLot = "", ClaOrg = "", FecFab = "", Cb = "", ClaMar = "", ClaPrv = "", FolLot1 = "", ClaOrg1 = "", FecFab1 = "", Cb1 = "", ClaMar1 = "", ClaPrv1 = "", FolLot2 = "";
                String Folio = request.getParameter("Folio");
                String IdFol = request.getParameter("Identi");
                String Clave = request.getParameter("Clave1");
                String Lote = request.getParameter("Lote1");
                String Caducidad = request.getParameter("Caducidad1");
                String Lote2 = request.getParameter("Lote2");
                String Caducidad2 = request.getParameter("Caducidad2");
                String Origen = request.getParameter("Origen");
                String Proyecto = request.getParameter("Proyecto");
                String Ubicacion1 = request.getParameter("Ubicacion1");
                int Surtida = Integer.parseInt(request.getParameter("Surtida"));
                String ProyectoM = request.getParameter("proyectoM");
                System.out.println("Folio: " + Folio + " Id: " + IdFol);
                if ((Lote2 != "") || (Caducidad2 != "")) {
                    if ((Lote.equals(Lote2)) && (Caducidad.equals(Caducidad2))) {
                        out.println("<script>alert('Datos Iguales agregar lote o caducidad diferentes')</script>");
                        out.println("<script>window.history.back()</script>");
                    } else {
                        // Todo el guardado va en una transacción: o se guarda completo o no se guarda nada.
                        enTransaccion = true;
                        if (con.actual() == null) {
                            throw new SQLException("Sin conexión", "08001");
                        }
                        con.actual().setAutoCommit(false);

                        // El mismo lote puede existir con varios folios de lote: primero el que tiene la remisión.
                        Consulta = "SELECT F_FolLot,F_ClaOrg,F_FecFab,F_Cb,F_ClaMar,F_ClaPrv FROM tb_lote WHERE F_ClaPro = ? AND F_ClaLot = ? AND F_FecCad = ? AND F_Proyecto = ? AND F_Origen = ? ORDER BY F_FolLot = (SELECT F_Lote FROM tb_factura WHERE F_IdFact = ?) DESC LIMIT 1;";
                        ps = con.actual().prepareStatement(Consulta);
                        ps.setString(1, Clave);
                        ps.setString(2, Lote);
                        ps.setString(3, Caducidad);
                        ps.setString(4, Proyecto);
                        ps.setString(5, Origen);
                        ps.setString(6, IdFol);
                        rs = ps.executeQuery();
                        if (rs.next()) {
                            FolLot = rs.getString(1);
                            ClaOrg = rs.getString(2);
                            FecFab = rs.getString(3);
                            Cb = rs.getString(4);
                            ClaMar = rs.getString(5);
                            ClaPrv = rs.getString(6);
                        }
                        ps.clearParameters();

                        Consulta = "SELECT F_FolLot,F_ClaOrg,F_FecFab,F_Cb,F_ClaMar,F_ClaPrv FROM tb_lote WHERE F_ClaPro = ? AND F_ClaLot = ? AND F_FecCad = ? AND F_Proyecto = ? AND F_Origen = ? LIMIT 1;";
                        ps = con.actual().prepareStatement(Consulta);
                        ps.setString(1, Clave);
                        ps.setString(2, Lote2);
                        ps.setString(3, Caducidad2);
                        ps.setString(4, Proyecto);
                        ps.setString(5, Origen);
                        rs = ps.executeQuery();
                        if (rs.next()) {
                            FolLot1 = rs.getString(1);
                            ClaOrg1 = rs.getString(2);
                            FecFab1 = rs.getString(3);
                            Cb1 = rs.getString(4);
                            ClaMar1 = rs.getString(5);
                            ClaPrv1 = rs.getString(6);
                        }

                        if (FolLot1 != "") {
                            ps.clearParameters();
                            Consulta = "SELECT F_FolLot,F_ExiLot FROM tb_lote WHERE F_ClaPro = ? AND F_ClaLot = ? AND F_FecCad = ? AND F_Proyecto = ? AND F_Origen = ? AND F_FolLot = ? AND F_Ubica = ?;";
                            ps = con.actual().prepareStatement(Consulta);
                            ps.setString(1, Clave);
                            ps.setString(2, Lote2);
                            ps.setString(3, Caducidad2);
                            ps.setString(4, Proyecto);
                            ps.setString(5, Origen);
                            ps.setString(6, FolLot1);
                            ps.setString(7, Ubicacion1);
                            rs = ps.executeQuery();
                            if (rs.next()) {
                                FolLot2 = rs.getString(1);
                                ExiLot = rs.getInt(2);
                            }
                            if (FolLot2 != "") {


                                /*Cantidad = ExiLot + Surtida;
                                Consulta = "UPDATE tb_lote SET F_ExiLot = ? WHERE F_ClaPro = ? AND F_ClaLot = ? AND F_FecCad = ? AND F_Proyecto = ? AND F_Origen = ? AND F_FolLot = ? AND F_Ubica = ?;";
                                ps = con.actual().prepareStatement(Consulta);
                                ps.setInt(1, Surtida);
                                ps.setString(2, Clave);
                                ps.setString(3, Lote2);
                                ps.setString(4, Caducidad2);
                                ps.setString(5, Proyecto);
                                ps.setString(6, Origen);
                                ps.setString(7, FolLot1);
                                ps.setString(8, Ubicacion1);
                                ps.execute();*/
                            } else {
                                ps.clearParameters();

                                if (Ubicacion1.equals("NUEVA")) {
                                    Consulta = INSERTA_LOTE;
                                    ps = con.actual().prepareStatement(Consulta);
                                    ps.setInt(1, 0);
                                    ps.setString(2, Clave);
                                    ps.setString(3, Lote2);
                                    ps.setString(4, Caducidad2);
                                    ps.setInt(5, 0);
                                    ps.setString(6, FolLot1);
                                    ps.setString(7, ClaOrg1);
                                    ps.setString(8, Ubicacion1);
                                    ps.setString(9, FecFab1);
                                    ps.setString(10, Cb1);
                                    ps.setString(11, ClaMar1);
                                    ps.setString(12, Origen);
                                    ps.setString(13, ClaPrv1);
                                    ps.setInt(14, 131);
                                    ps.setString(15, Proyecto);
                                    ps.execute();
                                } else {

                                    Consulta = INSERTA_LOTE;
                                    ps = con.actual().prepareStatement(Consulta);
                                    ps.setInt(1, 0);
                                    ps.setString(2, Clave);
                                    ps.setString(3, Lote2);
                                    ps.setString(4, Caducidad2);
                                    ps.setInt(5, 0);
                                    ps.setString(6, FolLot1);
                                    ps.setString(7, ClaOrg1);
                                    ps.setString(8, "NUEVA");
                                    ps.setString(9, FecFab1);
                                    ps.setString(10, Cb1);
                                    ps.setString(11, ClaMar1);
                                    ps.setString(12, Origen);
                                    ps.setString(13, ClaPrv1);
                                    ps.setInt(14, 131);
                                    ps.setString(15, Proyecto);
                                    ps.execute();
                                    ps.clearParameters();

                                    Consulta = INSERTA_LOTE;
                                    ps = con.actual().prepareStatement(Consulta);
                                    ps.setInt(1, 0);
                                    ps.setString(2, Clave);
                                    ps.setString(3, Lote2);
                                    ps.setString(4, Caducidad2);
                                    ps.setInt(5, 0);
                                    ps.setString(6, FolLot1);
                                    ps.setString(7, ClaOrg1);
                                    ps.setString(8, Ubicacion1);
                                    ps.setString(9, FecFab1);
                                    ps.setString(10, Cb1);
                                    ps.setString(11, ClaMar1);
                                    ps.setString(12, Origen);
                                    ps.setString(13, ClaPrv1);
                                    ps.setInt(14, 131);
                                    ps.setString(15, Proyecto);
                                    ps.execute();
                                }
                            }

                            ps.clearParameters();
                            Consulta = INSERTA_MOVIMIENTO;
                            ps = con.actual().prepareStatement(Consulta);
                            ps.setInt(1, 0);
                            ps.setString(2, Folio);
                            ps.setString(3, "7");
                            ps.setString(4, Clave);
                            ps.setInt(5, Surtida);
                            ps.setString(6, "0.00");
                            ps.setString(7, "0.00");
                            ps.setString(8, "1");
                            ps.setString(9, FolLot);
                            ps.setString(10, Ubicacion1);
                            ps.setString(11, ClaPrv);
                            ps.setString(12, usua);
                            ps.execute();

                            ps.clearParameters();

                            Consulta = INSERTA_MOVIMIENTO;
                            ps = con.actual().prepareStatement(Consulta);
                            ps.setInt(1, 0);
                            ps.setString(2, Folio);
                            ps.setString(3, "55");
                            ps.setString(4, Clave);
                            ps.setInt(5, Surtida);
                            ps.setString(6, "0.00");
                            ps.setString(7, "0.00");
                            ps.setString(8, "-1");
                            ps.setString(9, FolLot);
                            ps.setString(10, Ubicacion1);
                            ps.setString(11, ClaPrv);
                            ps.setString(12, usua);
                            ps.execute();

                            ps.clearParameters();

                            Consulta = INSERTA_MOVIMIENTO;
                            ps = con.actual().prepareStatement(Consulta);
                            ps.setInt(1, 0);
                            ps.setString(2, Folio);
                            ps.setString(3, "8");
                            ps.setString(4, Clave);
                            ps.setInt(5, Surtida);
                            ps.setString(6, "0.00");
                            ps.setString(7, "0.00");
                            ps.setString(8, "1");
                            ps.setString(9, FolLot1);
                            ps.setString(10, Ubicacion1);
                            ps.setString(11, ClaPrv);
                            ps.setString(12, usua);
                            ps.execute();

                            ps.clearParameters();

                            Consulta = INSERTA_MOVIMIENTO;
                            ps = con.actual().prepareStatement(Consulta);
                            ps.setInt(1, 0);
                            ps.setString(2, Folio);
                            ps.setString(3, "51");
                            ps.setString(4, Clave);
                            ps.setInt(5, Surtida);
                            ps.setString(6, "0.00");
                            ps.setString(7, "0.00");
                            ps.setString(8, "-1");
                            ps.setString(9, FolLot1);
                            ps.setString(10, Ubicacion1);
                            ps.setString(11, ClaPrv);
                            ps.setString(12, usua);
                            ps.execute();

                            ps.clearParameters();
                            Consulta = "UPDATE tb_factura SET F_Lote = ? WHERE F_IdFact = ? AND F_ClaDoc = ? AND F_ClaPro = ? AND F_Lote = ?;";
                            ps = con.actual().prepareStatement(Consulta);
                            ps.setString(1, FolLot1);
                            ps.setString(2, IdFol);
                            ps.setString(3, Folio);
                            ps.setString(4, Clave);
                            ps.setString(5, FolLot);
                            exigirCambio(ps.executeUpdate());

                        } else {
                            ps.clearParameters();
                            Consulta = "SELECT F_IndLote FROM tb_indice FOR UPDATE;";
                            ps = con.actual().prepareStatement(Consulta);
                            rs = ps.executeQuery();
                            if (rs.next()) {
                                IndLote = rs.getInt(1);
                            }

                            ps.clearParameters();
                            Consulta = "UPDATE tb_indice SET F_IndLote = ?;";
                            ps = con.actual().prepareStatement(Consulta);
                            ps.setInt(1, IndLote + 1);
                            ps.execute();

                            ps.clearParameters();

                            if (Ubicacion1.equals("NUEVA")) {
                                Consulta = INSERTA_LOTE;
                                ps = con.actual().prepareStatement(Consulta);
                                ps.setInt(1, 0);
                                ps.setString(2, Clave);
                                ps.setString(3, Lote2);
                                ps.setString(4, Caducidad2);
                                ps.setInt(5, 0);
                                ps.setInt(6, IndLote);
                                ps.setString(7, ClaOrg);
                                ps.setString(8, Ubicacion1);
                                ps.setString(9, FecFab);
                                ps.setString(10, Cb);
                                ps.setString(11, ClaMar);
                                ps.setString(12, Origen);
                                ps.setString(13, ClaPrv);
                                ps.setInt(14, 131);
                                ps.setString(15, Proyecto);
                                ps.execute();

                            } else {

                                Consulta = INSERTA_LOTE;
                                ps = con.actual().prepareStatement(Consulta);
                                ps.setInt(1, 0);
                                ps.setString(2, Clave);
                                ps.setString(3, Lote2);
                                ps.setString(4, Caducidad2);
                                ps.setInt(5, 0);
                                ps.setInt(6, IndLote);
                                ps.setString(7, ClaOrg);
                                ps.setString(8, "NUEVA");
                                ps.setString(9, FecFab);
                                ps.setString(10, Cb);
                                ps.setString(11, ClaMar);
                                ps.setString(12, Origen);
                                ps.setString(13, ClaPrv);
                                ps.setInt(14, 131);
                                ps.setString(15, Proyecto);
                                ps.execute();

                                Consulta = INSERTA_LOTE;
                                ps = con.actual().prepareStatement(Consulta);
                                ps.setInt(1, 0);
                                ps.setString(2, Clave);
                                ps.setString(3, Lote2);
                                ps.setString(4, Caducidad2);
                                ps.setInt(5, 0);
                                ps.setInt(6, IndLote);
                                ps.setString(7, ClaOrg);
                                ps.setString(8, Ubicacion1);
                                ps.setString(9, FecFab);
                                ps.setString(10, Cb);
                                ps.setString(11, ClaMar);
                                ps.setString(12, Origen);
                                ps.setString(13, ClaPrv);
                                ps.setInt(14, 131);
                                ps.setString(15, Proyecto);
                                ps.execute();
                            }

                            ps.clearParameters();
                            Consulta = INSERTA_MOVIMIENTO;
                            ps = con.actual().prepareStatement(Consulta);
                            ps.setInt(1, 0);
                            ps.setString(2, Folio);
                            ps.setString(3, "7");
                            ps.setString(4, Clave);
                            ps.setInt(5, Surtida);
                            ps.setString(6, "0.00");
                            ps.setString(7, "0.00");
                            ps.setString(8, "1");
                            ps.setString(9, FolLot);
                            ps.setString(10, Ubicacion1);
                            ps.setString(11, ClaPrv);
                            ps.setString(12, usua);
                            ps.execute();

                            ps.clearParameters();

                            Consulta = INSERTA_MOVIMIENTO;
                            ps = con.actual().prepareStatement(Consulta);
                            ps.setInt(1, 0);
                            ps.setString(2, Folio);
                            ps.setString(3, "55");
                            ps.setString(4, Clave);
                            ps.setInt(5, Surtida);
                            ps.setString(6, "0.00");
                            ps.setString(7, "0.00");
                            ps.setString(8, "-1");
                            ps.setString(9, FolLot);
                            ps.setString(10, Ubicacion1);
                            ps.setString(11, ClaPrv);
                            ps.setString(12, usua);
                            ps.execute();

                            ps.clearParameters();

                            Consulta = INSERTA_MOVIMIENTO;
                            ps = con.actual().prepareStatement(Consulta);
                            ps.setInt(1, 0);
                            ps.setString(2, Folio);
                            ps.setString(3, "8");
                            ps.setString(4, Clave);
                            ps.setInt(5, Surtida);
                            ps.setString(6, "0.00");
                            ps.setString(7, "0.00");
                            ps.setString(8, "1");
                            ps.setInt(9, IndLote);
                            ps.setString(10, Ubicacion1);
                            ps.setString(11, ClaPrv);
                            ps.setString(12, usua);
                            ps.execute();

                            ps.clearParameters();

                            Consulta = INSERTA_MOVIMIENTO;
                            ps = con.actual().prepareStatement(Consulta);
                            ps.setInt(1, 0);
                            ps.setString(2, Folio);
                            ps.setString(3, "51");
                            ps.setString(4, Clave);
                            ps.setInt(5, Surtida);
                            ps.setString(6, "0.00");
                            ps.setString(7, "0.00");
                            ps.setString(8, "-1");
                            ps.setInt(9, IndLote);
                            ps.setString(10, Ubicacion1);
                            ps.setString(11, ClaPrv);
                            ps.setString(12, usua);
                            ps.execute();

                            ps.clearParameters();
                            Consulta = "UPDATE tb_factura SET F_Lote = ? WHERE F_IdFact = ? AND F_ClaDoc = ? AND F_ClaPro = ? AND F_Lote = ?;";
                            ps = con.actual().prepareStatement(Consulta);
                            ps.setInt(1, IndLote);
                            ps.setString(2, IdFol);
                            ps.setString(3, Folio);
                            ps.setString(4, Clave);
                            ps.setString(5, FolLot);
                            exigirCambio(ps.executeUpdate());

                        }

                        // Misma regla de estados que las remisiones: un lote en cuarentena, retiro, etc. no puede salir.
                        String noSurtible = RevisionEstadoLote.deRenglonFactura(con.actual(), usua, IdFol);
                        if (noSurtible != null) {
                            throw ErrorBase.rechazo(noSurtible);
                        }

                        cargarFolio(con, Folio, ProyectoM, usua, DatosUnidad, Listaremisiones);

                       String queryElimina = "DELETE FROM tb_abastos WHERE F_Sts = 0 AND F_Proyecto = ? AND F_ClaDoc = ?;";

                        String ValidaAbasto = "SELECT COUNT(*) FROM tb_abastos WHERE F_Sts = 1 AND F_Proyecto = ? AND F_ClaDoc = ?;";

                        String queryDatosCsV = "SELECT F.F_ClaCli, F.F_Proyecto, F.F_ClaDoc, LTRIM(RTRIM(F.F_ClaPro)), M.F_DesPro, LTRIM(RTRIM(L.F_ClaLot))  , DATE_FORMAT(L.F_FecCad, '%d/%m/%Y') AS F_FecCad, SUM(F.F_CantSur), CASE WHEN ORI.F_DesOri LIKE 'SC%' THEN '2' WHEN ORI.F_TipOri = 'AR' THEN '1' ELSE '0' END AS ORIGEN, SUBSTR(L.F_Cb, 1, 13) AS F_Cb, NOW(), F.F_Lote as LOTE FROM tb_factura F INNER JOIN tb_lote L ON F.F_Lote = L.F_FolLot AND F.F_ClaPro = L.F_ClaPro AND F.F_Ubicacion = L.F_Ubica INNER JOIN tb_medica M ON F.F_ClaPro = M.F_ClaPro INNER JOIN tb_origen ORI ON ORI.F_ClaOri = L.F_Origen WHERE F_ClaDoc = ? AND F_CantSur > 0 AND F_StsFact = 'A' AND F.F_Proyecto = ? GROUP BY F.F_ClaPro, L.F_ClaLot, L.F_FecCad, L.F_Origen;";

                         String getFactorEmpaque = "SELECT IFNULL(F_FactorEmpaque, 0) as factor FROM tb_compra where F_Lote = ? order by F_IdCom DESC";
                         
                        int Cuenta = 0, Origenes2 = 0;
/*

AbastoService abasto = null;
abasto.crearAbastoWeb(Integer.parseInt( Folio),  Integer.parseInt( ProyectoM), usua);
*/
                   ps2 = con.actual().prepareStatement(ValidaAbasto);
                        ps2.setString(1, ProyectoM);
                        ps2.setString(2, Folio);
                        rs2 = ps2.executeQuery();
                        while (rs2.next()) {
                            Cuenta = rs2.getInt(1);
                        }
                        ps2.clearParameters();
                        if (Cuenta == 0) {
                            ps2 = con.actual().prepareStatement(queryElimina);
                            ps2.setString(1, ProyectoM);
                            ps2.setString(2, Folio);
                            ps2.execute();

                            ps2.clearParameters();
                            ps2 = con.actual().prepareStatement(queryDatosCsV);
                            ps2.setString(1, Folio);
                            ps2.setString(2, ProyectoM);
                            rs2 = ps2.executeQuery();
                            while (rs2.next()) {
                                int factorEmpaque = 1;
                                int folLot = rs2.getInt("LOTE");
                                ps3 = con.actual().prepareStatement(getFactorEmpaque);
                                ps3.setInt(1, folLot);
                                 ResultSet rs3 = ps3.executeQuery();
                                if (rs3.next()) {
                                    factorEmpaque = rs3.getInt("factor");
                                }
                                Origenes2 = 0;
                                ps.clearParameters();
                                ps = con.actual().prepareStatement(INSERTA_ABASTO);
                                ps.setString(1, rs2.getString(1));
                                ps.setString(2, rs2.getString(2));
                                ps.setString(3, rs2.getString(3));
                                ps.setString(4, rs2.getString(4));
                                ps.setString(5, rs2.getString(5));
                                ps.setString(6, rs2.getString(6));
                                ps.setString(7, rs2.getString(7));
                                ps.setString(8, rs2.getString(8));
                                ps.setInt(9, rs2.getInt(9));
                                ps.setString(10, rs2.getString(10));
                                ps.setString(11, usua);
                                 ps.setInt(12, factorEmpaque);
                                ps.execute();

                            }
                        }

                        con.actual().commit();
                        enTransaccion = false;
                        con.actual().setAutoCommit(true);

                        request.setAttribute("DatosUnidad", DatosUnidad);
                        request.setAttribute("listaRemision", Listaremisiones);
                        request.getRequestDispatcher("/ModificarFolio.jsp").forward(request, response);
                    }

                } else {
                    out.println("<script>alert('Ingrese Datos')</script>");
                    out.println("<script>window.history.back()</script>");
                }
            }

        } catch (Exception e) {
            Logger.getLogger(ModificarFolio.class.getName()).log(Level.SEVERE, null, e);
            if (enTransaccion) {
                deshacerYAvisar(con, e, usua, request, response);
            }
        } finally {
            con.cierraSegura();
        }
    }

    /** La remisión debe cambiar de lote; si no cambió, se corta la transacción para no dejar movimientos sueltos. */
    private static void exigirCambio(int renglones) throws SQLException {
        if (renglones == 0) {
            throw ErrorBase.rechazo("El renglón de la remisión ya no tenía el lote que se quiso cambiar. Revise el lote actual e inténtelo de nuevo.");
        }
    }

    /** Regresa todo lo del guardado y muestra otra vez el folio, como quedó en la base, con el motivo. */
    private void deshacerYAvisar(ConectionDB con, Exception error, String usua, HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        List<DevolucionesFact> unidad = new ArrayList<DevolucionesFact>();
        List<DevolucionesFact> remisiones = new ArrayList<DevolucionesFact>();
        try {
            if (con.actual() != null) {
                con.actual().rollback();
                con.actual().setAutoCommit(true);
                cargarFolio(con, request.getParameter("Folio"), request.getParameter("proyectoM"), usua, unidad, remisiones);
            }
        } catch (SQLException | NumberFormatException e) {
            // Si se perdió la conexión, la base deshace sola lo que no tuvo commit.
            Logger.getLogger(ModificarFolio.class.getName()).log(Level.SEVERE, null, e);
        }
        request.setAttribute("mensajeError", error instanceof SQLException
                ? ErrorBase.mensaje((SQLException) error)
                : "Ocurrió un error inesperado. No se guardó ningún cambio. Avise a sistemas.");
        request.setAttribute("DatosUnidad", unidad);
        request.setAttribute("listaRemision", remisiones);
        request.getRequestDispatcher("/ModificarFolio.jsp").forward(request, response);
    }

    /** Unidad y renglones del folio para la pantalla. */
    private static void cargarFolio(ConectionDB con, String Folio, String ProyectoM, String usua,
            List<DevolucionesFact> DatosUnidad, List<DevolucionesFact> Listaremisiones) throws SQLException {
        String Consulta = "SELECT F_ClaDoc,f.F_ClaCli,u.F_NomCli,DATE_FORMAT(F_FecEnt,'%d/%m/%Y') AS F_FecEnt FROM tb_factura f INNER JOIN tb_uniatn u on f.F_ClaCli=u.F_ClaCli WHERE F_ClaDoc=? AND f.F_Proyecto = ? GROUP BY F_ClaDoc,f.F_ClaCli;";
        PreparedStatement ps = con.actual().prepareStatement(Consulta);
        ps.setString(1, Folio);
        ps.setString(2, ProyectoM);
        ResultSet rs = ps.executeQuery();
        while (rs.next()) {
            DevolucionesFact Unidad = new DevolucionesFact();
            Unidad.setFolio(rs.getInt(1));
            Unidad.setClaveuni(rs.getString(2));
            Unidad.setUnidad(rs.getString(3));
            Unidad.setFechaentrega(rs.getString(4));
            Unidad.setUsuario(usua);
            Unidad.setProyectoM(Integer.parseInt(ProyectoM));
            DatosUnidad.add(Unidad);
        }

        String Consulta2 = "SELECT F.F_ClaPro, SUBSTR(M.F_DesPro, 1, 60) AS F_DesPro, L.F_ClaLot, F_FecCad, F.F_CantReq, F.F_Ubicacion, F.F_CantSur, F.F_Costo, F.F_Monto, F.F_ClaDoc, L.F_Origen, L.F_Proyecto, F.F_IdFact FROM tb_factura F INNER JOIN tb_medica M ON F.F_ClaPro = M.F_ClaPro INNER JOIN tb_lote L ON F.F_Lote = L.F_FolLot AND F.F_ClaPro = L.F_ClaPro AND F.F_Ubicacion = L.F_Ubica WHERE F.F_ClaDoc = ? AND F_CantSur>0 AND F.F_StsFact='A' AND F.F_Proyecto = ? GROUP BY F.F_IdFact ORDER BY F.F_IdFact+0;";
        PreparedStatement ps2 = con.actual().prepareStatement(Consulta2);
        ps2.setString(1, Folio);
        ps2.setString(2, ProyectoM);
        ResultSet rs2 = ps2.executeQuery();
        while (rs2.next()) {
            DevolucionesFact remisiones = new DevolucionesFact();
            remisiones.setClavepro(rs2.getString(1));
            remisiones.setDescripcion(rs2.getString(2));
            remisiones.setLote(rs2.getString(3));
            remisiones.setCaducidad(rs2.getString(4));
            remisiones.setRequerido(rs2.getString(5));
            remisiones.setUbicacion(rs2.getString(6));
            remisiones.setSurtido(rs2.getString(7));
            remisiones.setDevolucion(rs2.getString(7));
            remisiones.setCosto(rs2.getString(8));
            remisiones.setMonto(rs2.getString(9));
            remisiones.setDocumento(rs2.getString(10));
            remisiones.setOrigen(rs2.getInt(11));
            remisiones.setProyecto(rs2.getInt(12));
            remisiones.setIddocumento(rs2.getString(13));
            remisiones.setProyectoM(Integer.parseInt(ProyectoM));
            Listaremisiones.add(remisiones);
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
