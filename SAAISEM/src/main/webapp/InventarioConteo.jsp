<%--
    Document   : InventarioConteo
    Created on : 08/12/2026
    Author     : sistemas_cedis
    Updated on : 08/12/2026
--%><%-- Almacén › Inventario › Captura de Conteo: conteo a ciegas por ubicación (handheld o lector). El contador escanea
     la ubicación, luego cada lote (código de barras, lote, clave o folio) y su cantidad, y termina la ubicación. No ve
     la existencia del sistema. Servlet /InventarioFisico (mx.medalfa.sialss.inventario.fisico). --%>
<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%
    HttpSession sesion = request.getSession();
    if (sesion.getAttribute("nombre") == null) {
        response.sendRedirect(request.getContextPath() + "/indexalmacen.jsp");
        return;
    }
    if (!mx.medalfa.sialss.inventario.fisico.InventarioServlet.autorizado(sesion, mx.medalfa.sialss.inventario.fisico.InventarioServlet.CONTEO)) {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        request.getRequestDispatcher("/sinPermiso.jsp").forward(request, response);
        return;
    }
    String tipo = (String) sesion.getAttribute("Tipo");
    request.setAttribute("catSinSalir", Boolean.TRUE);
    String catTitulo = "Captura de Conteo";
    String catDescripcion = "Elija el inventario, escanee la ubicación y luego cada lote con su cantidad. El conteo es a ciegas: no se muestra la existencia del sistema. Al terminar la ubicación, lo que no se contó vale cero.";
%>
<!DOCTYPE html>
<html lang="es">
    <head>
        <meta charset="utf-8">
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <link href="css/bootstrap.css" rel="stylesheet">
        <title>SIALSS · Captura de Conteo</title>
    </head>
    <body>
        <%@include file="jspf/catalogoEncabezado.jspf" %>
        <div class="container sialss-catv sialss-if sialss-if--conteo">
            <section class="sialss-if__tarjeta">
                <div class="sialss-if__rejilla">
                    <div class="sialss-mr__campo sialss-if__ancho">
                        <label for="if-inventario">Inventario</label>
                        <select class="form-control" id="if-inventario"><option value="">Cargando…</option></select>
                    </div>
                </div>
                <p class="sialss-mr__estado" id="if-estado" role="status" aria-live="polite"></p>
                <div id="if-pendientes-caja" hidden>
                    <h2 class="sialss-if__subtitulo">Ubicaciones por contar <span id="if-num-pendientes"></span></h2>
                    <ul class="sialss-if__ubicaciones" id="if-pendientes" aria-label="Ubicaciones por contar"></ul>
                </div>
            </section>

            <section class="sialss-if__tarjeta" id="if-captura" hidden>
                <form id="if-form-ubicacion" autocomplete="off" class="sialss-if__escaneo">
                    <label for="if-ubicacion">1. Escanee la ubicación</label>
                    <div class="sialss-rv__buscar">
                        <input class="form-control input-lg" id="if-ubicacion" maxlength="40" placeholder="Código de la ubicación">
                        <button class="sialss-boton sialss-boton--primario" type="submit">Abrir</button>
                    </div>
                </form>
                <div id="if-en-ubicacion" hidden>
                    <p class="sialss-if__actual" id="if-actual"></p>
                    <form id="if-form-lote" autocomplete="off" class="sialss-if__escaneo">
                        <label for="if-lote">2. Escanee el lote (código de barras, lote, clave o folio)</label>
                        <div class="sialss-rv__buscar">
                            <input class="form-control input-lg" id="if-lote" maxlength="60" placeholder="Código de barras o lote">
                            <button class="sialss-boton" type="submit">Buscar</button>
                        </div>
                    </form>
                    <ul class="sialss-if__opciones" id="if-opciones" aria-label="Lotes encontrados"></ul>
                    <form id="if-form-cantidad" autocomplete="off" class="sialss-if__escaneo" hidden>
                        <p class="sialss-if__elegido" id="if-elegido"></p>
                        <label for="if-cantidad">3. Piezas contadas</label>
                        <div class="sialss-rv__buscar">
                            <input class="form-control input-lg" id="if-cantidad" type="number" min="0" max="9999999" inputmode="numeric">
                            <button class="sialss-boton sialss-boton--primario" type="submit">Agregar</button>
                        </div>
                    </form>
                    <h2 class="sialss-if__subtitulo">Contado en esta ubicación</h2>
                    <div class="sialss-mr__desplaza">
                        <table class="sialss-mr__tabla">
                            <caption class="sr-only">Lotes contados en la ubicación</caption>
                            <thead><tr><th scope="col">Clave</th><th scope="col">Lote</th><th scope="col">Caducidad</th>
                                    <th scope="col">Folio</th><th scope="col">Piezas</th><th scope="col">Quitar</th></tr></thead>
                            <tbody id="if-contado"></tbody>
                        </table>
                    </div>
                    <div class="sialss-mr__acciones sialss-if__pie">
                        <span class="sialss-mr__resumen" id="if-total"></span>
                        <span>
                            <button type="button" class="sialss-boton" id="if-salir-ubicacion">Dejar para después</button>
                            <button type="button" class="sialss-boton sialss-boton--primario" id="if-terminar">Terminar ubicación</button>
                        </span>
                    </div>
                </div>
            </section>
        </div>
        <div class="sialss-cargando" id="if-cargando" hidden>
            <img src="imagenes/carga%20info/sialss_cargando.gif" alt="Procesando">
        </div>
        <script src="<%=request.getContextPath()%>/js/inventario/inventarioFisico.js?v=1" defer data-ctx="<%=request.getContextPath()%>"
                data-token="<%=mx.medalfa.sialss.inventario.fisico.InventarioServlet.token(sesion)%>"></script>
        <script src="<%=request.getContextPath()%>/js/inventario/inventarioConteo.js?v=1" defer></script>
        <%@include file="jspf/piePagina.jspf" %>
    </body>
</html>
