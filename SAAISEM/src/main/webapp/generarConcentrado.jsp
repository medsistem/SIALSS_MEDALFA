<%--
    Document   : generarConcentrado
    Created on : 21/12/2026
    Author     : sistemas_cedis
    Updated on : 23/12/2026
--%><%-- Almacén › PROCESAR › Generar Concentrado: por fecha de entrega, lo procesado en Procesar Farmacia (tb_unireq
     estatus 0) por clave contra la existencia; imprimir (PDF), exportar a Excel o enviar por correo.
     Servlet /GenerarConcentrado (mx.medalfa.sialss.procesar.ProcesarServlet). --%>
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
    if (!mx.medalfa.sialss.procesar.ProcesarServlet.permitido(sesion, mx.medalfa.sialss.procesar.ProcesarServlet.PAGINA_CONCENTRADO)) {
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
        <link href="css/sialss-procesar.css?v=2" rel="stylesheet">
        <title>SIALSS · Generar Concentrado</title>
    </head>
    <body>
        <%@include file="jspf/sialssBarra.jspf"%>
        <%@include file="jspf/menuSialss.jspf"%>
        <div class="container sialss-mr sialss-cat">
            <header class="sialss-cat__cabeza">
                <div>
                    <h1>Generar Concentrado</h1>
                    <p class="sialss-secundario">Requerimientos ya procesados en Procesar Farmacia y pendientes de remisionar, por fecha
                        de entrega (la ruta es el día del mes). Por cada fecha: imprimir el concentrado, exportarlo a Excel o
                        enviarlo por correo. La existencia es la suma de los lotes con existencia de cada clave.</p>
                </div>
                <div class="sialss-cat__acciones">
                    <a class="sialss-boton sialss-cat__salir" href="<%=request.getContextPath() + "/" + menuAcceso.menu%>">
                        <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2.2"
                             stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M15 4h3a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2h-3"/><path d="M10 17l-5-5 5-5"/><path d="M5 12h11"/></svg>
                        <span>Salir</span>
                    </a>
                </div>
            </header>

            <p class="sialss-mr__estado" id="gc-estado" role="status" aria-live="polite"></p>

            <section class="sialss-cat__lista" aria-labelledby="gc-titulo-fechas">
                <div class="sialss-cat__barra">
                    <h2 id="gc-titulo-fechas">Fechas de entrega <span class="sialss-cat__total" id="gc-total"></span></h2>
                    <button type="button" class="sialss-boton" id="gc-actualizar">Actualizar</button>
                </div>
                <div class="sialss-mr__desplaza" tabindex="0" aria-label="Fechas de entrega, con desplazamiento">
                    <table class="sialss-mr__tabla">
                        <caption class="sr-only">Fechas de entrega con requerimientos procesados</caption>
                        <thead><tr>
                            <th scope="col">Ruta</th><th scope="col">Fecha de entrega</th><th scope="col">Unidades</th>
                            <th scope="col">Claves</th><th scope="col">Piezas</th><th scope="col">Ver</th>
                            <th scope="col">Imprimir global</th><th scope="col">Exportar concentrado</th><th scope="col">Enviar concentrado</th>
                        </tr></thead>
                        <tbody id="gc-fechas"><tr><td colspan="9" class="sialss-mr__vacio">Cargando…</td></tr></tbody>
                    </table>
                </div>
            </section>

            <section class="sialss-pin__tarjeta sialss-pf__detalle" id="gc-envio" hidden aria-labelledby="gc-envio-titulo">
                <h2 id="gc-envio-titulo">Enviar concentrado</h2>
                <form id="gc-forma-envio" class="sialss-pf__correo" novalidate>
                    <label for="gc-correos" class="sr-only">Correos</label>
                    <input type="text" id="gc-correos" name="correos" autocomplete="email"
                           placeholder="correo@dominio.com, otro@dominio.com" aria-describedby="gc-correos-ayuda">
                    <button type="submit" class="sialss-boton sialss-boton--primario" id="gc-enviar">Enviar</button>
                    <button type="button" class="sialss-boton" id="gc-cancelar-envio">Cancelar</button>
                </form>
                <p class="sialss-pin__ayuda" id="gc-correos-ayuda">Hasta 10 correos, separados por coma. Se envía el concentrado en Excel adjunto.</p>
            </section>

            <section class="sialss-cat__lista sialss-pf__detalle" id="gc-detalle" hidden aria-labelledby="gc-titulo-detalle">
                <div class="sialss-cat__barra">
                    <h2 id="gc-titulo-detalle">Concentrado</h2>
                    <label class="sialss-cat__buscar">
                        <span class="sr-only">Buscar</span>
                        <input type="search" id="gc-buscar" placeholder="Buscar por clave o descripción" autocomplete="off">
                    </label>
                </div>
                <div class="sialss-mr__desplaza" tabindex="0" aria-label="Concentrado por clave, con desplazamiento">
                    <table class="sialss-mr__tabla">
                        <caption class="sr-only">Concentrado por clave, 50 por página</caption>
                        <thead><tr>
                            <th scope="col">Clave</th><th scope="col">Descripción</th><th scope="col">Presentación</th>
                            <th scope="col">Unidades</th><th scope="col">Requerido</th><th scope="col">Existencia</th><th scope="col">Faltante</th>
                        </tr></thead>
                        <tbody id="gc-renglones"></tbody>
                    </table>
                </div>
            </section>
        </div>

        <script src="<%=request.getContextPath()%>/js/sialss-tabla-paginada.js?v=1" defer></script>
        <script src="<%=request.getContextPath()%>/js/sialss-concentrado.js?v=1" defer
                data-url="<%=request.getContextPath()%>/GenerarConcentrado"
                data-token="<%=mx.medalfa.sialss.procesar.ProcesarServlet.token(sesion)%>"></script>
        <%@include file="jspf/piePagina.jspf" %>
    </body>
</html>
