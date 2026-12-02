<%-- Catálogo de equipos: misma pantalla que medicamento.jsp, solo con los tipos distintos de medicamento (2504) y
     material de curación (2505). El permiso lo da la opción del menú catalogoEquipos.jsp. --%>
<%@page contentType="text/html" pageEncoding="UTF-8"%>
<% request.setAttribute("catalogoVista", "EQUIPOS"); %>
<jsp:forward page="medicamento.jsp"/>
