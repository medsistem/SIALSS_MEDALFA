<%--
    Document   : ProcesarRequeFarmacia
    Created on : 17/02/2014, 03:34:46 PM
    Author     : sistemas_cedis
    Updated on : 21/12/2026
--%><%-- Pantalla anterior: leía requerimiento_lodimed y requerimiento_entrega, que no existen en MDF. Desde el 21/12/2026
     Procesar Farmacia es procesarFarmacia.jsp (Almacén › PROCESAR, como SIALSS IMSS); esta dirección redirige ahí. --%>
<%@page contentType="text/html" pageEncoding="UTF-8"%><%
    response.sendRedirect(request.getContextPath() + "/procesarFarmacia.jsp");
%>
