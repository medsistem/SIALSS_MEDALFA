<%--
    Document   : indexalmacen
    Created on : 26/02/2025
    Author     : sistemas_cedis
    Updated on : 07/12/2026
--%><%-- Inicio de sesión de SIALSS Almacén (servlet /login, tabla tb_usuarios, acceso ALMACEN). El diseño está en jspf/loginSialss.jspf. --%>
<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%
    String loginModulo = "Almacén";
    String loginAccion = "login";
    String loginCampo = "nombre";
%>
<%@include file="jspf/loginSialss.jspf" %>
