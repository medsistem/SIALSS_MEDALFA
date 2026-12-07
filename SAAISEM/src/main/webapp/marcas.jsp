<%--
    Document   : marcas
    Created on : 26/02/2025
    Author     : sistemas_cedis
    Updated on : 07/12/2026
--%><%-- Catálogo de marcas (tb_marca). Servlet /Marcas (mx.medalfa.sialss.catalogos.MarcasServlet): lista y alta.
     Ver: cualquier sesión. Dar de alta: quien tiene "Catálogo de Marcas" en su menú (antes, perfiles fijos 1, 4 y 11).
     Se abre desde el menú o como ventana aparte desde Captura y otras pantallas; "Salir" cierra la ventana o regresa. --%>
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
    String tipo = (String) sesion.getAttribute("Tipo");
    boolean puedeAgregar = mx.medalfa.sialss.catalogos.MarcasServlet.puedeAgregar(sesion);
    String menuMarcas = request.getContextPath() + "/" + menuAcceso.menu;
%>
<!DOCTYPE html>
<html lang="es">
    <head>
        <meta charset="utf-8">
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <link href="css/bootstrap.css" rel="stylesheet">
        <title>SIALSS · Catálogo de marcas</title>
    </head>
    <body>
        <%@include file="jspf/sialssBarra.jspf"%>
        <%@include file="jspf/menuSialss.jspf"%>
        <div class="container sialss-mr sialss-cat">
            <header class="sialss-cat__cabeza">
                <div>
                    <h1>Catálogo de marcas</h1>
                    <p class="sialss-secundario">Marcas de los insumos (tb_marca). Busque antes de dar de alta: no se repite una marca
                        igual o parecida (sin acentos, signos ni espacios, o con una letra distinta).</p>
                </div>
                <div class="sialss-cat__acciones">
                <% if (mx.medalfa.sialss.menu.MenuSialss.tieneOpcion(menuAcceso, mx.medalfa.sialss.seguridad.PoliticaSesion.perfil(sesion),
                        mx.medalfa.sialss.menu.MenuSialss.idUsuario(sesion.getAttribute("IdUsu")), "CargaArchivoMarcas.jsp")) { %>
                <a class="sialss-boton sialss-cat__carga" href="<%=request.getContextPath()%>/CargaArchivoMarcas.jsp" title="Ir al módulo Carga de Archivos">
                    <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2.2"
                         stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M12 15V3"/><path d="M7 8l5-5 5 5"/><path d="M4 15v4a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-4"/></svg>
                    <span>Carga por Excel</span>
                </a>
                <% } %>
                <% if (menuAcceso != mx.medalfa.sialss.seguridad.Acceso.COMPRAS) { %>
                <a class="sialss-boton sialss-cat__salir" id="mc-salir" href="<%=menuMarcas%>">
                    <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2.2"
                         stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M15 4h3a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2h-3"/><path d="M10 17l-5-5 5-5"/><path d="M5 12h11"/></svg>
                    <span id="mc-salir-texto">Salir</span>
                </a>
                <% } %>
                </div>
            </header>

            <p class="sialss-mr__estado" id="mc-estado" role="status" aria-live="polite"></p>

            <div class="sialss-cat__columnas">
                <% if (puedeAgregar) { %>
                <form id="mc-forma" class="sialss-pin__tarjeta sialss-cat__alta" novalidate>
                    <h2>Nueva marca</h2>
                    <label for="mc-nombre">Nombre de la marca</label>
                    <input type="text" id="mc-nombre" name="nombre" maxlength="<%=mx.medalfa.sialss.catalogos.MarcasServlet.LARGO%>"
                           required autocomplete="off" class="sialss-cat__mayus" aria-describedby="mc-ayuda mc-aviso">
                    <p class="sialss-pin__ayuda" id="mc-ayuda">Hasta <%=mx.medalfa.sialss.catalogos.MarcasServlet.LARGO%> caracteres; se guarda en mayúsculas.</p>
                    <p class="sialss-cat__aviso" id="mc-aviso" hidden></p>
                    <button type="submit" class="sialss-boton sialss-boton--primario sialss-boton--ancho" id="mc-guardar">Dar de alta la marca</button>
                </form>
                <% } else { %>
                <section class="sialss-pin__tarjeta sialss-cat__alta">
                    <h2>Nueva marca</h2>
                    <p class="sialss-pin__ayuda">Su usuario puede consultar el catálogo, pero no dar de alta marcas. Si necesita una
                        marca nueva, pídala a quien tenga "Catálogo de Marcas" en su menú.</p>
                </section>
                <% } %>

                <section class="sialss-cat__lista" aria-labelledby="mc-titulo-lista">
                    <div class="sialss-cat__barra">
                        <h2 id="mc-titulo-lista">Marcas registradas <span class="sialss-cat__total" id="mc-total"></span></h2>
                        <label class="sialss-cat__buscar">
                            <span class="sr-only">Buscar marca</span>
                            <input type="search" id="mc-buscar" placeholder="Buscar por clave o nombre" autocomplete="off">
                        </label>
                    </div>
                    <div class="sialss-mr__desplaza" tabindex="0" aria-label="Marcas registradas, con desplazamiento">
                        <table class="sialss-mr__tabla">
                            <caption class="sr-only">Marcas registradas, 50 por página</caption>
                            <thead><tr><th scope="col" class="sialss-cat__clave">Clave</th><th scope="col">Marca</th></tr></thead>
                            <tbody id="mc-marcas"><tr><td colspan="2" class="sialss-mr__vacio">Cargando…</td></tr></tbody>
                        </table>
                    </div>
                </section>
            </div>
        </div>
        <script src="<%=request.getContextPath()%>/js/sialss-tabla-paginada.js?v=1" defer></script>
        <script src="<%=request.getContextPath()%>/js/sialss-marcas.js?v=2" defer data-ctx="<%=request.getContextPath()%>"
                data-token="<%=puedeAgregar ? mx.medalfa.sialss.catalogos.MarcasServlet.token(sesion) : ""%>"></script>
        <%@include file="jspf/piePagina.jspf" %>
    </body>
</html>
