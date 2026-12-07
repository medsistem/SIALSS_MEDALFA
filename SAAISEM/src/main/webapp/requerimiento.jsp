<%--
    Document   : requerimiento
    Created on : 26/02/2025
    Author     : sistemas_cedis
    Updated on : 07/12/2026
--%><%-- Pantalla anterior de carga: se reemplazó por CargaArchivoRequerimiento.jsp (menú CARGA DE ARCHIVOS, mismo modelo que la carga de inventario:
     revisar todo el archivo y confirmar con contraseña). La versión anterior está en el historial de git. --%>
<%@page contentType="text/html" pageEncoding="UTF-8"%>
<% response.sendRedirect(request.getContextPath() + "/CargaArchivoRequerimiento.jsp"); %>
