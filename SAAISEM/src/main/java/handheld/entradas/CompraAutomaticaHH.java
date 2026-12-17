/*
 * Document   : CompraAutomaticaHH
 * Created on : 26/02/2025
 * Author     : sistemas_cedis
 * Updated on : 16/12/2026
 */
package handheld.entradas;

import Correo.CorreoConfirmaRemision;
import ISEM.NuevoISEM;
import com.medalfa.saa.dao.impl.VolumetriaDAO;
import com.medalfa.saa.model.Volumetria;
import conn.ConectionDB;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.ResultSet;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * Proceso de registro por compras por HH
 *
 * @author sistemas_cedis
 * @version 1.40
 */
public class CompraAutomaticaHH extends HttpServlet {

    ConectionDB con = new ConectionDB();
    NuevoISEM nuevo = new NuevoISEM();
    CorreoConfirmaRemision correoConfirma = new CorreoConfirmaRemision();

    DateFormat df2 = new SimpleDateFormat("yyyy-MM-dd");
    DateFormat df3 = new SimpleDateFormat("dd/MM/yyyy");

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
        HttpSession sesion = request.getSession(true);
        // Seguridad: estas consultas arman el SQL con texto; se rechaza cualquier parámetro con signos de SQL.
        if (mx.medalfa.sialss.seguridad.Entrada.revisarTodos(request) != null) {
            response.sendError(400, "Hay un dato con caracteres no válidos.");
            return;
        }
        PrintWriter out = response.getWriter();
        try {
            
            System.out.println(request.getParameter("accion") + "*****");
            

            if (request.getParameter("accion").equals("seleccionaClave")) {
                String tipins = request.getParameter("tipins");
                String folio = request.getParameter("folio");
                String folioRemi = request.getParameter("folioRemi");
                String seleccionaClave = request.getParameter("selectClave");
                sesion.setAttribute("NoCompra", request.getParameter("folio"));
                sesion.setAttribute("folioRemi", folioRemi);
                sesion.setAttribute("Lote", "");
                sesion.setAttribute("Cadu", "");
                sesion.setAttribute("CodBar", "");
                sesion.setAttribute("claveSeleccionada", seleccionaClave);
                try {
                    con.conectar();
                ResultSet rsetCtrl = con.consulta("SELECT m.F_ClaPro, m.F_Tipo, ti.TipoInsumo FROM tb_medica AS m INNER JOIN tb_tipoinsumo AS ti ON m.F_Tipo = ti.Id_TipInsu WHERE m.F_ClaPro ='" + seleccionaClave + "' ");
                while (rsetCtrl.next()) {
                    tipins =  rsetCtrl.getNString(2);
                }
                sesion.setAttribute("TipIns", tipins);
                    } catch (Exception e) {
                    System.out.println(e.getMessage());
                }
                response.sendRedirect("hh/compraAuto3.jsp");
            }
            
            if (request.getParameter("accion").equals("CodigoBarras")) {
                try {
                    String folioRemi = request.getParameter("folioRemi");
                    String CodBar = request.getParameter("codbar");
                    String seleccionaClave = request.getParameter("ClaPro");
                    sesion.setAttribute("NoCompra", request.getParameter("folio"));
                    sesion.setAttribute("folioRemi", folioRemi);
                    sesion.setAttribute("CodBar", CodBar);
                    sesion.setAttribute("Lote", "");
                    sesion.setAttribute("Cadu", "");
                    sesion.setAttribute("claveSeleccionada", seleccionaClave);
                    response.sendRedirect("hh/compraAuto3.jsp");
                } catch (Exception e) {
                    System.out.println(e.getMessage());
                }
            }
            ///GENERAR CB
            if (request.getParameter("accion").equals("GeneraCodigo")) {
                String CodBar = "";
                try {
                    con.conectar();
                    ResultSet rset = con.consulta("SELECT MAX(F_IdCb) AS F_IdCb FROM tb_gencb");
                    while (rset.next()) {
                        CodBar = rset.getString("F_IdCb");
                    }
                    System.out.println(CodBar);
                    Long CB = Long.parseLong(CodBar) + 1;
                    con.insertar("insert into tb_gencb values('" + CB + "','MEDALFA')");

                    con.cierraConexion();
                } catch (Exception e) {
                    System.out.println(e.getMessage());
                }
                try {
                    String posCla = sesion.getAttribute("posClave").toString();
                    String folio = request.getParameter("folio");
                    String folioRemi = request.getParameter("folioRemi");
                    String lote = request.getParameter("lot").toUpperCase();
                    String cadu = request.getParameter("cad");
                    sesion.setAttribute("NoCompra", request.getParameter("folio"));
                    sesion.setAttribute("folioRemi", folioRemi);
                    sesion.setAttribute("CodBar", CodBar);
                    sesion.setAttribute("Lote", "");
                    sesion.setAttribute("Cadu", "");
                    response.sendRedirect("hh/compraAuto3.jsp");
                } catch (Exception e) {
                    System.out.println(e.getMessage());
                }
            }
            if (request.getParameter("accion").equals("verFolio")) {
                try {
                    String posCla = sesion.getAttribute("posClave").toString();
                    String folio = request.getParameter("folio");
                    String folioRemi = request.getParameter("folioRemi");
                    String CodBar = request.getParameter("codbar");
                    String lote = request.getParameter("lot").toUpperCase();
                    String cadu = request.getParameter("cad");
                    sesion.setAttribute("NoCompra", request.getParameter("folio"));
                    sesion.setAttribute("folioRemi", folioRemi);
                    sesion.setAttribute("CodBar", CodBar);
                    sesion.setAttribute("Lote", lote);
                    sesion.setAttribute("Cadu", cadu);
                    response.sendRedirect("hh/compraAuto3.jsp");
                } catch (Exception e) {
                    System.out.println(e.getMessage());
                }
            }
            if (request.getParameter("accion").equals("refresh")) {
                try {
                    String posCla = sesion.getAttribute("posClave").toString();
                    String folio = request.getParameter("folio");
                    String folioRemi = request.getParameter("folioRemi");
                    String CodBar = request.getParameter("codbar");
                    String lote = request.getParameter("lot").toUpperCase();
                    String cadu = request.getParameter("cad");
                    sesion.setAttribute("NoCompra", request.getParameter("folio"));
                    sesion.setAttribute("folioRemi", folioRemi);
                    sesion.setAttribute("CodBar", CodBar);
                    sesion.setAttribute("Lote", lote);
                    sesion.setAttribute("Cadu", cadu);
                    response.sendRedirect("hh/compraAuto3.jsp");
                } catch (Exception e) {
                    System.out.println(e.getMessage());
                }
            }
            if (request.getParameter("accion").equals("siguiente")) {
                try {
                    String posCla = sesion.getAttribute("posClave").toString();
                    String folio = request.getParameter("folio");
                    String folioRemi = request.getParameter("folioRemi");
                    int posClave = Integer.parseInt(posCla);
                    posClave++;
                    System.out.println("/////" + posClave);
                    sesion.setAttribute("posClave", posClave);
                    sesion.setAttribute("NoCompra", request.getParameter("folio"));
                    sesion.setAttribute("folioRemi", folioRemi);
                    sesion.setAttribute("CodBar", "");
                    sesion.setAttribute("Lote", "");
                    sesion.setAttribute("Cadu", "");
                    response.sendRedirect("hh/compraAuto3.jsp");
                } catch (Exception e) {
                    System.out.println(e.getMessage());
                }
            }
            if (request.getParameter("accion").equals("anterior")) {
                try {
                    String posCla = sesion.getAttribute("posClave").toString();
                    String folio = request.getParameter("folio");
                    String folioRemi = request.getParameter("folioRemi");
                    int posClave = Integer.parseInt(posCla);
                    posClave--;
                    System.out.println("/////" + posClave);
                    sesion.setAttribute("posClave", posClave);
                    sesion.setAttribute("NoCompra", request.getParameter("folio"));
                    sesion.setAttribute("folioRemi", folioRemi);
                    sesion.setAttribute("CodBar", "");
                    sesion.setAttribute("Lote", "");
                    sesion.setAttribute("Cadu", "");
                    response.sendRedirect("hh/compraAuto3.jsp");
                } catch (Exception e) {
                    System.out.println(e.getMessage());
                }

            }

            if (request.getParameter("accion").equals("guardarLote")) {
                try {
                    String posCla = sesion.getAttribute("posClave").toString();
                    String folio = request.getParameter("folio");
                    String folioRemi = request.getParameter("folioRemi");
                    
                    sesion.setAttribute("NoCompra", request.getParameter("folio"));
                    sesion.setAttribute("folioRemi", "");
                    sesion.setAttribute("CodBar", "");
                    sesion.setAttribute("Lote", "");
                    sesion.setAttribute("Cadu", "");
                } catch (Exception e) {
                    System.out.println(e.getMessage());
                }
                con.conectar();
                Calendar c1 = GregorianCalendar.getInstance();
                String Tipo = "";
                double Costo = 0.0, IVA = 0.0, Monto = 0.0, IVAPro = 0.0, MontoIva = 0.0;
                String lote = request.getParameter("lot").toUpperCase();
                String Clave = request.getParameter("ClaPro");
                String ClaveSS = request.getParameter("ClaProSS");
                String Proyectos = request.getParameter("F_Proyectos");
                String CostoI = request.getParameter("F_Costo");
                // Costo unitario: número de hasta 5 cifras enteras y 2 decimales (máximo 99,999.99).
                String CostoLimpio = CostoI == null ? "" : CostoI.replace(",", "").trim();
                String avisoCaptura = null;
                if (!CostoLimpio.matches("\\d{1,5}(\\.\\d{1,2})?")) {
                    avisoCaptura = "El costo no es válido: debe ser un número de hasta 5 cifras enteras y 2 decimales (máximo 99,999.99). No se guardó el lote.";
                } else if (request.getParameter("folioRemi") != null && request.getParameter("folioRemi").trim().length() > 40) {
                    // tb_compratemp.F_FolRemi y tb_compra.F_FolRemi son VARCHAR(40).
                    avisoCaptura = "El Folio de Remisión no puede tener más de 40 caracteres. No se guardó el lote.";
                } else {
                    // Caducidad mínima del proyecto (Reglas por Proyecto), con o sin carta canje del lote.
                    avisoCaptura = mx.medalfa.sialss.reglas.CaducidadMinima.deCaptura(Proyectos, request.getParameter("folio"),
                            request.getParameter("folioRemi"), request.getParameter("claPro"), Clave, lote, request.getParameter("cad"));
                }
                if (avisoCaptura != null) {
                    con.cierraConexion();
                    sesion.setAttribute("avisoCosto", avisoCaptura);
                    response.sendRedirect("hh/compraAuto3.jsp");
                    return;
                }
                Costo = Double.parseDouble(CostoLimpio);
                String cadu = df2.format(df2.parse(request.getParameter("cad")));
                c1.setTime(df2.parse(request.getParameter("cad")));
                ResultSet rset_medica = con.consulta("SELECT F_TipMed,F_Costo FROM tb_medica WHERE F_ClaPro='" + Clave + "' AND F_ClaProSS='" + ClaveSS + "';");
                while (rset_medica.next()) {
                    Tipo = rset_medica.getString("F_TipMed");
                    //Costo = Double.parseDouble(rset_medica.getString("F_Costo"));
                    if (Tipo.equals("2504")) {
                        c1.add(Calendar.YEAR, -3);
                        IVA = 0.0;
                    } else {
                        c1.add(Calendar.YEAR, -5);
                        IVA = 0.16;
                    }
                }

                Calendar FecAct = GregorianCalendar.getInstance();
                FecAct.setTime(new Date());
                while (c1.after(FecAct)) {
                    c1.add(Calendar.YEAR, -1);
                }
                int totalTarimas = 0, TotalCajasInc = 0, TotalCajas = 0, TotalResto = 0;
                String fecFab = (df2.format(c1.getTime()));
                String CodBar = request.getParameter("codbar");
                String Tarimas = request.getParameter("Tarimas");
                String claPro = request.getParameter("claPro");
                String Marca = request.getParameter("list_marca");
                byte[] a = request.getParameter("Obser").getBytes("ISO-8859-1");
                String F_Obser = (new String(a, "UTF-8")).toUpperCase();

                String TCajas = request.getParameter("TCajas");
                TCajas = TCajas.replace(",", "");

                if (Tarimas.equals("")) {
                    Tarimas = "0";
                }
                Tarimas = Tarimas.replace(",", "");

                totalTarimas = Integer.parseInt(Tarimas);
                String Cajas = request.getParameter("Cajas");
                if (Cajas.equals("")) {
                    Cajas = "0";
                }
                Cajas = Cajas.replace(",", "");
                TotalCajas = Integer.parseInt(Cajas);
                String Piezas = request.getParameter("Piezas");
                if (Piezas.equals("")) {
                    throw new Exception("Piezas en 0");
                }
                Piezas = Piezas.replace(",", "");
                String TarimasI = request.getParameter("TarimasI");
                if (TarimasI.equals("")) {
                    TarimasI = "0";
                }
                TarimasI = TarimasI.replace(",", "");
                String CajasxTI = request.getParameter("CajasxTI");
                if (CajasxTI.equals("")) {
                    CajasxTI = "0";
                }
                CajasxTI = CajasxTI.replace(",", "");
                TotalCajasInc = Integer.parseInt(CajasxTI);

                String Resto = request.getParameter("Resto");
                if (Resto.equals("")) {
                    Resto = "0";
                }
                Resto = Resto.replace(",", "");
                TotalResto = Integer.parseInt(Resto);
                String PzaCajas = request.getParameter("PzsxCC");
                if (PzaCajas.equals("")) {
                    PzaCajas = "0";
                }
                PzaCajas = PzaCajas.replace(",", "");

                if (TotalCajasInc > 0) {
                    totalTarimas = totalTarimas - 1;
                    TarimasI = "1";
                    TotalCajas = TotalCajas - TotalCajasInc;
                }
                String factorEmpaque = request.getParameter("factorEmpaque");
                String ordenSuministro = request.getParameter("ordenSuministro");
                if (ordenSuministro == null){
                    ordenSuministro = "";
                }

                String nombrecomercial = request.getParameter("lMarcaR");
                if (nombrecomercial == null){
                    nombrecomercial = "";
                }


                // Volumetría opcional (jspf/volumetriaCaptura.jspf). Un dato inválido detiene el guardado con aviso.
                Volumetria volumetria;
                // Registro sanitario opcional (jspf/registroSanitarioCaptura.jspf): se valida antes de guardar nada.
                java.util.Map<String, String> registroSanitario;
                try {
                    registroSanitario = mx.medalfa.sialss.inventario.RegistroSanitarioCaptura.leer(request::getParameter);
                    volumetria = mx.medalfa.sialss.inventario.VolumetriaCaptura.leer(request);
                } catch (IllegalArgumentException e) {
                    con.cierraConexion();
                    response.setContentType("text/html;charset=UTF-8");
                    response.getWriter().println("<script>alert('" + e.getMessage().replace("'", "\\'") + "'); history.back();</script>");
                    return;
                }
                if (factorEmpaque.equals("")) {
                    factorEmpaque = "1";
                }
                String tipoInsumo = request.getParameter("tipoInsumo");
                if(tipoInsumo == null){
                    tipoInsumo = "";
                }
                String cartaCanje = request.getParameter("cartaCanje");
                if (cartaCanje == null){
                    cartaCanje = "";
                }
                
                String unidadFonsabi = request.getParameter("unidadFonsabi");
                if (unidadFonsabi == null){
                    unidadFonsabi = "";
                }

                /*else if (TotalResto > 0) {
                    totalTarimas = totalTarimas - 1;
                }*/
                Tarimas = Integer.toString(totalTarimas);
//                Cajas = Integer.toString(TotalCajas);
                TCajas = Integer.toString(TotalCajas);

                IVAPro = (Double.parseDouble(Piezas) * Costo) * IVA;
                Monto = Double.parseDouble(Piezas) * Costo;
                MontoIva = Monto + IVAPro;
                Integer idVolumetria = null;
                if (volumetria != null) {
                    idVolumetria = mx.medalfa.sialss.inventario.VolumetriaCaptura.guardar(con.getConn(), volumetria,
                            mx.medalfa.sialss.inventario.VolumetriaCaptura.entero(Proyectos),
                            mx.medalfa.sialss.inventario.VolumetriaCaptura.entero(claPro), Clave, lote);
                }
                System.out.println("ando en la compra");
String fuentef = "";
 ResultSet rset_fuente = con.consulta("SELECT F_FuenteFinanza FROM tb_pedido_sialss WHERE F_Clave= '"+Clave+"' AND F_NoCompra = '" + request.getParameter("folio") + "'");
                while (rset_fuente.next()) {                    
                    fuentef = rset_fuente.getString(1);
                }
              con.insertar("insert into tb_compratemp (F_IdCom,F_FecApl,F_ClaPro,F_Lote,F_FecCad,F_FecFab,F_Marca,F_Provee,F_Cb,F_Tarimas,F_Cajas,F_Pz,F_TarimasI,F_CajasI,F_Resto,F_PzaCaja,F_Costo,F_ImpTo,F_ComTot,F_Obser,F_FolRemi,F_OrdCom,F_ClaOrg,F_User,F_Estado,F_Origen,F_Proyectos,F_Hora,F_FactorEmpaque,F_OrdenSuministro,F_IdVolumetria,F_TipoInsumo,F_CartaCanje,F_FuenteFinanza,F_MarcaComercial,F_unidadFonsabi,F_IdEstatus) values(0,CURDATE(),'" + Clave + "','" + lote + "','" + cadu + "','" + fecFab + "','" + Marca + "','" + claPro + "','" + CodBar + "','" + Tarimas + "','" + TCajas + "','" + Piezas + "','" + TarimasI + "','" + CajasxTI + "','" + Resto + "','" + PzaCajas + "','" + Costo + "','" + IVAPro + "','" + MontoIva + "','" + F_Obser + "','" + request.getParameter("folioRemi") + "','" + request.getParameter("folio") + "','" + claPro + "','" + sesion.getAttribute("nombre") + "','1', '" + request.getParameter("F_Origen") + "','" + Proyectos + "', curtime(), " + factorEmpaque + ", '" + ordenSuministro + "', " + idVolumetria + ", '" + tipoInsumo + "', '" + cartaCanje + "', '" + fuentef + "','"+ nombrecomercial+"', '" + unidadFonsabi +"', " + mx.medalfa.sialss.inventario.EstatusLote.elegidoODefecto(request.getParameter("F_IdEstatus"), mx.medalfa.sialss.inventario.EstatusLote.MEDICAMENTO) + ");");
              if (registroSanitario != null) {
                  java.sql.Connection cRs = con.actual();
                  Integer idComRs = mx.medalfa.sialss.inventario.RegistroSanitarioCaptura.ultimoId(cRs);
                  Integer marcaRs = mx.medalfa.sialss.inventario.VolumetriaCaptura.entero(Marca);
                  int idRs = mx.medalfa.sialss.inventario.RegistroSanitarioCaptura.guardar(cRs, registroSanitario, Clave, marcaRs);
                  mx.medalfa.sialss.inventario.RegistroSanitarioCaptura.vincular(cRs, idRs, idComRs, request.getParameter("folio"), request.getParameter("folioRemi"),
                          Clave, lote, marcaRs, mx.medalfa.sialss.inventario.VolumetriaCaptura.entero(claPro), String.valueOf(sesion.getAttribute("nombre")));
              }
              //con.insertar("insert into tb_compratemp values(0,CURDATE(),'" + Clave + "','" + lote + "','" + cadu + "','" + fecFab + "','" + Marca + "','" + claPro + "','" + CodBar + "','" + Tarimas + "','" + TCajas + "','" + Piezas + "','" + TarimasI + "','" + CajasxTI + "','" + Resto + "','" + PzaCajas + "','" + Costo + "','" + IVAPro + "','" + MontoIva + "','" + F_Obser + "','" + request.getParameter("folioRemi") + "','" + request.getParameter("folio") + "','" + claPro + "','" + sesion.getAttribute("nombre") + "','1', '" + request.getParameter("F_Origen") + "','" + Proyectos + "', curtime(), " + factorEmpaque + ", '" + ordenSuministro + "', " + idVolumetria + ")");
                //con.insertar("insert into tb_compraregistro values(0,CURDATE(),'" + Clave + "','" + lote + "','" + cadu + "','" + fecFab + "','" + Marca + "','" + claPro + "','" + CodBar + "','" + Tarimas + "','" + TCajas + "','" + Piezas + "','" + TarimasI + "','" + CajasxTI + "','" + Resto + "','" + Costo + "','" + IVAPro + "','" + MontoIva + "','" + F_Obser + "','" + request.getParameter("folioRemi") + "','" + request.getParameter("folio") + "','" + claPro + "','" + sesion.getAttribute("nombre") + "');");
//                con.insertar("insert into tb_pzcaja values (0,'" + claPro + "','" + Marca + "','" + request.getParameter("PzsxCC") + "','" + Clave + "')");
               con.insertar("insert into tb_cb values(0,'" + CodBar + "','" + Clave + "','" + lote + "','" + cadu + "','" + fecFab + "', '" + Marca + "',"+factorEmpaque+",'-')");
                //con.insertar("update tb_pedidoisem set F_Recibido = '1' where F_Clave = '" + Clave + "' and  ");
//               int folion = Integer.parseInt("folio");
//                correoConfirma.enviaCorreo(folion);
                con.cierraConexion();

                response.sendRedirect("hh/compraAuto3.jsp");
            }

            if (request.getParameter("accion").equals("confirmar")) {
                con.conectar();
                try {
                    ResultSet rset = con.consulta("select * from tb_pedido_sialss where F_NoCompra = '" + request.getParameter("folio") + "' and F_Recibido = '0'");
                    while (rset.next()) {
                        Calendar c1 = GregorianCalendar.getInstance();
                        String Tipo = "";
                        double Costo = 0.0, IVA = 0.0, Monto = 0.0, IVAPro = 0.0, MontoIva = 0.0;
                        String lote = request.getParameter("lot_" + rset.getString("F_IdIsem"));
                        String Clave = rset.getString("F_Clave");
                        String cadu = df2.format(df3.parse(request.getParameter("cad_" + rset.getString("F_IdIsem"))));
                        c1.setTime(df3.parse(request.getParameter("cad_" + rset.getString("F_IdIsem"))));
                        ResultSet rset_medica = con.consulta("SELECT F_TipMed,F_Costo FROM tb_medica WHERE F_ClaPro='" + Clave + "'");
                        while (rset_medica.next()) {
                            Tipo = rset_medica.getString("F_TipMed");
                            Costo = Double.parseDouble(rset_medica.getString("F_Costo"));
                            if (Tipo.equals("2504")) {
                                c1.add(Calendar.YEAR, -3);
                                IVA = 0.0;
                            } else {
                                c1.add(Calendar.YEAR, -5);
                                IVA = 0.16;
                            }
                        }

                        Calendar FecAct = GregorianCalendar.getInstance();
                        FecAct.setTime(new Date());
                        while (c1.after(FecAct)) {
                            c1.add(Calendar.YEAR, -1);
                        }
                        String fecFab = (df2.format(c1.getTime()));
                        String CodBar = request.getParameter("codbar_" + rset.getString("F_IdIsem"));
                        String Tarimas = request.getParameter("Tarimas_" + rset.getString("F_IdIsem"));
                        String Marca = request.getParameter("list_marca");
                        byte[] a = request.getParameter("Obser_" + rset.getString("F_IdIsem")).getBytes("ISO-8859-1");
                        String F_Obser = (new String(a, "UTF-8")).toUpperCase();

                        if (Tarimas.equals("")) {
                            Tarimas = "0";
                        }
                        String Cajas = request.getParameter("Cajas_" + rset.getString("F_IdIsem"));
                        if (Cajas.equals("")) {
                            Cajas = "0";
                        }
                        Cajas = Cajas.replace(",", "");
                        String Piezas = request.getParameter("Piezas_" + rset.getString("F_IdIsem"));
                        if (Piezas.equals("")) {
                            Piezas = "0";
                        }
                        Piezas = Piezas.replace(",", "");
                        String TarimasI = request.getParameter("TarimasI_" + rset.getString("F_IdIsem"));
                        if (TarimasI.equals("")) {
                            TarimasI = "0";
                        }
                        String CajasxTI = request.getParameter("CajasxTI_" + rset.getString("F_IdIsem"));
                        if (CajasxTI.equals("")) {
                            CajasxTI = "0";
                        }
                        String Resto = request.getParameter("Resto_" + rset.getString("F_IdIsem"));
                        if (Resto.equals("")) {
                            Resto = "0";
                        }
                        String factorEmpaque = request.getParameter("factorEmpaque_" + rset.getString("F_IdIsem"));
                        if (factorEmpaque.equals("")) {
                            factorEmpaque = "1";
                        }
                        IVAPro = (Double.parseDouble(Piezas) * Costo) * IVA;
                        Monto = Double.parseDouble(Piezas) * Costo;
                        MontoIva = Monto + IVAPro;
//                        con.insertar("insert into tb_compratemp values(0,CURDATE(),'" + Clave + "','" + lote + "','" + cadu + "','" + fecFab + "','1','" + rset.getString("F_Provee") + "','" + CodBar + "','" + Tarimas + "','" + Cajas + "','" + Piezas + "','" + TarimasI + "','" + CajasxTI + "','" + Resto + "','" + Costo + "','" + IVAPro + "','" + MontoIva + "','" + F_Obser + "','" + request.getParameter("folioRemi") + "','" + request.getParameter("folio") + "','" + rset.getString("F_Provee") + "','" + sesion.getAttribute("nombre") + "','1', '" + request.getParameter("F_Origen") + "')"
//                          con.insertar("insert into tb_compratemp values(0,CURDATE(),'" + Clave + "','" + lote + "','" + cadu + "','" + fecFab + "','1','" + rset.getString("F_Provee") + "','" + CodBar + "','" + Tarimas + "','" + Cajas + "','" + Piezas + "','" + TarimasI + "','" + CajasxTI + "','" + Resto + "','" + Costo + "','" + IVAPro + "','" + MontoIva + "','" + F_Obser + "','" + request.getParameter("folioRemi") + "','" + request.getParameter("folio") + "','" + rset.getString("F_Provee") + "','" + sesion.getAttribute("nombre") + "','1', '" + request.getParameter("F_Origen") + "',curtime(), "+factorEmpaque+")");
//                        con.insertar("insert into tb_compraregistro values(0,CURDATE(),'" + Clave + "','" + lote + "','" + cadu + "','" + fecFab + "','1','" + rset.getString("F_Provee") + "','" + CodBar + "','" + Tarimas + "','" + Cajas + "','" + Piezas + "','" + TarimasI + "','" + CajasxTI + "','" + Resto + "','" + Costo + "','" + IVAPro + "','" + MontoIva + "','" + F_Obser + "','" + request.getParameter("folioRemi") + "','" + request.getParameter("folio") + "','" + rset.getString("F_Provee") + "','" + sesion.getAttribute("nombre") + "')"
//                        );

                        con.insertar("update tb_pedido_sialss set F_Recibido = '1' where F_IdIsem = '" + rset.getString("F_IdIsem") + "' ");
                    }
                } catch (Exception e) {
                    System.out.println(e.getMessage());
                }
                con.cierraConexion();
                int F_IndCom = nuevo.Guardar((String) sesion.getAttribute("nombre"));
                sesion.setAttribute("folioRemi", "");
                //out.println("<script>window.open('reimpReporte.jsp?fol_gnkl=" + F_IndCom + "','_blank')</script>");
                //out.println("<script>window.open('reimp_marbete.jsp?fol_gnkl=" + F_IndCom + "','_blank')</script>");
                //correoConfirma.enviaCorreo(F_IndCom);
                //out.println("<script>window.location='Ubicaciones/Consultas.jsp'</script>");

                response.sendRedirect("hh/compraAuto3.jsp");
            }
        } catch (Exception e) {
            // Antes solo se imprimía el error y el usuario veía una pantalla en blanco (p. ej. al guardar el lote en una
            // base sin estatus_lote.sql). Ahora se registra y se avisa, regresando a la captura sin perder lo escrito.
            java.util.logging.Logger.getLogger(CompraAutomaticaHH.class.getName())
                    .log(java.util.logging.Level.SEVERE, "Entrada automática, acción " + request.getParameter("accion"), e);
            try {
                con.cierraConexion();
            } catch (Exception ignorada) {
                // la conexión pudo no abrirse
            }
            if (!response.isCommitted()) {
                String detalle = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
                String texto = ("No se pudo completar la operación. " + detalle)
                        .replace("\\", "\\\\").replace("'", "\\'").replace("\r", " ").replace("\n", " ").replace("</", "<\\/");
                response.resetBuffer();
                response.setContentType("text/html;charset=UTF-8");
                response.getWriter().println("<script>alert('" + texto + "'); history.back();</script>");
            }
        }
    }

    private Volumetria buildVolumetria(HttpServletRequest request) {
        try {
            Volumetria v = new Volumetria();
            String altoCaja = request.getParameter("altoCaja");
            v.setAltoCaja(Double.parseDouble(request.getParameter("altoCaja")));
            v.setAltoConcentrada(Double.parseDouble(request.getParameter("altoConcentrada")));
            v.setAltoPieza(Double.parseDouble(request.getParameter("altoPieza")));
            v.setAltoTarima(Double.parseDouble(request.getParameter("altoTarima")));
            v.setAnchoCaja(Double.parseDouble(request.getParameter("anchoCaja")));
            v.setAnchoConcentrada(Double.parseDouble(request.getParameter("anchoConcentrada")));
            v.setAnchoPieza(Double.parseDouble(request.getParameter("anchoPieza")));
            v.setAnchoTarima(Double.parseDouble(request.getParameter("anchoTarima")));
            v.setId(0);
            v.setLargoCaja(Double.parseDouble(request.getParameter("largoCaja")));
            v.setLargoConcentrada(Double.parseDouble(request.getParameter("largoConcentrada")));
            v.setLargoPieza(Double.parseDouble(request.getParameter("largoPieza")));
            v.setLargoTarima(Double.parseDouble(request.getParameter("largoTarima")));
            v.setPesoCaja(Double.parseDouble(request.getParameter("pesoCaja")));
            v.setPesoConcentrada(Double.parseDouble(request.getParameter("pesoConcentrada")));
            v.setPesoPieza(Double.parseDouble(request.getParameter("pesoPieza")));
            v.setPesoTarima(Double.parseDouble(request.getParameter("pesoTarima")));
            v.setUnidadPesoCaja(request.getParameter("unidadPesoCaja"));
            v.setUnidadPesoConcentrada(request.getParameter("unidadPesoConcentrada"));
            v.setUnidadPesoPieza(request.getParameter("unidadPesoPieza"));
            v.setUnidadPesoTarima(request.getParameter("unidadPesoTarima"));
            v.setUnidadVolCaja(request.getParameter("unidadVolCaja"));
            v.setUnidadVolConcentrada(request.getParameter("unidadVolConcentrada"));
            v.setUnidadVolPieza(request.getParameter("unidadVolPieza"));
            v.setUnidadVolTarima(request.getParameter("unidadVolTarima"));
            return v;
        } catch (Exception e) {
            return null;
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
