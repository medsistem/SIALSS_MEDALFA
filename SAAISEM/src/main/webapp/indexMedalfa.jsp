<%--
    Document   : indexMedalfa
    Created on : 26/02/2025
    Author     : sistemas_cedis
    Updated on : 07/12/2026
--%><%-- Inicio de sesión de SIALSS Compras desde el acceso Medalfa (servlet loginISEM, tabla tb_usuarios, acceso COMPRAS). El diseño está en jspf/loginSialss.jspf. --%>
<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%
    String loginModulo = "Compras";
    String loginAccion = "loginISEM";
    String loginCampo = "nombre";
%>
<%@include file="jspf/loginSialss.jspf" %>
