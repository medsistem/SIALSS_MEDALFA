<%--
    Document   : verFoliosMedalfaAud
    Created on : 21/12/2026
    Author     : sistemas_cedis
    Updated on : 21/12/2026
--%><%-- Auditoría › Órdenes de compra › Ver OC. Solo consulta: mismos datos que Ver OC de Compras (verFoliosMedalfa.jsp)
     sin cancelar, abrir, cambiar fecha ni modificar cantidades. Antes la opción del menú daba 404 porque esta página
     se había quedado en RespaldoSIALSS. --%>
<%@page import="java.sql.PreparedStatement"%>
<%@page import="java.sql.ResultSet"%>
<%@page import="java.text.DecimalFormat"%>
<%@page import="java.text.DecimalFormatSymbols"%>
<%@page import="java.util.logging.Level"%>
<%@page import="java.util.logging.Logger"%>
<%@page import="conn.ConectionDB"%>
<%@page import="mx.medalfa.sialss.seguridad.Html"%>
<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%
    HttpSession sesion = request.getSession();
    String usua = "", tipo = "";
    if (sesion.getAttribute("Usuario") != null) {
        usua = (String) sesion.getAttribute("Usuario");
        tipo = (String) sesion.getAttribute("Tipo");
    } else {
        response.sendRedirect("indexAuditoria.jsp");
        return;
    }
    DecimalFormatSymbols simbolos = new DecimalFormatSymbols();
    simbolos.setDecimalSeparator('.');
    simbolos.setGroupingSeparator(',');
    DecimalFormat formato = new DecimalFormat("#,###,##0", simbolos);

    String proveedor = request.getParameter("Proveedor") == null ? "" : request.getParameter("Proveedor").trim();
    String fecha = request.getParameter("Fecha") == null ? "" : request.getParameter("Fecha").trim();
    String usuario = request.getParameter("Usuario") == null ? "" : request.getParameter("Usuario").trim();
    String noCompra = request.getParameter("NoCompra") == null ? "" : request.getParameter("NoCompra").trim();
    if (!fecha.matches("\\d{4}-\\d{2}-\\d{2}")) {
        fecha = "";
    }
    final String LISTA = "SELECT o.F_NoCompra, u.F_Usu, p.F_NomPro, DATE_FORMAT(o.F_FecSur, '%d/%m/%Y'), o.F_HorSur "
            + "FROM tb_pedido_sialss o INNER JOIN tb_proveedor p ON o.F_Provee = p.F_ClaProve "
            + "INNER JOIN tb_usuarios u ON u.F_IdUsu = o.F_IdUsu WHERE o.F_StsPed < 3 AND ";
    String filtro = null, valor = null;
    if (!proveedor.isEmpty()) {
        filtro = "o.F_Provee = ?";
        valor = proveedor;
    } else if (!fecha.isEmpty()) {
        filtro = "o.F_FecSur = ?";
        valor = fecha;
    } else if (!usuario.isEmpty()) {
        filtro = "o.F_IdUsu = ?";
        valor = usuario;
    }
    ConectionDB con = new ConectionDB();
