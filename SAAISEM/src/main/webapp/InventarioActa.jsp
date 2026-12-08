<%--
    Document   : InventarioActa
    Created on : 08/12/2026
    Author     : sistemas_cedis
    Updated on : 08/12/2026
--%><%-- Acta del inventario físico para imprimir o guardar en PDF (desde Revisión y Ajuste o Reporte de Exactitud):
     datos del inventario, resumen, lotes con diferencia y firmas. Los datos salen de
     mx.medalfa.sialss.inventario.fisico.InventarioFisico.detalle (sin consultas en el JSP). --%>
<%@page contentType="text/html" pageEncoding="UTF-8" import="java.util.List,java.util.Map,mx.medalfa.sialss.seguridad.Html,mx.medalfa.sialss.inventario.fisico.InventarioServlet"%>
<%
    HttpSession sesion = request.getSession();
    if (sesion.getAttribute("nombre") == null) {
        response.sendRedirect(request.getContextPath() + "/indexalmacen.jsp");
        return;
    }
    if (!InventarioServlet.autorizado(sesion, InventarioServlet.REVISION) && !InventarioServlet.autorizado(sesion, InventarioServlet.EXACTITUD)) {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        request.getRequestDispatcher("/sinPermiso.jsp").forward(request, response);
        return;
    }
    String idTexto = request.getParameter("id") == null ? "" : request.getParameter("id").trim();
    Map<String, Object> acta = null;
    if (idTexto.matches("\\d{1,9}")) {
        try (java.sql.Connection cn = mx.medalfa.sialss.config.BaseDatos.GENERAL.conexion()) {
            acta = mx.medalfa.sialss.inventario.fisico.InventarioFisico.detalle(cn, Integer.parseInt(idTexto));
        }
    }
    if (acta == null) {
        response.sendError(HttpServletResponse.SC_NOT_FOUND, "El inventario no existe.");
        return;
    }
    @SuppressWarnings("unchecked") Map<String, Object> inv = (Map<String, Object>) acta.get("inventario");
    @SuppressWarnings("unchecked") Map<String, Object> res = (Map<String, Object>) acta.get("resumen");
    @SuppressWarnings("unchecked") List<Map<String, Object>> ren = (List<Map<String, Object>>) acta.get("renglones");
    java.text.NumberFormat num = java.text.NumberFormat.getNumberInstance(new java.util.Locale("es", "MX"));
    java.text.NumberFormat pesos = java.text.NumberFormat.getCurrencyInstance(new java.util.Locale("es", "MX"));
%>
<!DOCTYPE html>
<html lang="es">
    <head>
        <meta charset="utf-8">
        <title>Acta de inventario <%=Html.escapar(idTexto)%></title>
        <link href="<%=request.getContextPath()%>/css/sialss-acta-inventario.css?v=1" rel="stylesheet">
    </head>
    <body>
        <div class="acta__barra"><button type="button" onclick="window.print()">Imprimir o guardar PDF</button></div>
        <h1>Acta de inventario físico #<%=inv.get("id")%></h1>
        <table class="acta__datos">
            <tr><th>Descripción</th><td><%=Html.escapar(String.valueOf(inv.get("descripcion")))%></td>
                <th>Tipo</th><td><%="TOTAL".equals(inv.get("tipo")) ? "Total" : "Cíclico"%></td></tr>
            <tr><th>Criterio</th><td><%=Html.escapar(String.valueOf(inv.getOrDefault("filtro", "")))%></td>
                <th>Estado</th><td><%=Html.escapar(String.valueOf(inv.get("estatus")))%></td></tr>
            <tr><th>Creó</th><td><%=Html.escapar(String.valueOf(inv.getOrDefault("usuario", "")))%> · <%=Html.escapar(String.valueOf(inv.getOrDefault("alta", "")))%></td>
                <th>Documento de ajuste</th><td><%=Html.escapar(String.valueOf(inv.getOrDefault("documento", "")))%></td></tr>
            <tr><th>Programado</th><td><%=Html.escapar(String.valueOf(inv.getOrDefault("programado", "")))%></td>
                <th>Tolerancia</th><td><%=inv.getOrDefault("tolerancia", 0)%> piezas</td></tr>
        </table>
        <h2>Resumen</h2>
        <table class="acta__datos">
            <tr><th>Ubicaciones contadas</th><td><%=res.get("contadas")%> de <%=res.get("ubicaciones")%></td>
                <th>Exactitud</th><td><%=res.get("exactitud")%> % (<%=res.get("conDiferencia")%> de <%=res.get("contados")%> lotes con diferencia)</td></tr>
            <tr><th>Sobrante</th><td>+<%=num.format(res.get("sobrante"))%> piezas · <%=pesos.format(res.get("importeSobrante"))%></td>
                <th>Faltante</th><td>-<%=num.format(res.get("faltante"))%> piezas · <%=pesos.format(res.get("importeFaltante"))%></td></tr>
        </table>
        <h2>Lotes con diferencia</h2>
        <table class="acta__tabla">
            <thead><tr><th>Ubicación</th><th>Clave</th><th>Descripción</th><th>Lote</th><th>Caducidad</th><th>Folio</th>
                    <th>Sistema</th><th>Conteo 1</th><th>Conteo 2</th><th>Final</th><th>Diferencia</th><th>Importe</th></tr></thead>
            <tbody>
            <% int n = 0;
               for (Map<String, Object> r : ren) {
                   Object dif = r.get("diferencia");
                   if (!(dif instanceof Integer d) || d == 0) { continue; }
                   n++; %>
                <tr><td><%=Html.escapar(String.valueOf(r.get("desUbicacion")))%></td><td><%=Html.escapar(String.valueOf(r.get("clave")))%></td>
                    <td><%=Html.escapar(String.valueOf(r.get("descripcion")))%></td><td><%=Html.escapar(String.valueOf(r.get("lote")))%></td>
                    <td><%=Html.escapar(String.valueOf(r.get("caducidad")))%></td><td><%=r.get("folio")%></td>
                    <td class="n"><%=num.format(r.get("sistema"))%></td><td class="n"><%=r.get("conteo1") == null ? "" : num.format(r.get("conteo1"))%></td>
                    <td class="n"><%=r.get("conteo2") == null ? "" : num.format(r.get("conteo2"))%></td><td class="n"><%=num.format(r.get("final"))%></td>
                    <td class="n"><%=d > 0 ? "+" : ""%><%=num.format(d)%></td><td class="n"><%=pesos.format(r.get("importe"))%></td></tr>
            <% }
               if (n == 0) { %>
                <tr><td colspan="12" class="acta__vacio">Sin diferencias.</td></tr>
            <% } %>
            </tbody>
        </table>
        <div class="acta__firmas">
            <div><span></span>Contó</div>
            <div><span></span>Revisó</div>
            <div><span></span>Autorizó el ajuste</div>
        </div>
    </body>
</html>
