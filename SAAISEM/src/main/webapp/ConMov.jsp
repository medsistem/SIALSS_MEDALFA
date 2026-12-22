<%--
    Document   : ConMov
    Created on : 17/02/2014, 03:34:46 PM
    Author     : sistemas_cedis
    Updated on : 22/12/2026
--%><%-- Conceptos de movimiento al inventario (tb_coninv) divididos por clave: Entradas 1 a 49, Salidas 50 a 100 y
     Movimientos 1000 en adelante (mx.medalfa.sialss.catalogos.ConceptosMovimiento). Servlet /ConceptosMovimiento. --%>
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
    if (!mx.medalfa.sialss.catalogos.ConceptosMovimientoServlet.permitido(sesion)) {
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
        <title>SIALSS · Conceptos de movimiento al inventario</title>
    </head>
    <body>
        <%@include file="jspf/sialssBarra.jspf"%>
        <%@include file="jspf/menuSialss.jspf"%>
        <div class="container sialss-mr sialss-cat">
            <header class="sialss-cat__cabeza">
                <div>
                    <h1>Conceptos de movimiento al inventario</h1>
                    <p class="sialss-secundario">Conceptos de tb_coninv divididos por clave: <strong>Entradas</strong> de la 1 a la 49,
                        <strong>Salidas</strong> de la 50 a la 100 y <strong>Movimientos</strong> de la 1000 en adelante.
                        Los conceptos no se modifican ni se borran, porque ya están en uso.</p>
                </div>
                <div class="sialss-cat__acciones">
                <a class="sialss-boton sialss-cat__salir" id="cm-salir" href="<%=request.getContextPath() + "/" + menuAcceso.menu%>">
                    <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2.2"
                         stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M15 4h3a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2h-3"/><path d="M10 17l-5-5 5-5"/><path d="M5 12h11"/></svg>
                    <span id="cm-salir-texto">Salir</span>
                </a>
                </div>
            </header>

            <p class="sialss-mr__estado" id="cm-estado" role="status" aria-live="polite"></p>

            <div class="sialss-cat__columnas">
                <form id="cm-forma" class="sialss-pin__tarjeta sialss-cat__alta" novalidate>
                    <h2>Nuevo concepto</h2>
                    <label for="cm-tipo">Tipo</label>
                    <select id="cm-tipo" name="tipo" required>
                        <option value="entradas">Entrada (1 a 49)</option>
                        <option value="salidas">Salida (50 a 100)</option>
                        <option value="movimientos">Movimiento (1000 en adelante)</option>
                    </select>
                    <label for="cm-clave">Clave</label>
                    <input type="text" id="cm-clave" name="clave" inputmode="numeric" maxlength="9" required autocomplete="off"
                           aria-describedby="cm-ayuda-clave">
                    <p class="sialss-pin__ayuda" id="cm-ayuda-clave">Se propone la primera clave libre del rango; puede cambiarla
                        dentro del mismo rango.</p>
                    <label for="cm-descripcion">Descripción</label>
                    <input type="text" id="cm-descripcion" name="descripcion" maxlength="60" required autocomplete="off"
                           class="sialss-cat__mayus" aria-describedby="cm-ayuda cm-aviso">
                    <p class="sialss-pin__ayuda" id="cm-ayuda">Hasta 60 caracteres; se guarda en mayúsculas.</p>
                    <p class="sialss-cat__aviso" id="cm-aviso" hidden></p>
                    <button type="submit" class="sialss-boton sialss-boton--primario sialss-boton--ancho" id="cm-guardar">Dar de alta</button>
                </form>

                <section class="sialss-cat__lista" aria-label="Conceptos registrados">
                    <div class="sialss-pestanas" role="tablist" aria-label="Tipo de concepto">
                        <button type="button" role="tab" id="cm-p-entradas" data-tipo="entradas" aria-selected="true" aria-controls="cm-panel">Entradas <span class="sialss-cat__total"></span></button>
                        <button type="button" role="tab" id="cm-p-salidas" data-tipo="salidas" aria-selected="false" aria-controls="cm-panel" tabindex="-1">Salidas <span class="sialss-cat__total"></span></button>
                        <button type="button" role="tab" id="cm-p-movimientos" data-tipo="movimientos" aria-selected="false" aria-controls="cm-panel" tabindex="-1">Movimientos <span class="sialss-cat__total"></span></button>
                        <button type="button" role="tab" id="cm-p-otros" data-tipo="otros" aria-selected="false" aria-controls="cm-panel" tabindex="-1" hidden>Fuera de rango <span class="sialss-cat__total"></span></button>
                    </div>
                    <div id="cm-panel" role="tabpanel" aria-labelledby="cm-p-entradas">
                        <div class="sialss-cat__barra">
                            <h2 id="cm-titulo-lista">Entradas <span class="sialss-secundario" id="cm-rango">(claves 1 a 49)</span></h2>
                            <label class="sialss-cat__buscar">
                                <span class="sr-only">Buscar</span>
                                <input type="search" id="cm-buscar" placeholder="Buscar por clave o descripción" autocomplete="off">
                            </label>
                        </div>
                        <div class="sialss-mr__desplaza" tabindex="0" aria-label="Conceptos del tipo elegido, con desplazamiento">
                            <table class="sialss-mr__tabla">
                                <caption class="sr-only">Conceptos de movimiento del tipo elegido, 50 por página</caption>
                                <thead><tr><th scope="col" class="sialss-cat__clave">Clave</th><th scope="col">Descripción</th></tr></thead>
                                <tbody id="cm-registros"><tr><td colspan="2" class="sialss-mr__vacio">Cargando…</td></tr></tbody>
                            </table>
                        </div>
                    </div>
                </section>
            </div>
        </div>
        <script src="<%=request.getContextPath()%>/js/sialss-tabla-paginada.js?v=1" defer></script>
        <script src="<%=request.getContextPath()%>/js/sialss-conceptos-movimiento.js?v=1" defer
                data-url="<%=request.getContextPath()%>/ConceptosMovimiento"
                data-token="<%=mx.medalfa.sialss.catalogos.CatalogosSimplesServlet.token(sesion)%>"></script>
        <%@include file="jspf/piePagina.jspf" %>
    </body>
</html>
