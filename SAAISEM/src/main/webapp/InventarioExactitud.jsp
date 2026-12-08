<%--
    Document   : InventarioExactitud
    Created on : 08/12/2026
    Author     : sistemas_cedis
    Updated on : 08/12/2026
--%><%-- Almacén › Inventario › Reporte de Exactitud: exactitud del inventario (lotes sin diferencia entre lotes
     contados), sobrantes y faltantes con importe, por inventario y por contador, con acta y Excel de cada inventario.
     Servlet /InventarioFisico (mx.medalfa.sialss.inventario.fisico). --%>
<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%
    HttpSession sesion = request.getSession();
    if (sesion.getAttribute("nombre") == null) {
        response.sendRedirect(request.getContextPath() + "/indexalmacen.jsp");
        return;
    }
    if (!mx.medalfa.sialss.inventario.fisico.InventarioServlet.autorizado(sesion, mx.medalfa.sialss.inventario.fisico.InventarioServlet.EXACTITUD)) {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        request.getRequestDispatcher("/sinPermiso.jsp").forward(request, response);
        return;
    }
    String tipo = (String) sesion.getAttribute("Tipo");
    request.setAttribute("catSinSalir", Boolean.TRUE);
    String catTitulo = "Reporte de Exactitud";
    String catDescripcion = "Exactitud de los inventarios: porcentaje de lotes contados sin diferencia, piezas e importe de sobrantes y faltantes, y la exactitud del primer conteo de cada contador.";
%>
<!DOCTYPE html>
<html lang="es">
    <head>
        <meta charset="utf-8">
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <link href="css/bootstrap.css" rel="stylesheet">
        <title>SIALSS · Reporte de Exactitud</title>
    </head>
    <body>
        <%@include file="jspf/catalogoEncabezado.jspf" %>
        <div class="container sialss-catv sialss-if">
            <form class="sialss-mr__barra" id="if-filtros">
                <div class="sialss-mr__campo">
                    <label for="if-desde">Creados del</label>
                    <input class="form-control" type="date" id="if-desde" required>
                </div>
                <div class="sialss-mr__campo">
                    <label for="if-hasta">al</label>
                    <input class="form-control" type="date" id="if-hasta" required>
                </div>
                <div class="sialss-mr__campo">
                    <button type="submit" class="sialss-boton sialss-boton--primario">Consultar</button>
                </div>
            </form>
            <p class="sialss-mr__estado" id="if-estado" role="status" aria-live="polite"></p>
            <div class="sialss-if__kpis" id="if-kpis"></div>

            <section class="sialss-if__tarjeta">
                <h2>Por inventario</h2>
                <div class="sialss-mr__desplaza">
                    <table class="sialss-mr__tabla">
                        <caption class="sr-only">Exactitud por inventario</caption>
                        <thead><tr><th scope="col">#</th><th scope="col">Descripción</th><th scope="col">Creado</th><th scope="col">Estado</th>
                                <th scope="col" class="sialss-if__num">Lotes contados</th><th scope="col" class="sialss-if__num">Exactitud</th>
                                <th scope="col" class="sialss-if__num">Sistema</th><th scope="col" class="sialss-if__num">Contado</th>
                                <th scope="col" class="sialss-if__num">Sobrante</th><th scope="col" class="sialss-if__num">Faltante</th>
                                <th scope="col">Documento</th><th scope="col">Ver</th></tr></thead>
                        <tbody id="if-inventarios"></tbody>
                    </table>
                </div>
            </section>

            <section class="sialss-if__tarjeta">
                <h2>Por contador (primer conteo)</h2>
                <p class="sialss-secundario">Lotes en los que el primer conteo coincidió con el valor final (después del segundo conteo, si lo hubo).</p>
                <div class="sialss-mr__desplaza">
                    <table class="sialss-mr__tabla">
                        <caption class="sr-only">Exactitud por contador</caption>
                        <thead><tr><th scope="col">Contador</th><th scope="col" class="sialss-if__num">Inventarios</th>
                                <th scope="col" class="sialss-if__num">Lotes contados</th><th scope="col" class="sialss-if__num">Acertados</th>
                                <th scope="col" class="sialss-if__num">Exactitud</th></tr></thead>
                        <tbody id="if-contadores"></tbody>
                    </table>
                </div>
            </section>
        </div>
        <div class="sialss-cargando" id="if-cargando" hidden>
            <img src="imagenes/carga%20info/sialss_cargando.gif" alt="Procesando">
        </div>
        <script src="<%=request.getContextPath()%>/js/inventario/inventarioFisico.js?v=1" defer data-ctx="<%=request.getContextPath()%>"
                data-token="<%=mx.medalfa.sialss.inventario.fisico.InventarioServlet.token(sesion)%>"></script>
        <script src="<%=request.getContextPath()%>/js/inventario/inventarioExactitud.js?v=1" defer></script>
        <%@include file="jspf/piePagina.jspf" %>
    </body>
</html>
