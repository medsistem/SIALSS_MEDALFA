<%--
    Document   : InventarioRevision
    Created on : 08/12/2026
    Author     : sistemas_cedis
    Updated on : 08/12/2026
--%><%-- Almacén › Inventario › Revisión y Ajuste de Inventario: comparativo sistema contra conteo, reconteo de
     ubicaciones, Excel, acta y ajuste (entrada 13 / salida 68) con permiso INV_AUTORIZA_AJUSTE, motivo y contraseña.
     Servlet /InventarioFisico (mx.medalfa.sialss.inventario.fisico). --%>
<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%
    HttpSession sesion = request.getSession();
    if (sesion.getAttribute("nombre") == null) {
        response.sendRedirect(request.getContextPath() + "/indexalmacen.jsp");
        return;
    }
    if (!mx.medalfa.sialss.inventario.fisico.InventarioServlet.autorizado(sesion, mx.medalfa.sialss.inventario.fisico.InventarioServlet.REVISION)) {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        request.getRequestDispatcher("/sinPermiso.jsp").forward(request, response);
        return;
    }
    String tipo = (String) sesion.getAttribute("Tipo");
    request.setAttribute("catSinSalir", Boolean.TRUE);
    String catTitulo = "Revisión y Ajuste de Inventario";
    String catDescripcion = "Compare la existencia congelada contra lo contado. Si una ubicación tuvo movimientos mientras se contaba, pida el reconteo. Cuando todo esté contado, quien tenga el permiso autoriza el ajuste con motivo y contraseña.";
    String ifInv = request.getParameter("id") == null ? "" : request.getParameter("id").replaceAll("[^0-9]", "");
