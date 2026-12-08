<%--
    Document   : error
    Created on : 24/11/2026
    Author     : sistemas_cedis
    Updated on : 08/12/2026
--%><%--
    Página de error común. No muestra la traza de la excepción ni la versión del servidor; solo un mensaje para el
    usuario y el código de estado. Está bajo WEB-INF para que no se pueda abrir directamente.
    En errores 500 registra la excepción en el log de Tomcat (catalina.<fecha>.log) con la página, el usuario y una
    referencia (aammdd-hhmmss-nnn) que se muestra en pantalla, para encontrar el error de un usuario en el log.
--%>
<%@page contentType="text/html" pageEncoding="UTF-8" isErrorPage="true" session="false"%>
<%
    Integer codigo = (Integer) request.getAttribute("jakarta.servlet.error.status_code");
    if (codigo == null) { codigo = 500; }
    response.setStatus(codigo);
    String titulo = codigo == 404 ? "Página no encontrada"
                  : codigo == 403 ? "Acceso no permitido"
                  : codigo == 400 ? "Solicitud incorrecta"
                  : "Ocurrió un error";
    String ctx = request.getContextPath();
    String referencia = null;
    if (codigo >= 500) {
        referencia = java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyMMdd-HHmmss-SSS"));
        Throwable errorCausa = (Throwable) request.getAttribute("jakarta.servlet.error.exception");
        jakarta.servlet.http.HttpSession errorSesion = request.getSession(false);
        Object errorUsuario = errorSesion != null ? errorSesion.getAttribute("nombre") : null;
        java.util.logging.Logger.getLogger("sialss.error").log(java.util.logging.Level.SEVERE,
                "Referencia " + referencia + ": error " + codigo + " en " + request.getAttribute("jakarta.servlet.error.request_uri")
                + " (usuario " + (errorUsuario != null ? errorUsuario : "sin sesión") + ")", errorCausa);
    }
%>
<!DOCTYPE html>
<html lang="es">
    <head>
        <meta charset="utf-8">
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <link href="<%=ctx%>/css/sialss-app.css?v=2.0.66" rel="stylesheet">
        <title>SIALSS · <%=titulo%></title>
        <style>
            .sialss-error { max-width: 520px; margin: 60px auto; padding: 0 16px; font-family: var(--s-fuente, sans-serif); text-align: center; color: var(--s-texto, #17232a); }
            .sialss-error__codigo { font-size: 56px; font-weight: 700; color: var(--s-turquesa-osc, #0b7d74); margin: 0; }
            .sialss-error__titulo { font-size: 22px; margin: 8px 0 12px; }
            .sialss-error__texto { color: var(--s-texto-2, #4f5f66); margin: 0 0 24px; }
        </style>
    </head>
    <body>
        <main class="sialss-error">
            <p class="sialss-error__codigo"><%=codigo%></p>
            <h1 class="sialss-error__titulo"><%=titulo%></h1>
            <p class="sialss-error__texto">No se pudo completar la operación. Si el problema continúa, comuníquese con el
                administrador del sistema<%= referencia != null ? " con la referencia <strong style=\"white-space: nowrap\">" + referencia + "</strong>" : "" %>.</p>
            <a class="sialss-boton sialss-boton--primario" href="<%=ctx%>/indexalmacen.jsp">Ir al inicio</a>
        </main>
    </body>
</html>