%>
<!DOCTYPE html>
<html lang="es">
    <head>
        <meta http-equiv="Content-Type" content="text/html; charset=UTF-8">
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <title>SIALSS · Ver OC</title>
        <link href="css/bootstrap.css" rel="stylesheet">
    </head>
    <body>
        <div class="container">
            <%@include file="jspf/menuPrincipalAuditoria.jspf" %>
            <h4>Ver OC</h4>
            <p class="text-muted">Consulta de órdenes de compra: lo pedido, lo recibido y lo pendiente. Esta pantalla no modifica nada.</p>
            <%
                try {
                    con.conectar();
            %>
            <div class="panel panel-default">
                <div class="panel-body">
                    <form method="post" action="verFoliosMedalfaAud.jsp" class="row">
                        <div class="col-sm-5">
                            <label for="Proveedor">Proveedor</label>
                            <select class="form-control" name="Proveedor" id="Proveedor">
                                <option value="">-- Proveedor --</option>
                                <%
                                    try (PreparedStatement ps = con.actual().prepareStatement(
                                            "SELECT p.F_ClaProve, p.F_NomPro FROM tb_proveedor p INNER JOIN tb_pedido_sialss o ON p.F_ClaProve = o.F_Provee GROUP BY o.F_Provee ORDER BY p.F_NomPro");
                                            ResultSet rs = ps.executeQuery()) {
                                        while (rs.next()) {
                                            String id = rs.getString(1);
                                %>
                                <option value="<%=Html.escapar(id)%>" <%=id.equals(proveedor) ? "selected" : ""%>><%=Html.escapar(rs.getString(2))%></option>
                                <%
                                        }
                                    }
                                %>
                            </select>
                        </div>
                        <div class="col-sm-3">
                            <label for="Fecha">Fecha de entrega</label>
                            <input type="date" class="form-control" id="Fecha" name="Fecha" value="<%=Html.escapar(fecha)%>">
                        </div>
                        <div class="col-sm-4">
                            <label for="Usuario">Capturó</label>
                            <select class="form-control" name="Usuario" id="Usuario">
                                <option value="">-- Usuario --</option>
                                <%
                                    try (PreparedStatement ps = con.actual().prepareStatement(
                                            "SELECT u.F_IdUsu, u.F_Usu FROM tb_usuarios u INNER JOIN tb_pedido_sialss p ON u.F_IdUsu = p.F_IdUsu GROUP BY u.F_IdUsu ORDER BY u.F_Usu");
                                            ResultSet rs = ps.executeQuery()) {
                                        while (rs.next()) {
                                            String id = rs.getString(1);
                                %>
                                <option value="<%=Html.escapar(id)%>" <%=id.equals(usuario) ? "selected" : ""%>><%=Html.escapar(rs.getString(2))%></option>
                                <%
                                        }
                                    }
                                %>
                            </select>
                        </div>
                        <div class="col-sm-12" style="margin-top: 10px">
                            <button class="btn btn-success btn-block" id="btnBuscar">Buscar</button>
                            <small class="text-muted">Se busca por el primer filtro con dato: proveedor, fecha de entrega o usuario.</small>
                        </div>
                    </form>
                </div>
            </div>

            <% if (filtro != null) { %>
            <div class="panel panel-default">
                <div class="panel-heading"><strong>Órdenes de compra</strong></div>
                <div class="panel-body table-responsive">
                    <form method="post" action="verFoliosMedalfaAud.jsp">
                        <input type="hidden" name="Proveedor" value="<%=Html.escapar(proveedor)%>">
                        <input type="hidden" name="Fecha" value="<%=Html.escapar(fecha)%>">
                        <input type="hidden" name="Usuario" value="<%=Html.escapar(usuario)%>">
                        <table class="table table-bordered table-condensed table-striped" id="tablaOrdenes">
                            <thead>
                                <tr><th>No. orden</th><th>Capturó</th><th>Proveedor</th><th>Fecha entrega</th><th>Hora entrega</th><th>Ver</th></tr>
                            </thead>
                            <tbody>
                                <%
                                    int ordenes = 0;
                                    try (PreparedStatement ps = con.actual().prepareStatement(LISTA + filtro + " GROUP BY o.F_NoCompra ORDER BY o.F_NoCompra")) {
                                        ps.setString(1, valor);
                                        try (ResultSet rs = ps.executeQuery()) {
                                            while (rs.next()) {
                                                ordenes++;
                                %>
                                <tr>
                                    <td><%=Html.escapar(rs.getString(1))%></td>
                                    <td><%=Html.escapar(rs.getString(2))%></td>
                                    <td><%=Html.escapar(rs.getString(3))%></td>
                                    <td><%=Html.escapar(rs.getString(4))%></td>
                                    <td><%=Html.escapar(rs.getString(5))%></td>
                                    <td><button class="btn btn-success" name="NoCompra" value="<%=Html.escapar(rs.getString(1))%>" title="Ver la orden"><span class="glyphicon glyphicon-search"></span></button></td>
                                </tr>
                                <%
                                            }
                                        }
                                    }
                                    if (ordenes == 0) {
                                %>
                                <tr><td colspan="6" class="text-center text-muted">No hay órdenes de compra con ese filtro.</td></tr>
                                <% } %>
                            </tbody>
                        </table>
                    </form>
                </div>
            </div>
            <% } %>

            <% if (!noCompra.isEmpty()) {
                    boolean existe = false;
                    try (PreparedStatement ps = con.actual().prepareStatement(
                            "SELECT o.F_NoCompra, p.F_NomPro, DATE_FORMAT(o.F_FecSur, '%d/%m/%Y'), u.F_Usu, o.F_StsPed, "
                            + "o.F_HorSur, o.F_Tipo, DATE_FORMAT(o.F_Fecha, '%d/%m/%Y'), o.F_FuenteFinanza, o.F_IdOrigen, "
                            + "IFNULL(o.F_Contratos, 'SIN CONTRATO'), ori.F_DesOri, "
                            + "(SELECT SUM(r.F_Recibido) FROM tb_pedido_sialss r WHERE r.F_NoCompra = o.F_NoCompra) "
                            + "FROM tb_pedido_sialss o INNER JOIN tb_proveedor p ON o.F_Provee = p.F_ClaProve "
                            + "INNER JOIN tb_usuarios u ON u.F_IdUsu = o.F_IdUsu LEFT JOIN tb_origen ori ON o.F_IdOrigen = ori.F_ClaOri "
                            + "WHERE o.F_NoCompra = ? AND o.F_StsPed < 3 GROUP BY o.F_NoCompra")) {
                        ps.setString(1, noCompra);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (rs.next()) {
                                existe = true;
                                boolean cancelada = "2".equals(rs.getString(5));
            %>
            <div class="panel panel-info" id="detalleOrden">
                <div class="panel-heading">
                    <strong>Orden <%=Html.escapar(noCompra)%></strong>
                    <a class="btn btn-default btn-sm" target="_blank" href="imprimeOrdenCompra.jsp?ordenCompra=<%=java.net.URLEncoder.encode(noCompra, "UTF-8")%>" title="Imprimir"><span class="glyphicon glyphicon-print"></span></a>
                    <% if (cancelada) { %><span class="label label-danger">CANCELADA</span><% } else if (rs.getInt(13) > 0) { %><span class="label label-default">CERRADA</span><% } else { %><span class="label label-success">ABIERTA</span><% } %>
                </div>
                <div class="panel-body">
                    <div class="row">
                        <div class="col-sm-6"><label>Proveedor</label><p class="form-control-static"><%=Html.escapar(rs.getString(2))%></p></div>
                        <div class="col-sm-3"><label>Capturó</label><p class="form-control-static"><%=Html.escapar(rs.getString(4))%></p></div>
                        <div class="col-sm-3"><label>Fecha de captura</label><p class="form-control-static"><%=Html.escapar(rs.getString(8))%></p></div>
                    </div>
                    <div class="row">
                        <div class="col-sm-3"><label>Fecha de entrega</label><p class="form-control-static"><%=Html.escapar(rs.getString(3))%></p></div>
                        <div class="col-sm-3"><label>Hora de entrega</label><p class="form-control-static"><%=Html.escapar(rs.getString(6))%></p></div>
                        <div class="col-sm-3"><label>Tipo OC</label><p class="form-control-static"><%=Html.escapar(rs.getString(7))%></p></div>
                        <div class="col-sm-3"><label>Fuente de financiamiento</label><p class="form-control-static"><%=Html.escapar(rs.getString(9))%></p></div>
                    </div>
                    <% if (rs.getInt(10) == 21) { %>
                    <div class="row">
                        <div class="col-sm-3"><label>No. de contrato</label><p class="form-control-static"><%=Html.escapar(rs.getString(11))%></p></div>
                        <div class="col-sm-3"><label>Origen</label><p class="form-control-static"><%=Html.escapar(rs.getString(12))%></p></div>
                    </div>
                    <% } %>
                    <%
                        if (cancelada) {
                            try (PreparedStatement psO = con.actual().prepareStatement("SELECT F_Observaciones FROM tb_obscancela WHERE F_NoCompra = ?")) {
                                psO.setString(1, noCompra);
                                try (ResultSet rsO = psO.executeQuery()) {
                                    while (rsO.next()) {
                    %>
                    <label>Motivo de cancelación</label>
                    <p class="form-control-static"><%=Html.escapar(rsO.getString(1))%></p>
                    <%
                                    }
                                }
                            }
                        }
                    %>
                </div>
                <div class="panel-footer table-responsive">
                    <table class="table table-bordered table-condensed table-striped" id="tablaClaves">
                        <thead>
                            <tr><th>Clave</th><th>Nombre genérico</th><th>Descripción</th><th>Presentación</th><th>Evento</th>
                                <th class="text-right">Cantidad</th><th class="text-right">Recibido</th><th class="text-right">Pendiente</th><th>Contrato</th></tr>
                        </thead>
                        <tbody>
                            <%
                                try (PreparedStatement psD = con.actual().prepareStatement(
                                        "SELECT s.F_ClaveSS, m.F_NomGen, m.F_DesPro, m.F_PrePro, s.F_Obser, s.F_Cant, IFNULL(com.F_CanCom, 0), "
                                        + "s.F_Cant - IFNULL(com.F_CanCom, 0), IFNULL(s.F_Contratos, '') "
                                        + "FROM tb_pedido_sialss s INNER JOIN tb_medica m ON s.F_Clave = m.F_ClaPro "
                                        + "LEFT JOIN (SELECT F_ClaPro, SUM(F_CanCom) AS F_CanCom FROM tb_compra WHERE F_OrdCom = ? GROUP BY F_ClaPro) com "
                                        + "ON s.F_Clave = com.F_ClaPro WHERE s.F_NoCompra = ? AND s.F_StsPed < 3 ORDER BY s.F_IdIsem")) {
                                    psD.setString(1, noCompra);
                                    psD.setString(2, noCompra);
                                    try (ResultSet rsD = psD.executeQuery()) {
                                        while (rsD.next()) {
                            %>
                            <tr>
                                <td><%=Html.escapar(rsD.getString(1))%></td>
                                <td><%=Html.escapar(rsD.getString(2))%></td>
                                <td><%=Html.escapar(rsD.getString(3))%></td>
                                <td><%=Html.escapar(rsD.getString(4))%></td>
                                <td><%=Html.escapar(rsD.getString(5))%></td>
                                <td class="text-right"><%=formato.format(rsD.getLong(6))%></td>
                                <td class="text-right"><%=formato.format(rsD.getLong(7))%></td>
                                <td class="text-right"><%=formato.format(rsD.getLong(8))%></td>
                                <td><%=Html.escapar(rsD.getString(9))%></td>
                            </tr>
                            <%
                                        }
                                    }
                                }
                            %>
                        </tbody>
                    </table>
                </div>
            </div>
            <%
                            }
                        }
                    }
                    if (!existe) {
            %>
            <div class="alert alert-warning">No se encontró la orden de compra <%=Html.escapar(noCompra)%>.</div>
            <%
                    }
                }
            %>
            <%
                } catch (Exception e) {
                    String referencia = Long.toString(System.currentTimeMillis(), 36).toUpperCase();
                    Logger.getLogger("verFoliosMedalfaAud.jsp").log(Level.SEVERE, "Referencia " + referencia + ": Ver OC de Auditoría", e);
            %>
            <div class="alert alert-danger">No se pudo consultar la información. Referencia: <%=referencia%></div>
            <%
                } finally {
                    con.cierraSegura();
                }
            %>
            <%@include file="jspf/piePagina.jspf" %>
        </div>
    </body>
</html>
