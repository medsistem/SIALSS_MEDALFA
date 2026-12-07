<%--
    Document   : CargaArchivoTransferencia
    Created on : 07/12/2026
    Author     : sistemas_cedis
    Updated on : 07/12/2026
--%><%-- Carga de Transferencia entre Proyectos: pasa lotes de un proyecto a otro por Excel con las reglas de la pantalla
     Transferencia entre Proyectos (folio de lote nuevo, clave en el catálogo del proyecto nuevo, motivo en el kardex).
     Servlet /CargaArchivoTransferencia (mx.medalfa.sialss.cargas.CargaArchivoServlet, carga CargaTransferencia);
     pantalla común jspf/cargaArchivo.jspf. --%>
<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%
    HttpSession sesion = request.getSession();
    mx.medalfa.sialss.seguridad.Acceso menuAcceso = mx.medalfa.sialss.seguridad.PoliticaSesion.acceso(sesion);
    if (menuAcceso == null || sesion.getAttribute("nombre") == null) {
        response.sendRedirect(request.getContextPath() + "/indexalmacen.jsp");
        return;
    }
    if (!mx.medalfa.sialss.cargas.CargaArchivoServlet.autorizado(sesion, "/CargaArchivoTransferencia")) {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        request.getRequestDispatcher("/sinPermiso.jsp").forward(request, response);
        return;
    }
    String tipo = (String) sesion.getAttribute("Tipo");
    String caPagina = "CargaArchivoTransferencia";
    String caTitulo = "Carga de transferencia entre proyectos";
    String caDescripcion = "Sube el Excel con los lotes que cambian de proyecto (proyecto actual, clave, lote, caducidad, ubicación actual, cantidad, proyecto nuevo, motivo y, si cambia, ubicación nueva). Cada lote recibe un folio de lote nuevo; la clave debe estar en el catálogo del proyecto nuevo y el motivo queda en la observación del kardex.";
    String caPlantilla = "La plantilla trae las columnas, un ejemplo, el catálogo de proyectos y las reglas.";
    String[] caColumnas = {"Renglón", "Clave", "Descripción", "Lote", "Caducidad", "De proyecto", "A proyecto", "Ubicación", "Cantidad", "Motivo"};
%>
<!DOCTYPE html>
<html lang="es">
    <head>
        <meta charset="utf-8">
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <link href="css/bootstrap.css" rel="stylesheet">
        <title>SIALSS · Carga de transferencia entre proyectos</title>
    </head>
    <body>
        <%@include file="jspf/sialssBarra.jspf"%>
        <%@include file="jspf/menuSialss.jspf"%>
        <%@include file="jspf/cargaArchivo.jspf"%>
        <%@include file="jspf/piePagina.jspf" %>
    </body>
</html>
