<%--
    Document   : CargaArchivoUbicaciones
    Created on : 21/12/2026
    Author     : sistemas_cedis
    Updated on : 21/12/2026
--%><%-- Carga de ubicaciones a tb_ubica (reglas en catalogos.Ubicaciones). Servlet /CargaArchivoUbicaciones (mx.medalfa.sialss.cargas.CargaArchivoServlet); pantalla común jspf/cargaArchivo.jspf. --%>
<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%
    HttpSession sesion = request.getSession();
    mx.medalfa.sialss.seguridad.Acceso menuAcceso = mx.medalfa.sialss.seguridad.PoliticaSesion.acceso(sesion);
    if (menuAcceso == null || sesion.getAttribute("nombre") == null) {
        response.sendRedirect(request.getContextPath() + "/indexalmacen.jsp");
        return;
    }
    if (!mx.medalfa.sialss.cargas.CargaArchivoServlet.autorizado(sesion, "/CargaArchivoUbicaciones")) {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        request.getRequestDispatcher("/sinPermiso.jsp").forward(request, response);
        return;
    }
    String tipo = (String) sesion.getAttribute("Tipo");
    String caPagina = "CargaArchivoUbicaciones";
    String caTitulo = "Carga de ubicaciones";
    String caDescripcion = "Sube el Excel con las ubicaciones nuevas del almacén: clave, tipo y bodega (obligatorios), descripción, estatus, clasificación, sección, letra, nivel, posición en el mapa y si es temporal. Tipo, bodega, estatus y clasificación aceptan número, nombre o número - nombre. Una clave ya registrada o repetida en el archivo se omite: para cambiar una ubicación use el Catálogo de Ubicaciones.";
    String caPlantilla = "La plantilla trae las columnas, un ejemplo, listas de tipo, bodega, estatus y clasificación, y las ubicaciones ya registradas.";
    String[] caColumnas = {"Renglón", "Clave", "Descripción", "Tipo", "Bodega", "Estatus", "Clasificación", "Sección", "Letra", "Nivel", "Temporal"};
%>
<!DOCTYPE html>
<html lang="es">
    <head>
        <meta charset="utf-8">
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <link href="css/bootstrap.css" rel="stylesheet">
        <title>SIALSS · Carga de ubicaciones</title>
    </head>
    <body>
        <%@include file="jspf/sialssBarra.jspf"%>
        <%@include file="jspf/menuSialss.jspf"%>
        <%@include file="jspf/cargaArchivo.jspf"%>
        <%@include file="jspf/piePagina.jspf" %>
    </body>
</html>