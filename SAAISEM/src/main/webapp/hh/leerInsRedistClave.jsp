<%--
    Document   : leerInsRedistClave
    Created on : 26/02/2025
    Author     : sistemas_cedis
    Updated on : 07/12/2026
--%><%--
    Redistribución HH › Por clave de insumo. Antes: una clave a la vez y un lote por pantalla (ingCantRedist.jsp).
    Ahora: se agregan varias claves (autocompletar), se capturan cantidad y ubicación nueva de los lotes que se quieran,
    se juntan en "Movimientos por confirmar" y se confirman todos juntos (servlet /RedistribucionVarios,
    mx.medalfa.sialss.inventario.RedistribucionServlet). La ubicación nueva no puede ser la misma de la que sale ni de
    otro proyecto. Recibe ClaPro (regreso de ingCantRedist) y UbiAnt=PorUbicar (botón Por Ubicar de antes).
--%>
<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%
    HttpSession sesion = request.getSession();
    if (sesion.getAttribute("nombre") == null) {
        response.sendRedirect("../index.jsp");
        return;
    }
    if (!mx.medalfa.sialss.inventario.RedistribucionServlet.autorizado(sesion)) {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        request.getRequestDispatcher("/sinPermiso.jsp").forward(request, response);
        return;
    }
    String tipo = (String) sesion.getAttribute("Tipo");
    String rvToken = mx.medalfa.sialss.inventario.RedistribucionServlet.token(sesion);
    boolean rvExcel = mx.medalfa.sialss.cargas.CargaArchivoServlet.autorizado(sesion, "/CargaArchivoRedistribucion");
    String rvClave = request.getParameter("ClaPro") == null ? "" : request.getParameter("ClaPro").trim();
    if (rvClave.length() > 30) {
        rvClave = "";
    }
    boolean rvPorUbicar = "PorUbicar".equals(request.getParameter("UbiAnt"));
%>
<!DOCTYPE html>
<html lang="es">
    <head>
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <meta http-equiv="Content-Type" content="text/html; charset=UTF-8">
        <link href="../css/bootstrap.css" rel="stylesheet">
        <link rel="stylesheet" href="../css/cupertino/jquery-ui-1.10.3.custom.css" />
        <link href="../css/sweetalert.css" rel="stylesheet" type="text/css"/>
        <title>SIALSS · Redistribución HH</title>
    </head>
    <body>
        <div class="container" id="rv-pagina" data-url="../RedistribucionVarios"
             data-token="<%=mx.medalfa.sialss.seguridad.Html.escapar(rvToken)%>"
             data-clave="<%=mx.medalfa.sialss.seguridad.Html.escapar(rvClave)%>"
             data-por-ubicar="<%=rvPorUbicar%>">
            <%@include file="../jspf/menuPrincipal.jspf" %>

            <h4>Redistribución HH</h4>
            <p class="sialss-opciones__desc">Agregue una o varias claves, capture la cantidad y la ubicación nueva de cada lote que va a mover, revise la lista y confirme todos los movimientos juntos.</p>

            <div class="sialss-rv__acciones">
                <a class="btn btn-default" href="insumoNuevoRedist.jsp">Regresar</a>
                <button class="btn btn-success" type="button" id="rv-por-ubicar">Por Ubicar</button>
                <% if (rvExcel) { %>
                <a class="btn btn-default" href="../CargaArchivoRedistribucion.jsp"><span class="glyphicon glyphicon-upload" aria-hidden="true"></span> Carga por Excel</a>
                <% } %>
            </div>

            <fieldset class="sialss-insumo__grupo">
                <legend>Claves a mover</legend>
                <div class="sialss-insumo__rejilla">
                    <div class="sialss-insumo__campo sialss-insumo__campo--ancho">
                        <label for="rv-clave">Clave del insumo o lote</label>
                        <div class="sialss-rv__buscar">
                            <input class="form-control" id="rv-clave" autocomplete="off" maxlength="30" autofocus
                                   placeholder="Escriba la clave o parte de la descripción y elíjala de la lista" />
                            <button class="btn btn-success" type="button" id="rv-agregar-clave">Agregar clave</button>
                        </div>
                        <p class="sialss-rv__aviso" id="rv-aviso-clave" role="status"></p>
                    </div>
                </div>
                <ul class="sialss-rv__claves" id="rv-claves" aria-label="Claves elegidas"></ul>
            </fieldset>

            <h4>Insumos Médicos</h4>
            <div class="sialss-insumo__rejilla">
                <div class="sialss-insumo__campo">
                    <label for="rv-filtro">Buscar en la tabla</label>
                    <input class="form-control" id="rv-filtro" placeholder="Proyecto, lote, ubicación…" />
                </div>
            </div>
            <div class="sialss-rv__tabla">
                <table class="table table-striped table-bordered table-condensed" id="rv-lotes">
                    <thead>
                        <tr>
                            <th scope="col">Proyecto</th>
                            <th scope="col">Clave</th>
                            <th scope="col">Lote</th>
                            <th scope="col">Caducidad</th>
                            <th scope="col">Ubicación</th>
                            <th scope="col" class="sialss-rv__num">Existencia</th>
                            <th scope="col" class="sialss-rv__num">Disponible</th>
                            <th scope="col">Origen</th>
                            <th scope="col">Cantidad a mover</th>
                            <th scope="col">Ubicación nueva</th>
                            <th scope="col">Acción</th>
                        </tr>
                    </thead>
                    <tbody id="rv-lotes-cuerpo">
                        <tr><td colspan="11" class="sialss-rv__vacio">Agregue una clave para ver sus lotes.</td></tr>
                    </tbody>
                </table>
            </div>

            <h4>Movimientos por confirmar</h4>
            <div id="rv-estado" role="status" aria-live="polite"></div>
            <div class="sialss-rv__tabla">
                <table class="table table-striped table-bordered table-condensed" id="rv-lista">
                    <thead>
                        <tr>
                            <th scope="col">#</th>
                            <th scope="col">Proyecto</th>
                            <th scope="col">Clave</th>
                            <th scope="col">Lote</th>
                            <th scope="col">Caducidad</th>
                            <th scope="col">Sale de</th>
                            <th scope="col">Va a</th>
                            <th scope="col" class="sialss-rv__num">Cantidad</th>
                            <th scope="col">Quitar</th>
                        </tr>
                    </thead>
                    <tbody id="rv-lista-cuerpo"></tbody>
                </table>
            </div>
            <div class="sialss-rv__pie">
                <span class="sialss-rv__total" id="rv-total"></span>
                <span>
                    <button class="btn btn-default" type="button" id="rv-vaciar">Vaciar lista</button>
                    <button class="btn btn-success btn-lg" type="button" id="rv-confirmar">Confirmar movimientos</button>
                </span>
            </div>
        </div>

        <%@include file="../jspf/piePagina.jspf" %>
        <div class="sialss-cargando" id="rv-cargando" hidden>
            <img src="../imagenes/carga%20info/sialss_cargando.gif" alt="Procesando">
        </div>
    </body>
    <script src="../js/jquery-1.9.1.js"></script>
    <script src="../js/bootstrap.js"></script>
    <script src="../js/jquery-ui-1.10.3.custom.js"></script>
    <script src="../js/sweetalert.min.js" type="text/javascript"></script>
    <script src="../js/redistrubucion/redistribucionVarios.js?v=3"></script>
</html>
