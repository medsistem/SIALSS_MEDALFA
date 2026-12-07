<%--
    Document   : SeleccionEmpresa
    Created on : 23/11/2026
    Author     : sistemas_cedis
    Updated on : 07/12/2026
--%><%-- Selección de empresa por proyecto: el logo de la empresa (tb_empresa.F_logo_empresa) sale en las remisiones y
     marbetes de ese proyecto. Servlet /SeleccionEmpresa (mx.medalfa.sialss.empresa). Requiere 10_empresa_por_proyecto.sql. --%>
<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%
    HttpSession sesion = request.getSession();
    if (sesion.getAttribute("nombre") == null) {
        response.sendRedirect(request.getContextPath() + "/indexalmacen.jsp");
        return;
    }
    if (!mx.medalfa.sialss.empresa.SeleccionEmpresaServlet.autorizado(sesion)) {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        request.getRequestDispatcher("/sinPermiso.jsp").forward(request, response);
        return;
    }
    String tipo = (String) sesion.getAttribute("Tipo");
    request.setAttribute("catSinSalir", Boolean.TRUE);
    String catTitulo = "Selección de empresa";
    String catDescripcion = "Elige la empresa de cada proyecto: su logo sale en las remisiones y en los marbetes (de compra, de cajas y manual) de ese proyecto, y en la barra superior de quien trabaja con ese proyecto (Usuario › Parámetro Facturación). Sin empresa se usa el logo de Medalfa.";
%>
<!DOCTYPE html>
<html lang="es">
    <head>
        <meta charset="utf-8">
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <link href="css/bootstrap.css" rel="stylesheet">
        <title>SIALSS · Selección de empresa</title>
    </head>
    <body>
        <%@include file="jspf/catalogoEncabezado.jspf" %>
        <div class="container sialss-catv sialss-emp">
            <p class="sialss-mr__estado" id="emp-estado" role="status" aria-live="polite"></p>

            <section aria-labelledby="emp-titulo-proy">
                <h2 class="sialss-etq__subtitulo" id="emp-titulo-proy">Empresa de cada proyecto</h2>
                <div class="sialss-mr__desplaza">
                    <table class="sialss-mr__tabla sialss-emp__tabla">
                        <caption class="sr-only">Proyectos y la empresa cuyo logo sale en sus documentos</caption>
                        <thead><tr><th scope="col">Id</th><th scope="col">Proyecto</th><th scope="col">Nomenclatura</th>
                                <th scope="col">Empresa</th><th scope="col">Logo en remisiones y marbetes</th></tr></thead>
                        <tbody id="emp-proyectos"><tr><td colspan="5" class="sialss-mr__vacio">Cargando…</td></tr></tbody>
                    </table>
                </div>
            </section>

            <section aria-labelledby="emp-titulo-emp">
                <h2 class="sialss-etq__subtitulo" id="emp-titulo-emp">Empresas registradas</h2>
                <p class="sialss-pin__ayuda">Del catálogo tb_empresa. Una empresa inactiva no se puede elegir.</p>
                <div class="sialss-emp__empresas" id="emp-empresas"></div>
            </section>
        </div>
        <script src="<%=request.getContextPath()%>/js/sialss-seleccion-empresa.js?v=3" defer data-ctx="<%=request.getContextPath()%>"
                data-token="<%=mx.medalfa.sialss.empresa.SeleccionEmpresaServlet.token(sesion)%>"></script>
        <%@include file="jspf/piePagina.jspf" %>
    </body>
</html>