%>
<!DOCTYPE html>
<html lang="es">
    <head>
        <meta charset="utf-8">
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <link href="css/bootstrap.css" rel="stylesheet">
        <title>SIALSS · Revisión y Ajuste de Inventario</title>
    </head>
    <body>
        <%@include file="jspf/catalogoEncabezado.jspf" %>
        <div class="container sialss-catv sialss-if" id="if-pagina" data-inventario="<%=ifInv%>">
            <section class="sialss-if__tarjeta">
                <div class="sialss-if__rejilla">
                    <div class="sialss-mr__campo sialss-if__ancho">
                        <label for="if-inventario">Inventario</label>
                        <select class="form-control" id="if-inventario"><option value="">Cargando…</option></select>
                    </div>
                    <div class="sialss-mr__campo">
                        <label class="sialss-if__check"><input type="checkbox" id="if-todos"> Ver también ajustados y cancelados</label>
                    </div>
                </div>
                <p class="sialss-mr__estado" id="if-estado" role="status" aria-live="polite"></p>
            </section>

            <div id="if-contenido" hidden>
                <div class="sialss-if__kpis" id="if-kpis"></div>
                <div class="sialss-mr__acciones">
                    <a class="sialss-boton" id="if-excel" href="#">Descargar Excel</a>
                    <a class="sialss-boton" id="if-acta" href="#" target="_blank" rel="noopener">Acta para imprimir</a>
                    <button type="button" class="sialss-boton sialss-boton--primario" id="if-ajustar">Autorizar ajuste</button>
                    <span class="sialss-mr__resumen" id="if-porque"></span>
                </div>

                <section class="sialss-if__tarjeta">
                    <h2>Ubicaciones</h2>
                    <div class="sialss-mr__acciones">
                        <button type="button" class="sialss-boton" id="if-reconteo">Pedir reconteo de las marcadas</button>
                        <label class="sialss-if__check"><input type="checkbox" id="if-solo-ubi"> Solo pendientes o con movimientos</label>
                    </div>
                    <div class="sialss-mr__desplaza">
                        <table class="sialss-mr__tabla">
                            <caption class="sr-only">Ubicaciones del inventario y su estado</caption>
                            <thead><tr><th scope="col"><input type="checkbox" id="if-marcar-todas" aria-label="Marcar todas"></th>
                                    <th scope="col">Ubicación</th><th scope="col">Estado</th><th scope="col">Contador asignado</th>
                                    <th scope="col">Primer conteo</th><th scope="col" class="sialss-if__num">Lotes</th><th scope="col">Movimientos</th></tr></thead>
                            <tbody id="if-ubicaciones"></tbody>
                        </table>
                    </div>
                </section>

                <section class="sialss-if__tarjeta">
                    <h2>Comparativo por lote</h2>
                    <div class="sialss-if__rejilla">
                        <div class="sialss-mr__campo">
                            <label for="if-buscar">Buscar</label>
                            <input class="form-control" id="if-buscar" placeholder="Clave, lote, ubicación…">
                        </div>
                        <div class="sialss-mr__campo">
                            <label class="sialss-if__check"><input type="checkbox" id="if-solo-dif" checked> Solo con diferencia</label>
                        </div>
                    </div>
                    <div class="sialss-mr__desplaza">
                        <table class="sialss-mr__tabla">
                            <caption class="sr-only">Sistema contra conteo por lote</caption>
                            <thead><tr><th scope="col">Ubicación</th><th scope="col">Clave</th><th scope="col">Lote</th><th scope="col">Caducidad</th>
                                    <th scope="col">Folio</th><th scope="col" class="sialss-if__num">Sistema</th><th scope="col" class="sialss-if__num">Conteo 1</th>
                                    <th scope="col" class="sialss-if__num">Conteo 2</th><th scope="col" class="sialss-if__num">Final</th>
                                    <th scope="col" class="sialss-if__num">Diferencia</th><th scope="col" class="sialss-if__num">Importe</th>
                                    <th scope="col">Nota</th></tr></thead>
                            <tbody id="if-renglones"></tbody>
                        </table>
                    </div>
                    <p class="sialss-mr__resumen" id="if-cuenta-renglones"></p>
                </section>
            </div>
        </div>

        <div class="sialss-modal" id="if-modal-ajuste" role="dialog" aria-modal="true" aria-labelledby="if-ajuste-titulo" hidden>
            <form class="sialss-modal__caja" id="if-form-ajuste" autocomplete="off">
                <div class="sialss-modal__cabeza">
                    <h2 class="sialss-modal__titulo" id="if-ajuste-titulo">Autorizar ajuste de inventario</h2>
                    <button type="button" class="sialss-modal__cerrar" data-cerrar aria-label="Cerrar">&times;</button>
                </div>
                <div class="sialss-modal__cuerpo">
                    <p id="if-ajuste-resumen"></p>
                    <label for="if-motivo">Motivo (5 a 200 letras; queda en el kardex)</label>
                    <textarea class="form-control" id="if-motivo" rows="2" maxlength="200" required></textarea>
                    <label for="if-contrasena" class="sialss-if__separa">Su contraseña o PIN</label>
                    <input class="form-control" id="if-contrasena" type="password" autocomplete="current-password" required>
                    <p class="sialss-rv__aviso" id="if-ajuste-error" role="alert"></p>
                </div>
                <div class="sialss-modal__pie">
                    <button type="button" class="sialss-boton" data-cerrar>Cancelar</button>
                    <button type="submit" class="sialss-boton sialss-boton--primario">Aplicar ajuste</button>
                </div>
            </form>
        </div>

        <div class="sialss-cargando" id="if-cargando" hidden>
            <img src="imagenes/carga%20info/sialss_cargando.gif" alt="Procesando">
        </div>
        <script src="<%=request.getContextPath()%>/js/inventario/inventarioFisico.js?v=1" defer data-ctx="<%=request.getContextPath()%>"
                data-token="<%=mx.medalfa.sialss.inventario.fisico.InventarioServlet.token(sesion)%>"></script>
        <script src="<%=request.getContextPath()%>/js/inventario/inventarioRevision.js?v=3" defer></script>
        <%@include file="jspf/piePagina.jspf" %>
    </body>
</html>
