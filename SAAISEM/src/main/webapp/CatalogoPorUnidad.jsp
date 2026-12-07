<%--
    Document   : CatalogoPorUnidad
    Created on : 02/12/2026
    Author     : sistemas_cedis
    Updated on : 07/12/2026
--%><%-- Catálogo por unidad: asigna a cada unidad (tb_uniatn) las claves del catálogo general (tb_medica) que puede manejar.
     Guarda en tb_medicaunidad (despliegue/catalogo_unidad.sql). Servlet /CatalogoUnidad (mx.medalfa.sialss.catalogos). --%>
<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%
    HttpSession sesion = request.getSession();
    if (sesion.getAttribute("nombre") == null) {
        response.sendRedirect(request.getContextPath() + "/indexalmacen.jsp");
        return;
    }
    if (!mx.medalfa.sialss.catalogos.CatalogoUnidadServlet.autorizado(sesion)) {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        request.getRequestDispatcher("/sinPermiso.jsp").forward(request, response);
        return;
    }
    String tipo = (String) sesion.getAttribute("Tipo");
    request.setAttribute("catSinSalir", Boolean.TRUE);
    String catTitulo = "Catálogo por unidad";
    String catDescripcion = "Elige una unidad y marca las claves del catálogo general que maneja. Puedes asignar todo lo que coincide con la búsqueda, copiar el catálogo de otra unidad y poner una cantidad máxima por clave (0 = sin límite).";
%>
<!DOCTYPE html>
<html lang="es">
    <head>
        <meta charset="utf-8">
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <link href="css/bootstrap.css" rel="stylesheet">
        <title>SIALSS · Catálogo por unidad</title>
    </head>
    <body>
        <%@include file="jspf/catalogoEncabezado.jspf" %>
        <div class="container sialss-catv sialss-cu">
            <section class="panel panel-default">
                <div class="panel-body">
                    <div class="sialss-insumo__rejilla">
                        <div class="sialss-insumo__campo sialss-insumo__campo--doble">
                            <label for="cu-unidad">Unidad</label>
                            <select class="form-control" id="cu-unidad"><option value="">Cargando unidades…</option></select>
                        </div>
                        <div class="sialss-insumo__campo">
                            <span class="sialss-cu__etiqueta">Claves asignadas</span>
                            <strong class="sialss-cu__cifra" id="cu-asignadas">—</strong>
                        </div>
                        <div class="sialss-insumo__campo">
                            <label for="cu-origen">Copiar el catálogo de</label>
                            <div class="sialss-cu__fila">
                                <select class="form-control" id="cu-origen" disabled><option value="">Otra unidad…</option></select>
                                <button type="button" class="btn btn-default" id="cu-copiar" disabled>Copiar</button>
                            </div>
                        </div>
                    </div>
                </div>
            </section>

            <form class="sialss-filtros" id="cu-buscar" role="search">
                <div class="sialss-filtros__campo">
                    <label for="cu-texto">Clave o descripción</label>
                    <input type="text" class="form-control" id="cu-texto" maxlength="80" autocomplete="off" placeholder="Ejemplo: paracetamol o 0104">
                </div>
                <div class="sialss-filtros__campo">
                    <label for="cu-grupo">Catálogo</label>
                    <select class="form-control" id="cu-grupo">
                        <option value="MED">Medicamento y material de curación</option>
                        <option value="EQ">Equipos</option>
                        <option value="TODOS">Todos</option>
                    </select>
                </div>
                <div class="sialss-filtros__campo">
                    <label for="cu-ver">Mostrar</label>
                    <select class="form-control" id="cu-ver">
                        <option value="todas">Todas las claves</option>
                        <option value="asignadas">Solo asignadas a la unidad</option>
                        <option value="libres">Solo sin asignar</option>
                    </select>
                </div>
                <div class="sialss-filtros__campo">
                    <button type="submit" class="btn btn-success" id="cu-buscar-btn" disabled>Buscar</button>
                </div>
            </form>

            <div class="sialss-mr__acciones">
                <button type="button" class="btn btn-success" id="cu-asignar" disabled>Asignar seleccionadas</button>
                <button type="button" class="btn btn-default" id="cu-quitar" disabled>Quitar seleccionadas</button>
                <button type="button" class="btn btn-default" id="cu-asignar-filtro" disabled>Asignar todo lo encontrado</button>
                <span class="sialss-mr__resumen" id="cu-resumen"></span>
            </div>
            <p class="sialss-mr__estado" id="cu-estado" role="status" aria-live="polite"></p>
            <div class="sialss-mr__desplaza">
                <table class="sialss-mr__tabla">
                    <caption class="sr-only">Claves del catálogo general y si están asignadas a la unidad</caption>
                    <thead><tr>
                            <th scope="col"><input type="checkbox" id="cu-todas" aria-label="Seleccionar todas las claves de la página"></th>
                            <th scope="col">Clave</th><th scope="col">Clave SS</th><th scope="col">Descripción</th>
                            <th scope="col">Presentación</th><th scope="col">Tipo</th><th scope="col">En la unidad</th>
                            <th scope="col">Cantidad máxima</th></tr></thead>
                    <tbody id="cu-claves"><tr><td colspan="8" class="sialss-mr__vacio">Elija una unidad para ver su catálogo.</td></tr></tbody>
                </table>
            </div>
            <nav class="sialss-cu__paginas" aria-label="Páginas">
                <button type="button" class="btn btn-default btn-sm" id="cu-anterior" disabled>← Anterior</button>
                <span id="cu-pagina"></span>
                <button type="button" class="btn btn-default btn-sm" id="cu-siguiente" disabled>Siguiente →</button>
            </nav>
        </div>
        <style>
            .sialss-cu__etiqueta { font-size: 13.5px; font-weight: 600; color: var(--s-texto); }
            .sialss-cu__cifra { font-size: 26px; line-height: 34px; color: var(--s-turquesa-osc); }
            .sialss-cu__fila { display: flex; gap: 8px; }
            .sialss-cu__fila select { flex: 1 1 auto; min-width: 0; }
            .sialss-cu__paginas { display: flex; gap: 12px; align-items: center; justify-content: flex-end; margin: 12px 0 24px; }
            .sialss-cu .sialss-mr__tabla input[type=number] { width: 110px; }
            .sialss-cu .sialss-mr__tabla input[type=checkbox] { width: 18px; height: 18px; accent-color: var(--s-turquesa-osc); }
        </style>
        <script src="<%=request.getContextPath()%>/js/sialss-catalogo-unidad.js?v=1" defer data-ctx="<%=request.getContextPath()%>"
                data-token="<%=mx.medalfa.sialss.catalogos.CatalogoUnidadServlet.token(sesion)%>"></script>
        <%@include file="jspf/piePagina.jspf" %>
    </body>
</html>
