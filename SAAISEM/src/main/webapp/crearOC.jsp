<%--
    Document   : crearOC
    Created on : 14-jul-2014, 14:48:02
    Author     : sistemas_cedis
    Updated on : 07/12/2026
--%>

<%@page import="java.text.DecimalFormatSymbols"%>
<%@page import="java.text.DecimalFormat"%>
<%@page import="java.util.logging.Logger"%>
<%@page import="java.util.logging.Level"%>
<%@page import="java.sql.SQLException"%>
<!--%@page import="conn.ConectionDB_Linux"%-->
<%@page import="conn.ConectionDB"%>
<%@page import="ISEM.CapturaPedidos"%>
<%@page import="jakarta.servlet.http.HttpSession"%>
<%@page import="java.sql.ResultSet"%>
<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%
    DecimalFormat formatter = new DecimalFormat("#,###,###");
    DecimalFormat formNoCom = new DecimalFormat("000");
    DecimalFormatSymbols custom = new DecimalFormatSymbols();
    custom.setDecimalSeparator('.');
    custom.setGroupingSeparator(',');
    formatter.setDecimalFormatSymbols(custom);
    HttpSession sesion = request.getSession();
      request.setCharacterEncoding("UTF-8");
    response.setContentType("text/html;charset=UTF-8");
    ResultSet rset = null;
    String usua = "", tipo = "", IdUsu = "", Proyecto = "";
    if (sesion.getAttribute("nombre") != null) {
        usua = (String) sesion.getAttribute("nombre");
        IdUsu = (String) sesion.getAttribute("IdUsu");
        tipo = (String) sesion.getAttribute("Tipo");
        //Proyecto = (String) sesion.getAttribute("Proyecto");
    } else {
        response.sendRedirect("indexCompras.jsp");
    }
    ConectionDB con = new ConectionDB();
    try {
        con.conectar();
        rset = con.consulta("SELECT F_IdUsu, F_Usu, F_Pass, F_Nombre, F_Apellido, F_ApellidoM, F_Status, F_TipUsu, F_Proyecto FROM tb_usuarios WHERE F_Acceso = 'COMPRAS' AND F_Usu LIKE '%" + usua + "%' ");
        System.out.println(" rset = " + rset);
        if (rset.next()) {
            Proyecto = rset.getString(9);
        }
    } catch (Exception e) {
    }

    System.out.println("Proyecto = " + Proyecto + " / " + usua);
    con.cierraConexion();
%>

<!DOCTYPE html>
<html>
    <head>
        <meta http-equiv="Content-Type" content="text/html; charset=UTF-8">
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <title>SIALSS</title>
        <link href="css/bootstrap.css" rel="stylesheet">
        <link rel="shortcut icon"
              href="imagenes/system-settings-icon_31831.png" />
        <link href="css/select2.css" rel="stylesheet">

    </head>
    <body onload="focusLocus();
            SelectProve(FormBusca);">
        <div class="container">
            <%@include file="jspf/menuPrincipalCompra.jspf" %>
            <h4>Selecciona el proyecto</h4>
            <p class="sialss-secundario">Elige el proyecto de la nueva orden de compra.</p>
            <%-- Cuadrícula de proyectos (antes columnas con <br> entre ellas, que los acomodaban en escalera). --%>
            <div class="sialss-proyectos-oc">
                <%                    try {
                        con.conectar();
                        String Class = "", IdOC = "";
                        int Contar = 0, Ban = 0;
                        System.out.println("tipo: "+tipo);
                        if (tipo.equals("14")) {
                            System.out.println("entro nuevo usuario");
                            rset = con.consulta("SELECT F_Id, F_DesProy, F_Campo, F_NomOC, F_IdOC FROM tb_proyectos  WHERE F_Id IN (" + Proyecto + " ) ORDER BY F_DesProy ASC;");
                        } else {
                            System.out.println("entro usuario compras");
                            rset = con.consulta("SELECT F_Id, F_DesProy, F_Campo, F_NomOC, F_IdOC FROM tb_proyectos  WHERE F_Id IN (" + Proyecto + " ) ORDER BY F_DesProy ASC;");
                        }

                        while (rset.next()) {
                            Contar++;
                            IdOC = rset.getString(5);
                            if (Contar == 1) {
                                Class = "btn-info";
                            } else if (Contar == 2) {
                                Class = "btn-warning";
                            } else if (Contar == 3) {
                                Class = "btn-primary";
                            } else if (Contar == 4) {
                                Class = "btn-success";
                                Contar = 0;
                            }
                            if ((IdOC == null) || (IdOC == "")) {
                                Ban = 0;
                            } else {
                                Ban = 1;
                            }

                %>
                <a href="capturaMedalfaCosto.jsp?Proyecto=<%=rset.getString(1)%>&DesProyecto=<%=rset.getString(2)%>&Campo=<%=rset.getString(3)%>&NomOC=<%=rset.getString(4)%>&IdOC=<%=rset.getString(5)%>&Ban=<%=Ban%>" class="sialss-proyecto-oc">
                    <span class="sialss-proyecto-oc__nombre"><%=rset.getString(2)%></span>
                    <span class="sialss-proyecto-oc__accion">Crear orden de compra →</span>
                </a>
                <%if (Contar > 4) {
                                Contar = 0;
                            }
                        }

                    } catch (Exception e) {
                        Logger.getLogger("capturaMedalfa.jsp").log(Level.SEVERE, null, e);
                    } finally {
                        try {
                            con.cierraConexion();
                        } catch (SQLException ex) {
                            Logger.getLogger("capturaMedalfa.jsp").log(Level.SEVERE, null, ex);
                        }
                    }
                %>
            </div>
        </div>

        <%@include file="jspf/piePagina.jspf" %>
        <script src="js/jquery-2.1.4.min.js" type="text/javascript"></script>
        <script type="text/javascript" src="js/bootstrap.js"></script>
        <script src="js/jquery.alphanum.js" type="text/javascript"></script>
        <script src="js/select2.js" type="text/javascript"></script>
    </body>

</html>
