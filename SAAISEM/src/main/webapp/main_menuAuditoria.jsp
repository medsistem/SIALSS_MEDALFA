<%--
    Document   : main_menuAuditoria
    Created on : 26/02/2025
    Author     : sistemas_cedis
    Updated on : 07/12/2026
--%><%@page import="java.sql.ResultSet"%>
<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@page import="conn.*" %>
<!DOCTYPE html>
<%java.text.DateFormat df = new java.text.SimpleDateFormat("yyyyMMddhhmmss"); %>
<%java.text.DateFormat df2 = new java.text.SimpleDateFormat("yyyy-MM-dd"); %>
<%java.text.DateFormat df3 = new java.text.SimpleDateFormat("dd/MM/yyyy"); %>
<%

    HttpSession sesion = request.getSession();
    String usua = "", tipo = "", nombre = "";
    if (sesion.getAttribute("Usuario") != null) {
       nombre = (String) sesion.getAttribute("nombre");
        usua = (String) sesion.getAttribute("Usuario");
        tipo = (String) sesion.getAttribute("Tipo");
    } else {
        response.sendRedirect("indexAuditoria.jsp");
    }
    ConectionDB con = new ConectionDB();
%>
<html>
    <head>
        <meta http-equiv="Content-Type" content="text/html; charset=UTF-8">
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <!-- Estilos CSS -->
        <link href="css/bootstrap.css" rel="stylesheet">
        <link rel="stylesheet" href="css/cupertino/jquery-ui-1.10.3.custom.css" />
        <!---->
        <title>SIALSS</title>
    </head>
    <body>
        <div class="container">

            <%@include file="jspf/menuPrincipalAuditoria.jspf" %>


            <%@include file="jspf/inicioBienvenida.jspf" %>
        </div>
        <%@include file="jspf/piePagina.jspf" %>
        <!-- 
        ================================================== -->
        <!-- Se coloca al final del documento para que cargue mas rapido -->
        <!-- Se debe de seguir ese orden al momento de llamar los JS -->
        <script src="js/jquery-1.9.1.js"></script>
        <script src="js/bootstrap.js"></script>
        <script src="js/jquery-ui-1.10.3.custom.js"></script>
        <script type="text/javascript">
            var showModal = false;
            <%if (tipo.equals("27")) {%> showModal = true; <%}%>
            $(window).on('load', function () {
                if (showModal) {
                    $('#myModal').modal('show');
                }
            });
        </script>


    </body>

</html>

