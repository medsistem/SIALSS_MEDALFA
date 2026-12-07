<%--
    Document   : CargaArchivoRedistribucion
    Created on : 07/12/2026
    Author     : sistemas_cedis
    Updated on : 07/12/2026
--%><%-- Carga de Redistribución: mueve lotes de ubicación por Excel con las reglas de Redistribución HH (un solo proyecto, sin
     cambiar de proyecto ni repetir la ubicación de salida). Servlet /CargaArchivoRedistribucion (mx.medalfa.sialss.cargas.CargaArchivoServlet,
     carga CargaRedistribucion); pantalla común jspf/cargaArchivo.jspf. --%>
<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%
    HttpSession sesion = request.getSession();
    mx.medalfa.sialss.seguridad.Acceso menuAcceso = mx.medalfa.sialss.seguridad.PoliticaSesion.acceso(sesion);
    if (menuAcceso == null || sesion.getAttribute("nombre") == null) {
        response.sendRedirect(request.getContextPath() + "/indexalmacen.jsp");
        return;
    }
    if (!mx.medalfa.sialss.cargas.CargaArchivoServlet.autorizado(sesion, "/CargaArchivoRedistribucion")) {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        request.getRequestDispatcher("/sinPermiso.jsp").forward(request, response);
        return;
    }
    String tipo = (String) sesion.getAttribute("Tipo");
    String caPagina = "CargaArchivoRedistribucion";
    String caTitulo = "Carga de redistribución";
    String caDescripcion = "Sube el Excel con los lotes que van a otra ubicación (proyecto, clave, lote, caducidad, ubicación actual, cantidad, ubicación nueva y motivo). Todo el archivo es de un solo proyecto: ningún lote cambia de proyecto ni puede quedar en la misma ubicación de la que sale. A merma, destrucción, cuarentena o resguardo escriba el motivo: queda en la observación del kardex.";
    String caPlantilla = "La plantilla trae las columnas, un ejemplo, el catálogo de proyectos y las reglas.";
    String[] caColumnas = {"Renglón", "Proyecto", "Clave", "Descripción", "Lote", "Caducidad", "Ubicación actual", "Cantidad", "Ubicación nueva", "Motivo"};
%>
<!DOCTYPE html>
<html lang="es">
    <head>
        <meta charset="utf-8">
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <link href="css/bootstrap.css" rel="stylesheet">
        <title>SIALSS · Carga de redistribución</title>
    </head>
    <body>
        <%@include file="jspf/sialssBarra.jspf"%>
        <%@include file="jspf/menuSialss.jspf"%>
        <%@include file="jspf/cargaArchivo.jspf"%>
        <%@include file="jspf/piePagina.jspf" %>
    </body>
</html>
