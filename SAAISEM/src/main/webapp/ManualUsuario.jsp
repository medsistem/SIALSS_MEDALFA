<%--
    Document   : ManualUsuario
    Created on : 17/11/2026
    Author     : sistemas_cedis
    Updated on : 22/12/2026
--%><%-- Manual de usuario filtrado por el perfil de la sesión: solo los módulos y opciones de su menú.
     Contenido: SAAISEM/Manuales (copiado a WEB-INF/manuales). PDF: servlet /ManualUsuario?formato=pdf (iText 2.1.7).
     Lectura en voz alta (opcional): js/sialss-manual-voz.js, con la voz del navegador. --%>
<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%
    HttpSession sesion = request.getSession();
    mx.medalfa.sialss.manual.ManualUsuarioServlet.Solicitud sol =
            mx.medalfa.sialss.manual.ManualUsuarioServlet.solicitud(sesion, request.getParameter("perfil"));
    if (sol == null) {
        response.sendRedirect(request.getContextPath() + "/indexalmacen.jsp");
        return;
    }
    mx.medalfa.sialss.seguridad.Acceso menuAcceso = sol.acceso();
    String tipo = (String) sesion.getAttribute("Tipo");
    mx.medalfa.sialss.manual.ManualUsuario.Manual manual =
            mx.medalfa.sialss.manual.ManualUsuario.para(application, sol.acceso(), sol.perfil(), sol.idUsuario());
    boolean administra = mx.medalfa.sialss.seguridad.PoliticaSesion.esAdministrador(sesion);
    String perfilPropio = mx.medalfa.sialss.seguridad.PoliticaSesion.perfil(sesion);
    String ligaPdf = request.getContextPath() + "/ManualUsuario?formato=pdf" + (sol.otroPerfil() ? "&perfil=" + sol.perfil() : "");
%>
<!DOCTYPE html>
<html lang="es">
    <head>
        <meta charset="utf-8">
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <link href="css/bootstrap.css" rel="stylesheet">
        <title>SIALSS · Manual de usuario</title>
    </head>
    <body>
        <%@include file="jspf/sialssBarra.jspf"%>
        <%@include file="jspf/menuSialss.jspf"%>
        <link href="<%=request.getContextPath()%>/css/sialss-manual-voz.css?v=1" rel="stylesheet">
        <div class="container sialss-manual" id="manual-inicio">
            <header class="sialss-manual__cabeza">
                <div class="sialss-manual__titulo">
                    <h1>Manual de usuario</h1>
                    <p class="sialss-secundario">Contiene solo los módulos y opciones de <%=sol.otroPerfil() ? "este perfil" : "tu menú"%>, en el mismo orden.</p>
                    <ul class="sialss-manual__datos" aria-label="Datos del manual">
                        <li><span>Acceso</span> <%=mx.medalfa.sialss.manual.ManualUsuario.esc(manual.acceso())%></li>
                        <li><span>Perfil</span> <%=mx.medalfa.sialss.manual.ManualUsuario.esc(manual.nombrePerfil().isBlank() ? manual.perfil() : manual.nombrePerfil())%> (<%=mx.medalfa.sialss.manual.ManualUsuario.esc(manual.perfil())%>)</li>
                        <% if (!manual.version().isBlank()) { %><li><span>Versión</span> <%=mx.medalfa.sialss.manual.ManualUsuario.esc(manual.version())%></li><% } %>
                        <li><span>Módulos</span> <%=manual.capitulos().size()%></li>
                    </ul>
                </div>
                <div class="sialss-manual__acciones">
                    <% if (!manual.capitulos().isEmpty()) { %>
                    <label class="sialss-voz__interruptor" for="manual-voz">
                        <input type="checkbox" role="switch" id="manual-voz" autocomplete="off"> Leer en voz alta
                    </label>
                    <% } %>
                    <% if (administra) { %>
                    <form method="get" action="ManualUsuario.jsp" class="sialss-manual__perfil">
                        <label for="manual-perfil">Ver el manual del perfil</label>
                        <select id="manual-perfil" name="perfil" onchange="this.form.submit()">
                            <% java.util.Map<String, String> nombresPerfil = mx.medalfa.sialss.manual.ManualUsuario.nombresPerfiles();
                               for (String p : mx.medalfa.sialss.manual.ManualUsuario.perfiles(sol.acceso())) { %>
                            <option value="<%=p%>" <%=p.equals(sol.perfil()) ? "selected" : ""%>><%=mx.medalfa.sialss.manual.ManualUsuario.esc(mx.medalfa.sialss.manual.ManualUsuario.etiquetaPerfil(nombresPerfil, p))%><%=p.equals(perfilPropio) ? " (el mío)" : ""%></option>
                            <% } %>
                        </select>
                    </form>
                    <% } %>
                    <a class="sialss-boton sialss-boton--primario" href="<%=ligaPdf%>" target="_blank" rel="noopener">
                        <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round"
                             stroke-linejoin="round" aria-hidden="true"><path d="M12 4v11"/><path d="m7 10 5 5 5-5"/><path d="M5 20h14"/></svg>
                        Descargar PDF
                    </a>
                </div>
                <p class="sialss-manual__nota sialss-voz__aviso" id="manual-voz-aviso" role="status" hidden></p>
            </header>
            <% if (manual.capitulos().isEmpty()) { %>
            <p class="sialss-manual__nota">Este perfil no tiene opciones en el menú, por eso el manual no tiene módulos.</p>
            <% } %>
            <%=mx.medalfa.sialss.manual.ManualUsuario.html(manual)%>
            <div class="sialss-voz__barra" id="manual-voz-barra" role="group" aria-label="Lectura en voz alta" hidden>
                <p class="sialss-voz__titulo" id="manual-voz-titulo"></p>
                <button type="button" class="sialss-boton" id="manual-voz-anterior">Anterior</button>
                <button type="button" class="sialss-boton sialss-boton--primario" id="manual-voz-leer">Escuchar todo</button>
                <button type="button" class="sialss-boton" id="manual-voz-siguiente">Siguiente</button>
                <button type="button" class="sialss-boton" id="manual-voz-detener">Detener</button>
                <label>Velocidad
                    <select id="manual-voz-velocidad">
                        <option value="0.8">Lenta</option>
                        <option value="1" selected>Normal</option>
                        <option value="1.25">Rápida</option>
                        <option value="1.5">Muy rápida</option>
                    </select>
                </label>
                <label>Voz <select id="manual-voz-voz"></select></label>
            </div>
        </div>
        <script src="<%=request.getContextPath()%>/js/sialss-manual.js?v=1" defer></script>
        <script src="<%=request.getContextPath()%>/js/sialss-manual-voz.js?v=1" defer></script>
        <%@include file="jspf/piePagina.jspf" %>
    </body>
</html>
