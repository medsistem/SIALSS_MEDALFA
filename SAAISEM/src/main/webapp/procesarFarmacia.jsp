<%--
    Document   : procesarFarmacia
    Created on : 21/12/2026
    Author     : sistemas_cedis
    Updated on : 21/12/2026
--%><%-- Almacén › PROCESAR › Procesar Farmacia: requerimientos cargados (tb_unireq estatus 6) o recibidos (5) que pasan a
     PROCESADO (0) para poder remisionarlos. Servlet /ProcesarFarmacia (mx.medalfa.sialss.procesar.ProcesarServlet). --%>
<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%
    HttpSession sesion = request.getSession();
    if (sesion.getAttribute("nombre") == null) {
        response.sendRedirect(request.getContextPath() + "/indexalmacen.jsp");
        return;
    }
    mx.medalfa.sialss.seguridad.Acceso menuAcceso = mx.medalfa.sialss.seguridad.PoliticaSesion.acceso(sesion);
    if (menuAcceso == null) {
        menuAcceso = mx.medalfa.sialss.seguridad.Acceso.ALMACEN;
    }
    if (!mx.medalfa.sialss.procesar.ProcesarServlet.permitido(sesion, mx.medalfa.sialss.procesar.ProcesarServlet.PAGINA_FARMACIA)) {
        response.sendRedirect(request.getContextPath() + "/" + menuAcceso.menu);
        return;
    }
    String tipo = (String) sesion.getAttribute("Tipo");
%>
<!DOCTYPE html>
<html lang="es">
    <head>
        <meta charset="utf-8">
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <link href="css/bootstrap.css" rel="stylesheet">
        <link href="css/sialss-procesar.css?v=1" rel="stylesheet">
        <title>SIALSS · Procesar Farmacia</title>
    </head>
    <body>
        <%@include file="jspf/sialssBarra.jspf"%>
        <%@include file="jspf/menuSialss.jspf"%>
        <div class="container sialss-mr sialss-cat">
            <header class="sialss-cat__cabeza">
                <div>
                    <h1>Procesar Farmacia</h1>
                    <p class="sialss-secundario">Requerimientos de las unidades por fecha de entrega y tipo de insumo. Los que están
                        <strong>CARGADO XLX</strong> (Carga de Requerimiento) o <strong>RECIBIDO</strong> se procesan con
                        el botón Procesar; solo lo <strong>PROCESADO</strong> se puede remisionar y sale en Generar Concentrado.</p>
                </div>
                <div class="sialss-cat__acciones">
                    <a class="sialss-boton sialss-cat__salir" href="<%=request.getContextPath() + "/" + menuAcceso.menu%>">
                        <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2.2"
                             stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M15 4h3a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2h-3"/><path d="M10 17l-5-5 5-5"/><path d="M5 12h11"/></svg>
                        <span>Salir</span>
                    </a>
                </div>
            </header>

            <form id="pf-filtros" class="sialss-pin__tarjeta sialss-pf__filtros" novalidate>
                <h2>Filtros</h2>
                <div class="sialss-pf__rejilla">
                    <div>
                        <label for="pf-estatus">Estatus</label>
                        <select id="pf-estatus" name="estatus">
                            <option value="PENDIENTES">Pendientes de procesar (cargado o recibido)</option>
                            <option value="PROCESADOS">Procesados (listos para remisionar)</option>
                            <option value="TODOS">Todos</option>
                        </select>
                    </div>
                    <div>
                        <label for="pf-unidad">Unidad</label>
                        <select id="pf-unidad" name="unidad"><option value="">Todas</option></select>
                    </div>
                    <div>
                        <label for="pf-entrega1">Fecha de entrega</label>
                        <div class="sialss-pf__rango">
                            <input type="date" id="pf-entrega1" name="entrega1" aria-label="Fecha de entrega desde">
                            <input type="date" id="pf-entrega2" name="entrega2" aria-label="Fecha de entrega hasta">
                        </div>
                    </div>
                    <div>
                        <label for="pf-carga1">Fecha de carga</label>
                        <div class="sialss-pf__rango">
                            <input type="date" id="pf-carga1" name="carga1" aria-label="Fecha de carga desde">
                            <input type="date" id="pf-carga2" name="carga2" aria-label="Fecha de carga hasta">
                        </div>
                    </div>
                </div>
                <div class="sialss-pf__botones">
                    <button type="submit" class="sialss-boton sialss-boton--primario" id="pf-mostrar">Mostrar</button>
                    <button type="button" class="sialss-boton" id="pf-limpiar">Limpiar filtros</button>
                </div>
            </form>

            <p class="sialss-mr__estado" id="pf-estado" role="status" aria-live="polite"></p>

            <section class="sialss-cat__lista" aria-labelledby="pf-titulo-lista">
                <div class="sialss-cat__barra">
                    <h2 id="pf-titulo-lista">Requerimientos <span class="sialss-cat__total" id="pf-total"></span></h2>
                </div>
                <div class="sialss-mr__desplaza" tabindex="0" aria-label="Requerimientos, con desplazamiento">
                    <table class="sialss-mr__tabla">
                        <caption class="sr-only">Requerimientos por unidad, fecha de entrega y tipo de insumo, 50 por página</caption>
                        <thead><tr>
                            <th scope="col">Unidad</th><th scope="col">Nombre</th><th scope="col">Tipo de unidad</th>
                            <th scope="col">Estatus</th><th scope="col">Fecha de carga</th><th scope="col">Claves</th>
                            <th scope="col">Piezas</th><th scope="col">Fecha de entrega</th><th scope="col">Insumo</th>
                            <th scope="col">Origen</th><th scope="col">Descargar</th><th scope="col">Procesar</th>
                        </tr></thead>
                        <tbody id="pf-registros"><tr><td colspan="12" class="sialss-mr__vacio">Cargando…</td></tr></tbody>
                    </table>
                </div>
            </section>
        </div>

        <div class="sialss-modal" id="pf-modal" hidden role="dialog" aria-modal="true" aria-labelledby="pf-modal-titulo">
            <div class="sialss-modal__caja">
                <div class="sialss-modal__cabeza">
                    <h2 class="sialss-modal__titulo" id="pf-modal-titulo">¿Procesar el requerimiento?</h2>
                    <button type="button" class="sialss-modal__cerrar" id="pf-modal-x" aria-label="Cerrar">&times;</button>
                </div>
                <div class="sialss-modal__cuerpo">
                    <p id="pf-modal-texto"></p>
                    <p class="sialss-pin__ayuda">Después de procesarlo ya se puede remisionar. Este paso no se deshace desde la pantalla.</p>
                </div>
                <div class="sialss-modal__pie">
                    <button type="button" class="sialss-boton" id="pf-modal-no">Cancelar</button>
                    <button type="button" class="sialss-boton sialss-boton--primario" id="pf-modal-si">Procesar</button>
                </div>
            </div>
        </div>

        <script src="<%=request.getContextPath()%>/js/sialss-tabla-paginada.js?v=1" defer></script>
        <script src="<%=request.getContextPath()%>/js/sialss-procesar-farmacia.js?v=2" defer
                data-url="<%=request.getContextPath()%>/ProcesarFarmacia"
                data-token="<%=mx.medalfa.sialss.procesar.ProcesarServlet.token(sesion)%>"></script>
        <%@include file="jspf/piePagina.jspf" %>
    </body>
</html>
