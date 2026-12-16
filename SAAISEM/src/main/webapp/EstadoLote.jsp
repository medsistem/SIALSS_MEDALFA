<%--
    Document   : EstadoLote
    Created on : 01/12/2026
    Author     : sistemas_cedis
    Updated on : 16/12/2026
--%><%-- Estado de lote: cambia tb_lote.F_IdEstatus (VIGENTE, CUARENTENA, CADUCADO…; en equipos DISPONIBLE, MANTENIMIENTO…).
     Servlet /EstadoLote (mx.medalfa.sialss.inventario). Requiere despliegue/estatus_lote.sql y estatus_lote_surtible.sql. --%>
<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%
    HttpSession sesion = request.getSession();
    if (sesion.getAttribute("nombre") == null) {
        response.sendRedirect(request.getContextPath() + "/indexalmacen.jsp");
        return;
    }
    if (!mx.medalfa.sialss.inventario.EstadoLoteServlet.autorizado(sesion)) {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        request.getRequestDispatcher("/sinPermiso.jsp").forward(request, response);
        return;
    }
    String tipo = (String) sesion.getAttribute("Tipo");
    request.setAttribute("catSinSalir", Boolean.TRUE);
    String catTitulo = "Estado de lote";
    String catDescripcion = "Busca un lote por clave, lote o folio y cambia su estado. Los medicamentos entran como VIGENTE y los equipos como DISPONIBLE; aquí se registra después si pasa a cuarentena, caducado, merma, mantenimiento, etc. Un lote en un estado no surtible (cuarentena, retiro, rechazado, dañado…) no se puede remisionar hasta que se libere; al bloquearlo o liberarlo se pide el motivo y queda en el historial.";
%>
<!DOCTYPE html>
<html lang="es">
    <head>
        <meta charset="utf-8">
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <link href="css/bootstrap.css" rel="stylesheet">
        <title>SIALSS · Estado de lote</title>
    </head>
    <body>
        <%@include file="jspf/catalogoEncabezado.jspf" %>
        <div class="container sialss-catv">
            <form class="sialss-filtros" id="el-buscar" role="search">
                <div class="sialss-filtros__campo">
                    <label for="el-texto">Clave, lote o folio</label>
                    <input type="text" class="form-control" id="el-texto" maxlength="60" autocomplete="off" required
                           placeholder="Ejemplo: 010.000.0104.00 o el lote">
                </div>
                <div class="sialss-filtros__campo">
                    <button type="submit" class="btn btn-success">Buscar</button>
                </div>
            </form>
            <p class="sialss-mr__estado" id="el-estado" role="status" aria-live="polite"></p>
            <div class="sialss-mr__desplaza">
                <table class="sialss-mr__tabla">
                    <caption class="sr-only">Lotes encontrados y su estado</caption>
                    <thead><tr><th scope="col">Clave</th><th scope="col">Descripción</th><th scope="col">Lote</th>
                            <th scope="col">Caducidad</th><th scope="col">Folio</th><th scope="col">Ubicación</th>
                            <th scope="col">Existencia</th><th scope="col">Proyecto</th><th scope="col">Tipo</th>
                            <th scope="col">Estado del lote</th></tr></thead>
                    <tbody id="el-lotes"><tr><td colspan="10" class="sialss-mr__vacio">Escriba una clave, lote o folio y presione Buscar.</td></tr></tbody>
                </table>
            </div>
        </div>
        <script src="<%=request.getContextPath()%>/js/sialss-estado-lote.js?v=2" defer data-ctx="<%=request.getContextPath()%>"
                data-token="<%=mx.medalfa.sialss.inventario.EstadoLoteServlet.token(sesion)%>"></script>
        <%@include file="jspf/piePagina.jspf" %>
    </body>
</html>
