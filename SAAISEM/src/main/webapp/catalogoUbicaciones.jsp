<%--
    Document   : catalogoUbicaciones
    Created on : 21/12/2026
    Author     : sistemas_cedis
    Updated on : 21/12/2026
--%><%-- Catálogo de ubicaciones (tb_ubica): consulta, alta y modificación (la clave no cambia y nada se borra).
     Servlet /CatalogoUbicaciones (mx.medalfa.sialss.catalogos.UbicacionesServlet); reglas en catalogos.Ubicaciones.
     Ver y capturar: quien tiene "Catálogo de Ubicaciones" en su menú. --%>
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
    if (!mx.medalfa.sialss.catalogos.UbicacionesServlet.permitido(sesion)) {
        response.sendRedirect(request.getContextPath() + "/" + menuAcceso.menu);
        return;
    }
    String tipo = (String) sesion.getAttribute("Tipo");
    boolean conCarga = mx.medalfa.sialss.menu.MenuSialss.tieneOpcion(menuAcceso, mx.medalfa.sialss.seguridad.PoliticaSesion.perfil(sesion),
            mx.medalfa.sialss.menu.MenuSialss.idUsuario(sesion.getAttribute("IdUsu")), "CargaArchivoUbicaciones.jsp");
%>
<!DOCTYPE html>
<html lang="es">
    <head>
        <meta charset="utf-8">
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <link href="css/bootstrap.css" rel="stylesheet">
        <link href="<%=request.getContextPath()%>/css/sialss-ubicaciones.css?v=2" rel="stylesheet">
        <title>SIALSS · Catálogo de ubicaciones</title>
    </head>
    <body>
        <%@include file="jspf/sialssBarra.jspf"%>
        <%@include file="jspf/menuSialss.jspf"%>
        <div class="container sialss-mr sialss-cat sialss-ub">
            <header class="sialss-cat__cabeza">
                <div>
                    <h1>Catálogo de ubicaciones</h1>
                    <p class="sialss-secundario">Ubicaciones del almacén (tb_ubica). Busque antes de dar de alta: la clave no se repite.
                        Para modificar, elija la ubicación en la lista. La clave no se cambia y las ubicaciones no se borran,
                        porque las usan los lotes, el kardex y las remisiones: para dejar de usar una, cambie su estatus a SUSPENDIDO.</p>
                </div>
                <div class="sialss-cat__acciones">
                <% if (conCarga) { %>
                <a class="sialss-boton sialss-cat__carga" href="<%=request.getContextPath()%>/CargaArchivoUbicaciones.jsp" title="Ir al módulo Carga de Archivos">
                    <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2.2"
                         stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M12 15V3"/><path d="M7 8l5-5 5 5"/><path d="M4 15v4a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-4"/></svg>
                    <span>Carga por Excel</span>
                </a>
                <% } %>
                <a class="sialss-boton sialss-cat__salir" id="ub-salir" href="<%=request.getContextPath() + "/" + menuAcceso.menu%>">
                    <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2.2"
                         stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M15 4h3a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2h-3"/><path d="M10 17l-5-5 5-5"/><path d="M5 12h11"/></svg>
                    <span id="ub-salir-texto">Salir</span>
                </a>
                </div>
            </header>

            <p class="sialss-mr__estado" id="ub-estado" role="status" aria-live="polite"></p>

            <div class="sialss-cat__columnas">
                <form id="ub-forma" class="sialss-pin__tarjeta sialss-cat__alta" novalidate>
                    <h2 id="ub-titulo-forma">Nueva ubicación</h2>
                    <p class="sialss-pin__ayuda" id="ub-modo" hidden></p>
                    <label for="ub-clave">Clave <span class="sialss-ub__req">(obligatoria)</span></label>
                    <input type="text" id="ub-clave" name="clave" maxlength="<%=mx.medalfa.sialss.catalogos.Ubicaciones.LARGO_CLAVE%>"
                           required autocomplete="off" aria-describedby="ub-ayuda-clave ub-aviso" pattern="[A-Za-z0-9_.\-]+">
                    <p class="sialss-pin__ayuda" id="ub-ayuda-clave">Hasta <%=mx.medalfa.sialss.catalogos.Ubicaciones.LARGO_CLAVE%> caracteres:
                        letras, números, guion (-), guion bajo (_) o punto, sin espacios. El código de barras lo asigna el sistema.</p>
                    <p class="sialss-cat__aviso" id="ub-aviso" hidden></p>
                    <label for="ub-descripcion">Descripción</label>
                    <input type="text" id="ub-descripcion" name="descripcion" maxlength="<%=mx.medalfa.sialss.catalogos.Ubicaciones.LARGO_DESCRIPCION%>"
                           autocomplete="off" placeholder="Vacía = la clave">
                    <div class="sialss-ub__rejilla">
                        <div><label for="ub-tipo">Tipo <span class="sialss-ub__req">(obligatorio)</span></label>
                            <select id="ub-tipo" name="tipo" required></select></div>
                        <div><label for="ub-bodega">Bodega <span class="sialss-ub__req">(obligatoria)</span></label>
                            <select id="ub-bodega" name="bodega" required></select></div>
                        <div><label for="ub-estatus">Estatus</label>
                            <select id="ub-estatus" name="estatus"></select></div>
                        <div><label for="ub-clasificacion">Clasificación</label>
                            <select id="ub-clasificacion" name="clasificacion"></select></div>
                        <div><label for="ub-seccion">Sección</label>
                            <input type="text" id="ub-seccion" name="seccion" maxlength="<%=mx.medalfa.sialss.catalogos.Ubicaciones.LARGO_SECCION%>" autocomplete="off"></div>
                        <div><label for="ub-letra">Letra o pasillo</label>
                            <input type="text" id="ub-letra" name="letra" maxlength="<%=mx.medalfa.sialss.catalogos.Ubicaciones.LARGO_LETRA%>" autocomplete="off"></div>
                        <div><label for="ub-nivel">Nivel</label>
                            <input type="text" id="ub-nivel" name="nivel" inputmode="numeric" maxlength="3" autocomplete="off"></div>
                        <div><label for="ub-posicion">Posición en el mapa</label>
                            <input type="text" id="ub-posicion" name="posicion" inputmode="numeric" maxlength="6" autocomplete="off"></div>
                    </div>
                    <label class="sialss-ub__casilla"><input type="checkbox" id="ub-temporal" name="temporal" value="SI"> Ubicación temporal</label>
                    <div class="sialss-ub__botones">
                        <button type="submit" class="sialss-boton sialss-boton--primario" id="ub-guardar">Dar de alta</button>
                        <button type="button" class="sialss-boton" id="ub-nueva">Limpiar</button>
                    </div>
                </form>

                <section class="sialss-cat__lista" aria-labelledby="ub-titulo-lista">
                    <div class="sialss-cat__barra">
                        <h2 id="ub-titulo-lista">Registradas <span class="sialss-cat__total" id="ub-total"></span></h2>
                        <label class="sialss-ub__filtro">
                            <span class="sr-only">Estatus</span>
                            <select id="ub-filtro-estatus"><option value="">Todos los estatus</option></select>
                        </label>
                        <label class="sialss-cat__buscar">
                            <span class="sr-only">Buscar</span>
                            <input type="search" id="ub-buscar" placeholder="Buscar por clave, descripción, sección o código" autocomplete="off">
                        </label>
                    </div>
                    <div class="sialss-mr__desplaza" tabindex="0" aria-label="Ubicaciones registradas, con desplazamiento">
                        <table class="sialss-mr__tabla">
                            <caption class="sr-only">Ubicaciones, 50 por página</caption>
                            <thead><tr><th scope="col">Clave</th><th scope="col">Descripción</th><th scope="col">CB</th><th scope="col">Tipo</th>
                                    <th scope="col">Bodega</th><th scope="col">Estatus</th><th scope="col">Clasificación</th><th scope="col">Sección</th>
                                    <th scope="col">Letra</th><th scope="col">Nivel</th><th scope="col">Temporal</th><th scope="col"><span class="sr-only">Acción</span></th></tr></thead>
                            <tbody id="ub-registros"><tr><td colspan="12" class="sialss-mr__vacio">Cargando…</td></tr></tbody>
                        </table>
                    </div>
                </section>
            </div>
        </div>
        <script src="<%=request.getContextPath()%>/js/sialss-tabla-paginada.js?v=2" defer></script>
        <script src="<%=request.getContextPath()%>/js/sialss-ubicaciones.js?v=1" defer
                data-url="<%=request.getContextPath()%>/CatalogoUbicaciones"
                data-token="<%=mx.medalfa.sialss.catalogos.UbicacionesServlet.token(sesion)%>"></script>
        <%@include file="jspf/piePagina.jspf" %>
    </body>
</html>
