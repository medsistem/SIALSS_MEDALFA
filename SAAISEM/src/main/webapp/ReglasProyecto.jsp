<%--
    Document   : ReglasProyecto
    Created on : 16/12/2026
    Author     : sistemas_cedis
    Updated on : 16/12/2026
--%><%-- Reglas por proyecto: caducidad mínima al recibir, con y sin carta canje. Servlet /ReglasProyecto
     (mx.medalfa.sialss.reglas). Requiere proyecto_reglas.sql. --%>
<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%
    HttpSession sesion = request.getSession();
    if (sesion.getAttribute("nombre") == null) {
        response.sendRedirect(request.getContextPath() + "/indexalmacen.jsp");
        return;
    }
    if (!mx.medalfa.sialss.reglas.ReglasProyectoServlet.autorizado(sesion)) {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        request.getRequestDispatcher("/sinPermiso.jsp").forward(request, response);
        return;
    }
    String tipo = (String) sesion.getAttribute("Tipo");
    request.setAttribute("catSinSalir", Boolean.TRUE);
    String catTitulo = "Reglas por proyecto";
    String catDescripcion = "Caducidad mínima que debe tener un lote al recibirlo. Se cuenta desde el día de la captura y se revisa en la entrada manual, en la automática, al editar y al ingresar a existencias.";
%>
<!DOCTYPE html>
<html lang="es">
    <head>
        <meta charset="utf-8">
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <link href="css/bootstrap.css" rel="stylesheet">
        <title>SIALSS · Reglas por proyecto</title>
    </head>
    <body>
        <%@include file="jspf/catalogoEncabezado.jspf" %>
        <div class="container sialss-catv">
            <p class="sialss-mr__estado" id="reg-estado" role="status" aria-live="polite"></p>
            <div class="sialss-mr__desplaza">
                <table class="sialss-mr__tabla">
                    <caption class="sr-only">Proyectos y su caducidad mínima al recibir</caption>
                    <thead><tr><th scope="col">Id</th><th scope="col">Proyecto</th><th scope="col">Meses mínimos</th>
                            <th scope="col">Meses con carta canje</th><th scope="col">Último cambio</th><th scope="col">Guardar</th></tr></thead>
                    <tbody id="reg-proyectos"><tr><td colspan="6" class="sialss-mr__vacio">Cargando…</td></tr></tbody>
                </table>
            </div>
            <p class="sialss-pin__ayuda">Vacío: el proyecto no tiene mínimo propio. La carta canje se guarda en la sección de cartas de la entrada, con la misma clave y el mismo lote.</p>
        </div>
        <script src="<%=request.getContextPath()%>/js/sialss-reglas-proyecto.js?v=1" defer data-ctx="<%=request.getContextPath()%>"
                data-token="<%=mx.medalfa.sialss.reglas.ReglasProyectoServlet.token(sesion)%>"></script>
        <%@include file="jspf/piePagina.jspf" %>
    </body>
</html>
