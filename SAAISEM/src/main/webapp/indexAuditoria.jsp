<%--
    Document   : indexAuditoria
    Created on : 26/02/2025
    Author     : sistemas_cedis
    Updated on : 07/12/2026
--%><%-- Inicio de sesión de SIALSS Auditoría (servlet LoginAuditoria, tabla tb_usuarios, acceso ALMACEN, perfiles 28 AUDITORIA, 1 y 100). El diseño está en jspf/loginSialss.jspf. --%>
<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%
    String loginModulo = "Auditoría";
    String loginAccion = "LoginAuditoria";
    String loginCampo = "usuario";
%>
<%@include file="jspf/loginSialss.jspf" %>
