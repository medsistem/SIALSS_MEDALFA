<%--
    Document   : insumoNuevoRedist
    Created on : 6/10/2014, 10:49:37 AM
    Author     : sistemas_cedis
    Updated on : 07/12/2026
--%>
<%@page import="java.text.DecimalFormatSymbols"%>
<%@page import="java.text.DecimalFormat"%>
<%@page import="java.sql.ResultSet"%>
<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@page import="conn.*" %>
<!DOCTYPE html>
<%java.text.DateFormat df = new java.text.SimpleDateFormat("yyyyMMddhhmmss"); %>
<%java.text.DateFormat df2 = new java.text.SimpleDateFormat("yyyy-MM-dd"); %>
<%java.text.DateFormat df3 = new java.text.SimpleDateFormat("dd/MM/yyyy"); %>
<%
    DecimalFormat formatter = new DecimalFormat("#,###,###");
    DecimalFormatSymbols custom = new DecimalFormatSymbols();
    custom.setDecimalSeparator('.');
    custom.setGroupingSeparator(',');
    formatter.setDecimalFormatSymbols(custom);
    HttpSession sesion = request.getSession();
    String usua = "";
    String tipo = "";
    if (sesion.getAttribute("nombre") != null) {
        usua = (String) sesion.getAttribute("nombre");
        tipo = (String) sesion.getAttribute("Tipo");
    } else {
        response.sendRedirect("../index.jsp");
    }
    ConectionDB con = new ConectionDB();
%>
<html>
    <head>
        <!-- Estilos CSS -->
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <link href="../css/bootstrap.css" rel="stylesheet">
        <link href="../css/datepicker3.css" rel="stylesheet">
        <link rel="stylesheet" href="../css/cupertino/jquery-ui-1.10.3.custom.css" />
        <!---->
        <meta http-equiv="Content-Type" content="text/html; charset=UTF-8">
        <title>SIALSS</title>
    </head>
    <body>
        <div class="container">
            <%@include file="../jspf/menuPrincipal.jspf" %>

            <h4>Redistribución</h4>
            <p class="sialss-opciones__desc">Elija cómo localizar el insumo que va a mover a otra ubicación.</p>
            <%-- Opciones como tarjetas alineadas (css: .sialss-opciones). Formularios, campos y destinos sin cambios. --%>
            <div class="sialss-opciones">
                <form action="leerInsRedist.jsp" method="post">
                    <input name="UbiAnt" value="1" class="hidden">
                    <button type="submit" class="sialss-opcion">
                        <span class="sialss-opcion__icono" aria-hidden="true"><span class="glyphicon glyphicon-import"></span></span>
                        <span class="sialss-opcion__texto">
                            <span class="sialss-opcion__titulo">Insumo recién ingresado</span>
                            <span class="sialss-opcion__ayuda">Leer el código de barras del insumo que acaba de entrar y aún está en la ubicación de ingreso.</span>
                        </span>
                        <span class="sialss-opcion__flecha glyphicon glyphicon-chevron-right" aria-hidden="true"></span>
                    </button>
                </form>
                <!--a class="btn btn-block btn-success btn-lg" href="ubiAntRedist.jsp">Insumo Ya Ubicado</a-->
                <a class="sialss-opcion" href="leerInsRedistCBUbica.jsp">
                        <span class="sialss-opcion__icono" aria-hidden="true"><span class="glyphicon glyphicon-map-marker"></span></span>
                        <span class="sialss-opcion__texto">
                            <span class="sialss-opcion__titulo">Insumo ya ubicado</span>
                            <span class="sialss-opcion__ayuda">Buscar por la ubicación actual (nombre o código de barras) y elegir el lote a mover.</span>
                        </span>
                        <span class="sialss-opcion__flecha glyphicon glyphicon-chevron-right" aria-hidden="true"></span>
                </a>
                <form action="leerInsRedistClave.jsp" method="post">
                    <input name="UbiAnt" value="1" class="hidden">
                    <button type="submit" class="sialss-opcion sialss-opcion--aviso">
                        <span class="sialss-opcion__icono" aria-hidden="true"><span class="glyphicon glyphicon-search"></span></span>
                        <span class="sialss-opcion__texto">
                            <span class="sialss-opcion__titulo">Por clave de insumo</span>
                            <span class="sialss-opcion__ayuda">Buscar todos los lotes de una clave o un lote, en cualquier ubicación.</span>
                        </span>
                        <span class="sialss-opcion__flecha glyphicon glyphicon-chevron-right" aria-hidden="true"></span>
                    </button>
                </form>
            </div>
        </div>

        <%@include file="../jspf/piePagina.jspf" %>
    </body>
    <!-- 
================================================== -->
    <!-- Se coloca al final del documento para que cargue mas rapido -->
    <!-- Se debe de seguir ese orden al momento de llamar los JS -->

    <script src="../js/jquery-1.9.1.js"></script>
    <script src="../js/bootstrap.js"></script>
    <script src="../js/jquery-ui-1.10.3.custom.js"></script>
    <script src="../js/bootstrap-datepicker.js"></script>
</html>
