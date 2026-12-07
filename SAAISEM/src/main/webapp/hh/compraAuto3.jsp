<%--
    Document   : compraAuto3
    Created on : 17/02/2014, 03:34:46 PM
    Author     : sistemas_cedis
    Updated on : 07/12/2026
--%>
<%@page import="java.text.SimpleDateFormat"%>
<%@page import="java.text.DateFormat"%>
<%@page import="java.time.LocalDateTime"%>
<%@page import="java.time.LocalDate"%>
<%@page import="java.util.Calendar"%>
<%@page import="java.sql.SQLException"%>
<%@page import="java.util.logging.Logger"%>
<%@page import="java.util.logging.Level"%>
<%@page import="conn.ConectionDB"%>
<%@page import="java.util.Date"%>
<%@page import="java.text.DecimalFormat"%>
<%@page import="java.text.DecimalFormatSymbols"%>
<%@page import="java.sql.ResultSet"%>
<%@page contentType="text/html" pageEncoding="UTF-8"%>
<!DOCTYPE html>
<%java.text.DateFormat df2 = new java.text.SimpleDateFormat("yyyy-MM-dd"); %>
<%java.text.DateFormat df3 = new java.text.SimpleDateFormat("dd/MM/yyyy"); %>
<%java.text.DateFormat df1 = new java.text.SimpleDateFormat("yyyy-MM-dd"); %>
<%
    DecimalFormat formatter = new DecimalFormat("#,###,###");
    DecimalFormat formatterDecimal = new DecimalFormat("#,###,##0.00");
    DecimalFormatSymbols custom = new DecimalFormatSymbols();
    custom.setDecimalSeparator('.');
    custom.setGroupingSeparator(',');
    formatter.setDecimalFormatSymbols(custom);
    formatterDecimal.setDecimalFormatSymbols(custom);

    HttpSession sesion = request.getSession();
    String usua = "";
    String tipo = "";
    String nombreUnidad = "";
    String claveProducto = "", claveProductoSS = "";
    if (sesion.getAttribute("nombre") != null) {
        usua = (String) sesion.getAttribute("nombre");
        tipo = (String) sesion.getAttribute("Tipo");
    } else {
        response.sendRedirect("../index.jsp");
    }

    ConectionDB con = new ConectionDB();
    try {
        if ("Buscar".equals(request.getParameter("accion"))) {
            sesion.setAttribute("posClave", "0");
            sesion.setAttribute("folioRemi", "");
            sesion.setAttribute("CodBar", "");
        }
    } catch (Exception er) {

    }

    int totalClaves = 0, clavesCapturadas = 0, nomComercial = 0;
    String fecha = "", noCompra = "", Proveedor = "", Fecha = "";
    String TipoMed = "";
    fecha = request.getParameter("Fecha");
    noCompra = request.getParameter("NoCompra");
    Proveedor = request.getParameter("Proveedor");
    if (fecha == null) {
        fecha = "";
    }
    if (noCompra == null) {
        noCompra = (String) sesion.getAttribute("NoCompra");
        if (noCompra == null) {
            noCompra = "";
        }
    }
    if (Proveedor == null) {
        Proveedor = "";
    }

    String posClave = "0";
    try {
        posClave = sesion.getAttribute("posClave").toString();
    } catch (Exception e) {
        Logger.getLogger("compraAuto3.jsp").log(Level.SEVERE, null, e);
    }
    if (posClave == null || posClave.equals("")) {
        posClave = "0";
    }

    try {
        if ("buscaCompra".equals(request.getParameter("accion"))) {
            posClave = "0";
        }
    } catch (Exception e) {
        Logger.getLogger("compraAuto3.jsp").log(Level.SEVERE, null, e);
    }

    String folioRemi = "";

    try {
        folioRemi = (String) sesion.getAttribute("folioRemi");
    } catch (Exception e) {
        Logger.getLogger("compraAuto3.jsp").log(Level.SEVERE, null, e);
    }

    if (folioRemi == null) {
        folioRemi = "";
    }
    Fecha = request.getParameter("Fecha");
    if (Fecha == null) {
        Fecha = "";
    }

    String CodBar = "", Lote = "", Cadu = "", TipIns = "", proyect = "";
    CodBar = (String) sesion.getAttribute("CodBar");
    Lote = (String) sesion.getAttribute("Lote");
    Cadu = (String) sesion.getAttribute("Cadu");
    TipIns = (String) sesion.getAttribute("TipIns");

    if (CodBar == null) {
        CodBar = "";
    }
    if (Lote == null) {
        Lote = "";
    }
    if (Cadu == null) {
        Cadu = "";
    }

    ResultSet rset = null, rset2 = null, rset3 = null, rset4 = null, rset5 = null;

%>
<html>
    <head>
        <meta http-equiv="Content-Type" content="text/html; charset=UTF-8">
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <link href="../css/bootstrap.css" rel="stylesheet">
        <link href="../css/select2.css" rel="stylesheet">
        <link href="https://cdnjs.cloudflare.com/ajax/libs/sweetalert/1.1.3/sweetalert.min.css" rel="stylesheet"/>
        <script src="https://ajax.googleapis.com/ajax/libs/jquery/2.1.1/jquery.min.js"></script>
        <script src="https://cdnjs.cloudflare.com/ajax/libs/sweetalert/1.1.3/sweetalert.min.js"></script>

        <title>SIALSS</title>
        <style>
            /* Campo con botones a la derecha (código de barras, marca) */
            .sialss-campo-botones { display: flex; gap: 8px; align-items: stretch; }
            .sialss-campo-botones > .form-control, .sialss-campo-botones__campo { flex: 1 1 auto; min-width: 0; }
            .sialss-campo-botones > .btn { flex: 0 0 auto; white-space: nowrap; }
            /* Encabezado y filtros de búsqueda */
            .sialss-entrada-cabeza { margin: 4px 0 14px; }
            .sialss-entrada-cabeza .sialss-titulo-pagina { margin: 0 0 4px; }
            .sialss-entrada-desc { margin: 0; color: #5b6b6a; }
            .sialss-entrada-filtros { margin-bottom: 18px; }
            .sialss-entrada-filtros label { display: block; font-weight: 600; margin-bottom: 5px; }
            .sialss-entrada-filtros .form-group { margin-bottom: 12px; }
            /* Ficha de la clave elegida */
            .sialss-ficha-clave { background: #e8f5ef; border: 1px solid #c3e3d3; border-left: 4px solid #0f7b6c; border-radius: 6px; padding: 12px 16px; margin: 6px 0 14px; }
            .sialss-ficha-clave__cabeza { display: flex; flex-wrap: wrap; align-items: center; gap: 10px; }
            .sialss-ficha-clave__clave { background: #0f7b6c; color: #fff; font-weight: 700; font-size: 15px; padding: 3px 10px; border-radius: 4px; letter-spacing: .3px; }
            .sialss-ficha-clave__nombre { font-size: 16px; font-weight: 700; color: #0b5450; }
            .sialss-ficha-clave__desc { margin-top: 6px; color: #33504d; }
            .sialss-ficha-clave__datos { display: flex; flex-wrap: wrap; gap: 6px 28px; margin: 10px 0 0; }
            .sialss-ficha-clave__datos dt { font-size: 12px; font-weight: 600; color: #5b6b6a; text-transform: uppercase; letter-spacing: .3px; }
            .sialss-ficha-clave__datos dd { margin: 0; font-weight: 600; color: #1d2b2a; }
            /* Cantidades de la clave */
            .sialss-cantidad { background: #fff; border: 1px solid #d5e0de; border-radius: 6px; padding: 10px 14px; margin-bottom: 14px; }
            .sialss-cantidad label, .sialss-cantidad__etiqueta { display: block; font-size: 12px; font-weight: 600; color: #5b6b6a; text-transform: uppercase; letter-spacing: .3px; margin: 0 0 2px; }
            .sialss-cantidad__valor { display: block; width: 100%; border: 0; background: transparent; padding: 0; font-size: 24px; font-weight: 700; color: #0b5450; line-height: 1.2; }
            .sialss-cantidad__valor:focus { outline: none; }
            .sialss-cantidad--pendiente { border-color: #f0c36d; background: #fffaf0; }
            .sialss-cantidad--pendiente .sialss-cantidad__valor { color: #8a5a00; }
            .sialss-cantidad--completa { border-color: #9fd6b9; background: #eef8f2; }
        </style>
    </head>
    <body>
        <div class="container">
            <%if (tipo.equals("13") || tipo.equals("14")) {%>
            <%@include file="../jspf/menuPrincipalCompra.jspf" %>
            <% } else {%>
            <%@include file="../jspf/menuPrincipal.jspf" %>
            <% } %>
            <header class="sialss-entrada-cabeza">
                <h1 class="sialss-titulo-pagina">Entrada Automática ORI</h1>
                <p class="sialss-entrada-desc">Busca la orden de compra por proveedor y fecha de entrega, elígela y captura cada clave que llega.</p>
            </header>
            <form action="compraAuto3.jsp" method="post" class="panel panel-default sialss-entrada-filtros">
              <div class="panel-body">
                <div class="row">
                    <div class="col-sm-5 form-group">
                        <label for="Proveedor">Proveedor</label>
                        <select class="form-control" name="Proveedor" id="Proveedor" style="width: 100%;" onchange="document.getElementById('Fecha').focus()">

                            <option value="">--Proveedor--</option>
                            <%
                                try {
                                    con.conectar();

                                    rset = con.consulta("SELECT p.F_ClaProve, p.F_NomPro FROM tb_proveedor p INNER JOIN tb_pedido_sialss pv ON p.F_ClaProve = pv.F_Provee WHERE F_StsPed = '1' AND F_Recibido = '0' GROUP BY pv.F_Provee ORDER BY p.F_NomPro;");

                                    while (rset.next()) {
                            %>
                            <option value="<%=rset.getString(1)%>" ><%=rset.getString(2)%></option>
                            <%
                                    }
                                } catch (Exception e) {
                                    Logger.getLogger("compraAuto3.jsp").log(Level.SEVERE, null, e);
                                } finally {
                                    try {

                                        con.cierraConexion();
                                    } catch (Exception ex) {
                                        Logger.getLogger("compraAuto3.jsp").log(Level.SEVERE, null, ex);
                                    }
                                }
                            %>

                        </select>
                    </div>
                    <div class="col-sm-3 form-group">
                        <label for="Fecha">Fecha de entrega</label>
                        <input type="date" class="form-control" data-date-format="dd/mm/yyyy" id="Fecha" name="Fecha" value="<%=Fecha%>" onkeypress="return tabular(event, this)" />
                    </div>
                    <div class="col-sm-2 form-group">
                        <label class="sialss-etiqueta-vacia" aria-hidden="true">&nbsp;</label>
                        <button class="btn btn-success btn-block" name="accion" value="Buscar">Buscar <span class="glyphicon glyphicon-search"></span></button>
                    </div>
                </div>

                <div class="row">
                    <div class="col-sm-10 form-group">
                        <label for="NoCompra">&Oacute;rdenes de compra</label>
                        <select class="form-control" name="NoCompra" id="NoCompra" style="width: 100%;" onchange="this.form.submit();">
                            <option value="">-- Proveedor -- Orden de Compra --</option>
                            <%
                                try {
                                    fecha = df1.format(df3.parse(Fecha));
                                } catch (Exception e) {
                                    //Logger.getLogger("compraAuto3.jsp").log(Level.SEVERE, null, e);
                                }
                                try {
                                    con.conectar();

                                    rset = con.consulta("SELECT o.F_NoCompra, p.F_NomPro FROM tb_pedido_sialss o INNER JOIN tb_proveedor p ON o.F_Provee = p.F_ClaProve WHERE o.F_FecSur LIKE '%" + fecha + "%' AND o.F_Provee LIKE '%" + request.getParameter("Proveedor") + "' AND F_StsPed != '2' AND F_Recibido = 0 GROUP BY o.F_NoCompra;");

                                    while (rset.next()) {
                            %>
                            <option value="<%=rset.getString(1)%>"><%=rset.getString(2)%> - <%=rset.getString(1)%></option>
                            <%
                                    }
                                } catch (Exception e) {
                                    Logger.getLogger("compraAuto3.jsp").log(Level.SEVERE, null, e);
                                } finally {
                                    try {
                                        con.cierraConexion();
                                    } catch (Exception ex) {
                                        Logger.getLogger("compraAuto3.jsp").log(Level.SEVERE, null, ex);
                                    }
                                }
                            %>
                        </select>
                    </div>
                </div>
                <%-- Aquí se coloca el aviso de entregas de la OC elegida (se arma más abajo, con los datos de la orden). --%>
                <div id="entregasAvisoLugar"></div>
              </div>
            </form>

            <form action="../CompraAutomaticaHH" method="get" name="formulario1">
                <%
                    try {
                        int fechaActualVen = 0;
                        int activo = 0;
                        con.conectar();
                        rset = con.consulta("select i.F_NoCompra, i.F_FecSur, i.F_HorSur, p.F_NomPro, p.F_ClaProve, i.F_Proyecto,i.F_FuenteFinanza,i.F_IdOrigen from tb_pedido_sialss i, tb_proveedor p where i.F_Provee = p.F_ClaProve and F_StsPed = '1' and F_NoCompra = '" + noCompra + "' and F_recibido='0' group by F_NoCompra;");
                        while (rset.next()) {
                            Date date = new Date();
                            DateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd");
                            String strDate = dateFormat.format(date);
                            Integer fechaActualInt = Integer.parseInt(strDate.replaceAll("-", ""));
                            fechaActualVen = Integer.parseInt(rset.getString(2).replaceAll("-", ""));
                            //System.out.println(fechaActualInt+"********************** " + fechaActualVen);
                            //      System.out.println(fechaActualVen > 0);   
                            //activo = fechaActualVen - fechaActualInt; 
                            System.out.println(activo);
                            if (activo >= 0) {
                %>
                <div class="row">
                    <div class="panel panel-default">
                        <div class="panel-heading" style="background-color: #dff0d8">
                            <%-- Datos de la orden en dos columnas de etiqueta (2/12) y valor; Clave y sus botones en la misma cuadrícula. --%>
                            <div class="row">
                                <label class="col-sm-2 text-right control-label" style="padding-top: 8px; font-size: 15px; font-weight: 600; color: var(--s-barra);">Folio OC</label>
                                <div class="col-sm-4"><input class="form-control" value="<%=rset.getString(1)%>" readonly="" name="folio" id="folio" onkeypress="return tabular(event, this)" /></div>
                                <label class="col-sm-2 text-right control-label" style="padding-top: 8px; font-size: 15px; font-weight: 600; color: var(--s-barra);">Proveedor</label>
                                <div class="col-sm-4"><p class="form-control-static"><strong><%=rset.getString(4)%></strong></p></div>
                            </div>
                            <div class="row" style="margin-top: 8px;">
                                <label class="col-sm-2 text-right control-label" style="padding-top: 8px; font-size: 15px; font-weight: 600; color: var(--s-barra);">Entrega</label>
                                <div class="col-sm-4"><p class="form-control-static"><strong><%=df3.format(df2.parse(rset.getString(2)))%> <%=rset.getString(3)%></strong></p></div>
                                <label class="col-sm-2 text-right control-label" style="padding-top: 8px; font-size: 15px; font-weight: 600; color: var(--s-barra);">Insumos ingresados</label>
                                <div class="col-sm-4"><p class="form-control-static"><strong id="insumosIngresados"></strong></p></div>
                            </div>
                            <%-- Entregas programadas en la OC (Crear OC, 1 a 10) contra remisiones recibidas, y retraso por fecha
                                 de entrega (mx.medalfa.sialss.compras.EntregasOC). Solo avisa; no bloquea la recepción. --%>
                            <%
                                mx.medalfa.sialss.compras.EntregasOC.Estado entregasOC = null;
                                try (java.sql.Connection cxEntregas = mx.medalfa.sialss.config.BaseDatos.GENERAL.conexion()) {
                                    entregasOC = mx.medalfa.sialss.compras.EntregasOC.estado(cxEntregas, rset.getString(1), folioRemi);
                                } catch (Exception exEntregas) {
                                    Logger.getLogger("compraAuto3.jsp").log(Level.WARNING, "Entregas de la OC", exEntregas);
                                }
                                if (entregasOC != null) {
                            %>
                            <div class="row" style="margin-top: 8px;">
                                <label class="col-sm-2 text-right control-label" style="padding-top: 8px; font-size: 15px; font-weight: 600; color: var(--s-barra);">Entregas</label>
                                <div class="col-sm-10"><p class="form-control-static"><strong><%=entregasOC.recibidas()%> de <%=entregasOC.programadas()%> recibidas</strong>
                                    <% if (!folioRemi.isEmpty()) { %><span class="text-muted"> · remisión actual <%=folioRemi.replace("<", "&lt;")%><%= entregasOC.remisionNueva() ? " (entrega nueva)" : "" %></span><% } %></p></div>
                            </div>
                            <% if (!entregasOC.avisos().isEmpty()) { %>
                            <div class="sialss-entregas-aviso" role="alert" id="entregasAviso" data-oc="<%=rset.getString(1)%>">
                                <strong>Atención:</strong>
                                <ul><% for (String av : entregasOC.avisos()) { %><li><%=av%></li><% } %></ul>
                            </div>
                            <style>
                                .sialss-entregas-aviso { margin: 10px 15px 4px; padding: 10px 14px; border-radius: 6px; border-left: 4px solid var(--s-aviso-borde, #e0a800);
                                    background: var(--s-aviso-fondo, #fff8e1); color: var(--s-aviso-texto, #7a5a00); }
                                .sialss-entregas-aviso ul { margin: 4px 0 0; padding-left: 18px; }
                                #entregasAvisoLugar .sialss-entregas-aviso { margin: 0 0 12px; }
                            </style>
                            <script>
                                // El recuadro va debajo del select de órdenes de compra; aviso emergente una vez por OC y sesión del navegador.
                                (function () {
                                    var c = document.getElementById('entregasAviso');
                                    var lugar = document.getElementById('entregasAvisoLugar');
                                    if (lugar) { lugar.appendChild(c); }
                                    var llave = 'sialss.entregasAviso.' + c.getAttribute('data-oc') + '.' + c.textContent.length;
                                    try { if (sessionStorage.getItem(llave)) { return; } sessionStorage.setItem(llave, '1'); } catch (e) { /* sin almacenamiento */ }
                                    var t = Array.prototype.map.call(c.querySelectorAll('li'), function (li) { return '• ' + li.textContent; }).join('\n');
                                    setTimeout(function () {
                                        if (window.swal) { swal({title: 'Atención con las entregas', text: t, type: 'warning'}); } else { alert(t); }
                                    }, 300);
                                })();
                            </script>
                            <% } } %>
                            <div class="row" style="margin-top: 8px; margin-bottom: 8px;">
                                <label class="col-sm-2 text-right control-label" style="padding-top: 8px; font-size: 15px; font-weight: 600; color: var(--s-barra);">Clave</label>
                                <div class="col-sm-4">
                                    <select class="form-control" name="selectClave" id="selectClave" style="width: 100%;">
                                        <option>-Seleccione-</option>
                                        <%
                                            /**
                                             * Arroja las claves faltantes por
                                             * ingresar al sistema
                                             */
                                            try {
                                                con.conectar();
                                                rset2 = con.consulta("SELECT F_IdIsem, F_Clave, CONCAT(F_Clave, ' - ', F_ClaveSS) AS F_ClaveSS FROM tb_pedido_sialss WHERE F_NoCompra = '" + noCompra + "' AND F_Recibido = '0';");
                                                while (rset2.next()) {
                                        %>

                                        <option value="<%=rset2.getString(1)%>"><%=rset2.getString(3)%></option>

                                        <%
                                                    totalClaves++;
                                                }
                                                con.cierraConexion();
                                            } catch (Exception e) {

                                            }
                                        %>
                                    </select>
                                </div>
                                <div class="col-sm-2">
                                    <button class="btn btn-success btn-block" name="accion" value="seleccionaClave">Clave</button>
                                </div>
                                <div class="col-sm-2 col-sm-offset-2">
                                    <a href="#" class="btn btn-success btn-block" data-toggle="modal" data-target="#Rechazar">Rechazar</a>
                                </div>
                                    <%
                                        try {
                                            con.conectar();
                                            rset5 = con.consulta("SELECT C.F_Cb,C.F_ClaPro,M.F_DesPro,C.F_Lote,C.F_FecCad,C.F_Pz,F_IdCom, C.F_Costo, C.F_ImpTo, C.F_ComTot, C.F_FolRemi  FROM tb_compratemp C INNER JOIN tb_medica M ON C.F_ClaPro=M.F_ClaPro WHERE F_OrdCom='" + noCompra + "'");
                                            while (rset5.next()) {
                                                clavesCapturadas++;
                                            }
                                        } catch (Exception e) {
                                            Logger.getLogger("compraAuto3.jsp").log(Level.SEVERE, null, e);
                                        } finally {
                                            try {
                                                con.cierraConexion();
                                            } catch (Exception ex) {
                                                Logger.getLogger("compraAuto3.jsp").log(Level.SEVERE, null, ex);
                                            }
                                        }
                                    %>

                                    <script>document.getElementById('insumosIngresados').textContent = '<%=clavesCapturadas%>/<%=totalClaves%>';</script>

                            </div>

                            <div class="row">
                                <%
                                    try {
                                        con.conectar();
                                        rset2 = con.consulta("select s.F_Clave, m.F_DesPro, s.F_Lote, DATE_FORMAT(F_Cadu, '%d/%m/%Y'), s.F_Cant, F_IdIsem, F_Obser from tb_pedido_sialss s, tb_medica m where s.F_Clave = m.F_ClaPro and F_NoCompra = '" + rset.getString(1) + "' and F_StsPed = '1'");
                                        while (rset2.next()) {
                                            rset2.last();
                                        }
                                        rset2 = con.consulta("select s.F_Clave,s.F_ClaveSS, m.F_NomGen, s.F_Lote, DATE_FORMAT(F_Cadu, '%d/%m/%Y'), s.F_Cant, F_IdIsem, F_Obser,F_Proyecto ,m.F_PrePro, m.F_Concentracion, m.F_FormaFarm, m.F_DesProEsp, m.F_TipMed , IFNULL(COUNT(nc.F_ClaPro),'0') as nombreComercial FROM tb_pedido_sialss AS s INNER JOIN tb_medica AS m ON s.F_Clave = m.F_ClaPro LEFT JOIN tb_nombrecomercial AS nc ON s.F_Clave = nc.F_ClaPro where s.F_Clave = m.F_ClaPro and F_NoCompra = '" + rset.getString(1) + "' AND s.F_Proyecto='" + rset.getString(6) + "' and s.F_IdIsem = '" + sesion.getAttribute("claveSeleccionada") + "' ");
                                        while (rset2.next()) {
                                            claveProducto = rset2.getString(1);
                                            claveProductoSS = rset2.getString(2);
                                            TipoMed = rset2.getString(14);
                                            nomComercial = rset2.getInt(15);
                                            proyect = rset2.getString(9);

                                            ResultSet rsetTipo = con.consulta("SELECT M.F_ClaPro AS clave, CASE WHEN C.F_ClaPro = M.F_ClaPro  THEN 'CONTROLADO' WHEN R.F_ClaPro = M.F_ClaPro THEN 'RED_FRIA' WHEN A.F_ClaPro = M.F_ClaPro THEN 'APE' ELSE 'NORMAL' END 'INSUMO' FROM tb_medica AS M LEFT JOIN tb_ape AS A ON A.F_ClaPro = M.F_ClaPro LEFT JOIN tb_controlados AS C ON C.F_ClaPro = M.F_ClaPro LEFT JOIN tb_redfria AS R ON R.F_ClaPro = M.F_ClaPro WHERE M.F_ClaPro ='" + claveProducto + "';");
                                            while (rsetTipo.next()) {
                                                String tipoInsumo = rsetTipo.getString(2);

                                %>

                                <%-- Ficha de la clave elegida: clave, nombre y descripción (sin repetir si son iguales) y sus datos. --%>
                                <%
                                    String nombreClave = rset2.getString(3) == null ? "" : rset2.getString(3).trim();
                                    String descClave = rset2.getString(13) == null ? "" : rset2.getString(13).trim();
                                %>
                                <div class="col-sm-12">
                                <div class="sialss-ficha-clave">
                                    <div class="sialss-ficha-clave__cabeza">
                                        <span class="sialss-ficha-clave__clave"><%=rset2.getString(2)%></span>
                                        <span class="sialss-ficha-clave__nombre"><%=nombreClave%></span>
                                        <% if (!"NORMAL".equals(tipoInsumo)) {%><span class="label label-warning"><%=tipoInsumo.replace('_', ' ')%></span><% } %>
                                    </div>
                                    <% if (!descClave.isEmpty() && !descClave.equalsIgnoreCase(nombreClave)) {%>
                                    <div class="sialss-ficha-clave__desc"><%=descClave%></div>
                                    <% } %>
                                    <dl class="sialss-ficha-clave__datos">
                                        <div><dt>Presentación</dt><dd><%=rset2.getString(10)%></dd></div>
                                        <% if (TipoMed.contentEquals("2504")) {%>
                                        <div><dt>Concentración</dt><dd><%=rset2.getString(11)%></dd></div>
                                        <div><dt>Forma farmacéutica</dt><dd><%=rset2.getString(12)%></dd></div>
                                        <% } %>
                                    </dl>
                                </div>
                                </div>
                                <input name="tipoInsumo" id="tipoInsumo" value="<%=tipoInsumo%>" type="hidden"/>
                                <%
                                    }%>

                                <div class="col-sm-4">
                                    <div class="sialss-cantidad">
                                        <label for="cantRecibir">Cantidad a recibir</label>
                                        <input type="text" value="<%=formatter.format(rset2.getInt(6))%>" class="sialss-cantidad__valor" name="cantRecibir" id="cantRecibir" onclick="" readonly=""  onkeypress="return tabular(event, this)"/>
                                    </div>
                                </div>

                                <div class="col-sm-4">
                                    <div class="sialss-cantidad sialss-cantidad--recibida">
                                    <label for="cantRecibida">Cantidad recibida</label>
                                    <%
                                        int cantRecibida = 0;
                                        try {
                                            con.conectar();
                                            rset3 = con.consulta("select sum(F_CanCom) from tb_compra where F_OrdCom = '" + rset.getString(1) + "' and F_ClaPro = '" + rset2.getString(1) + "';");
                                            while (rset3.next()) {
                                                cantRecibida = cantRecibida + rset3.getInt(1);
                                            }
                                            rset3 = con.consulta("select sum(F_Pz) from tb_compratemp where F_OrdCom = '" + rset.getString(1) + "' and F_ClaPro = '" + rset2.getString(1) + "'; ");
                                            while (rset3.next()) {
                                                cantRecibida = cantRecibida + rset3.getInt(1);
                                            }
                                        } catch (Exception e) {
                                            Logger.getLogger("compraAuto3.jsp").log(Level.SEVERE, null, e);
                                        } finally {
                                            try {
                                                con.cierraConexion();
                                            } catch (Exception ex) {
                                                Logger.getLogger("compraAuto3.jsp").log(Level.SEVERE, null, ex);
                                            }
                                        }
                                    %>
                                    <input type="text" value="<%=formatter.format(cantRecibida)%>" class="sialss-cantidad__valor" name="cantRecibida" id="cantRecibida" onkeypress="return tabular(event, this)" onclick="" readonly=""/>
                                    <input type="text" value="<%=rset2.getString(1)%>" class="hidden" name="ClaPro" id="ClaPro" onclick="" readonly=""  onkeypress="return tabular(event, this)"/>
                                    <input type="text" value="<%=rset2.getString(2)%>" class="hidden" name="ClaProSS" id="ClaProSS" onclick="" readonly=""  onkeypress="return tabular(event, this)"/>
                                    </div>
                                </div>
                                <% int cantPendiente = Math.max(rset2.getInt(6) - cantRecibida, 0); %>
                                <div class="col-sm-4">
                                    <div class="sialss-cantidad<%= cantPendiente == 0 ? " sialss-cantidad--completa" : " sialss-cantidad--pendiente" %>">
                                        <span class="sialss-cantidad__etiqueta">Por recibir</span>
                                        <span class="sialss-cantidad__valor"><%=formatter.format(cantPendiente)%></span>
                                    </div>
                                </div>
                            </div>

                        </div>

                        <br>
                        <!-- 
                        Datos del Insumo 
                        -->            
                        <div class="panel-body">
                            <!--Menu-->
                            <ul class="nav nav-tabs" data-requiere-clave="ClaPro" data-bloquear="#datos,#cantidadesTab">
                                <li class="active"><a data-toggle="tab" href="#datos" style="color: black">Datos del Insumo</a></li>
                                <li><a data-toggle="tab" href="#cantidadesTab" style="color: black">Cantidades</a></li>
                                <li><a data-toggle="tab" href="#volumetriaTab" style="color: black">Volumetría <small>(opcional)</small></a></li>
                                <li><a data-toggle="tab" href="#registroSanitarioTab" style="color: black">Registro sanitario <small>(opcional)</small></a></li>
                                <li><a data-toggle="tab" href="#cartasTab" style="color: black">Cartas del proveedor <small>(opcional)</small></a></li>
                            </ul>
                            <br>
                            <!--Encabezado-->
                            <div class="tab-content" style="background-color: #f5f5f5; padding: 16px 16px 4px; border-radius: 6px;">
                                <div id="datos" class="tab-pane fade in active">

                                    <!--
                                   Datos del Insumo
                                    -->    
                                    <div class="row">
                                        <div class="col-md-6 form-group">
                                            <strong>Código de Barras</strong>
                                            <div class="sialss-campo-botones">
                                                <input type="text" value="<%=CodBar%>" class="form-control" name="codbar" id="codbar" onfocusout="buttonEnable()" onkeypress="return checkKey(event, this);" style="-webkit-text-security: disc;"/>
                                                <button class="btn btn-success" type="submit" name="accion" id="CodigoBarras" value="CodigoBarras" title="Buscar el código de barras">Buscar CB</button>
                                                <button class="btn btn-default" type="submit" name="accion" id="GeneraCodigo" value="GeneraCodigo" title="Generar código de barras"><span class="glyphicon glyphicon-barcode"></span> Generar</button>
                                            </div>
                                        </div>
                                        <div class="col-md-6 form-group">
                                            <strong>Confirmar Código de Barras</strong>
                                            <input type="text" value="<%=CodBar%>" class="form-control" id="confirm-codbar" onclick="" onkeypress="return checkKey(event, this);" onpaste="return false" onfocusout="confirmaCampo('codbar')"/>
                                        </div>
                                    </div>

                                    <%
                                        int contadorLotes = 0;
                                        String idMarca = "";
                                        if (!CodBar.equals("")) {
                                            try {
                                                con.conectar();
                                                rset3 = con.consulta("select F_Cb, F_ClaPro, F_ClaLot, F_FecCad, F_FecFab, F_ClaMar from tb_lote where F_Cb='" + CodBar + "' AND F_ClaPro='" + claveProducto + "' group by F_ClaPro,F_ClaLot, F_FecCad");
                                                while (rset3.next()) {
                                                    contadorLotes++;
                                                }
                                            } catch (Exception e) {
                                                Logger.getLogger("compraAuto3.jsp").log(Level.SEVERE, null, e);
                                            } finally {
                                                try {
                                                    con.cierraConexion();
                                                } catch (Exception ex) {
                                                    Logger.getLogger("compraAuto3.jsp").log(Level.SEVERE, null, ex);
                                                }
                                            }
                                        }
                                        if (contadorLotes > 1) {
                                    %>
                                    Lote
                                    <input type="text" value="<%=Lote%>" onfocusout="buttonEnable()" class="form-control" name="lot" id="lot" onkeypress="return tabular(event, this)"/>
                                    <select class="form-control" name="list_lote" id="list_lote"  onchange="cambiaLoteCadu(this);" onkeypress="return tabular(event, this)">
                                        <option>--Lote--</option>
                                        <%
                                            if (!CodBar.equals("")) {
                                                try {
                                                    con.conectar();
                                                    rset3 = con.consulta("select F_Cb, F_ClaPro, F_ClaLot, F_FecCad, F_FecFab, F_ClaMar from tb_lote where F_Cb='" + CodBar + "' AND F_ClaPro='" + claveProducto + "' group by F_ClaLot, F_FecCad");
                                                    while (rset3.next()) {
                                                        idMarca = rset3.getString(6);
                                        %>
                                        <option><%=rset3.getString(3)%></option>
                                        <%
                                                    }
                                                } catch (Exception e) {
                                                    Logger.getLogger("compraAuto3.jsp").log(Level.SEVERE, null, e);
                                                } finally {
                                                    try {
                                                        con.cierraConexion();
                                                    } catch (Exception ex) {
                                                        Logger.getLogger("compraAuto3.jsp").log(Level.SEVERE, null, ex);
                                                    }
                                                }
                                            }
                                        %>
                                    </select>

                                    Caducidad:
                                    <input type="text" value="<%=Cadu%>" onfocusout="buttonEnable()" data-date-format="dd/mm/yyyy" class="form-control" name="cad" id="cad" onclick="" onKeyPress="
                                            return LP_data(event, this);
                                            anade(this, event);
                                            return tabular(event, this);
                                           " maxlength="10" onblur="validaCadu();"/>
                                    <select class="form-control" name="list_cadu" id="list_cadu">
                                        <option>--Caducidad--</option>
                                        <%
                                            if (!CodBar.equals("")) {
                                                try {
                                                    con.conectar();
                                                    rset3 = con.consulta("select F_Cb, F_ClaPro, F_ClaLot, DATE_FORMAT(F_FecCad,'%d/%m/%Y'), F_FecFab, F_ClaMar from tb_lote where F_Cb='" + CodBar + "' AND F_ClaPro='" + claveProducto + "'  group by F_ClaLot, F_FecCad");
                                                    while (rset3.next()) {
                                        %>
                                        <option><%=rset3.getString(4)%></option>
                                        <%
                                                    }
                                                } catch (Exception e) {
                                                    Logger.getLogger("compraAuto3.jsp").log(Level.SEVERE, null, e);
                                                } finally {
                                                    try {
                                                        con.cierraConexion();
                                                    } catch (Exception ex) {
                                                        Logger.getLogger("compraAuto3.jsp").log(Level.SEVERE, null, ex);
                                                    }
                                                }
                                            }
                                        %>
                                    </select>

                                    <%
                                    } else {
                                    %>
                                    <%
                                        if (!CodBar.equals("")) {
                                            try {
                                                con.conectar();
                                                rset3 = con.consulta("select F_Cb, F_ClaPro, F_ClaLot, F_FecCad, F_FecFab, F_ClaMar from tb_lote where F_Cb='" + CodBar + "' AND F_ClaPro='" + claveProducto + "' group by F_ClaLot, F_FecCad");
                                                while (rset3.next()) {
                                                    idMarca = rset3.getString(6);
                                                    Lote = rset3.getString(3);
                                                }
                                            } catch (Exception e) {
                                                Logger.getLogger("compraAuto3.jsp").log(Level.SEVERE, null, e);
                                            } finally {
                                                try {
                                                    con.cierraConexion();
                                                } catch (Exception ex) {
                                                    Logger.getLogger("compraAuto3.jsp").log(Level.SEVERE, null, ex);
                                                }
                                            }
                                        }
                                    %>
                                    <div class="row">
                                        <div class="col-md-6 form-group">
                                            <strong>Lote</strong>
                                            <input type="text" value="<%=Lote%>" onfocusout="buttonEnable()" class="form-control" name="lot" id="lot" onkeypress="return tabular(event, this)" style="-webkit-text-security: disc;" autocomplete="off"/>
                                            <%
                                                if (!CodBar.equals("")) {
                                                    try {
                                                        con.conectar();
                                                        rset3 = con.consulta("select F_Cb, F_ClaPro, F_ClaLot, DATE_FORMAT(F_FecCad,'%d/%m/%Y'), F_FecFab, F_ClaMar from tb_lote where F_Cb='" + CodBar + "' AND F_ClaPro='" + claveProducto + "' group by F_ClaLot, F_FecCad");
                                                        while (rset3.next()) {
                                                            Cadu = rset3.getString(4);
                                                        }
                                                    } catch (Exception e) {
                                                        Logger.getLogger("compraAuto3.jsp").log(Level.SEVERE, null, e);
                                                    } finally {
                                                        try {
                                                            con.cierraConexion();
                                                        } catch (Exception ex) {
                                                            Logger.getLogger("compraAuto3.jsp").log(Level.SEVERE, null, ex);
                                                        }
                                                    }
                                                }
                                            %>
                                        </div>
                                        <div class="col-md-6 form-group">
                                            <strong>Confirmar Lote</strong>
                                            <input type="text" class="form-control" name="lot" id="confirm-lot" onkeypress="return tabular(event, this)" onpaste="return false" onfocusout="confirmaCampo('lot')" autocomplete="off"/>
                                        </div>
                                    </div>
                                    <div class="row">
                                        <div class="col-md-6 form-group">
                                            <strong>Caducidad</strong>
                                            <input type="date" value="<%=Cadu%>" onfocusout="buttonEnable()" min="<%=LocalDate.now().plusDays(30)%>" class="form-control" name="cad" id="cad" onpaste="return false" onkeypress="return false;" maxlength="10" style="-webkit-text-security: disc;" autocomplete="off" onchange="validaCad(this.value)"/>

                                        </div>
                                        <div class="col-md-6 form-group">
                                            <strong>Confirmar Caducidad</strong>
                                            <input type="date" min="<%= LocalDate.now().plusDays(30)%>" class="form-control" id="confirm-cad" onpaste="return false"  maxlength="10" onfocusout="confirmaCampo('cad')" autocomplete="off"/>

                                            <%
                                                }
                                            %>
                                        </div>
                                    </div>
                                    <div class="row" id="marca">
                                        <div class="col-md-6 form-group">
                                            <strong>Marca</strong>
                                            <div class="sialss-campo-botones">
                                            <div class="sialss-campo-botones__campo">
                                            <select class="form-control" name="list_marca" onfocusout="buttonEnable()" onKeyPress="return tabular(event, this)" id="list_marca" style="width: 100%;">
                                                <option value="">Marca</option>
                                                <%
                                                    try {
                                                        con.conectar();
                                                        //ResultSet rset3 = con.consulta("SELECT F_ClaMar,F_DesMar FROM tb_marca order by F_DesMar");
                                                        rset3 = con.consulta("SELECT F_ClaMar,F_DesMar FROM tb_marca where F_DesMar <> '' order by F_DesMar");
                                                        while (rset3.next()) {
                                                %>
                                                <option value="<%=rset3.getString("F_ClaMar")%>"
                                                        <%
                                                            if (rset3.getString("F_ClaMar").equals(idMarca)) {
                                                                out.println("selected");
                                                            }
                                                        %>
                                                        ><%=rset3.getString("F_DesMar")%></option>
                                                <%

                                                        }
                                                    } catch (Exception e) {
                                                        Logger.getLogger("compraAuto3.jsp").log(Level.SEVERE, null, e);
                                                    } finally {
                                                        try {
                                                            con.cierraConexion();
                                                        } catch (Exception ex) {
                                                            Logger.getLogger("compraAuto3.jsp").log(Level.SEVERE, null, ex);
                                                        }
                                                    }
                                                %>
                                            </select>
                                            </div>
                                                <button class="btn btn-default" type="submit" value="refresh" name="accion" title="Actualizar la lista de marcas" aria-label="Actualizar la lista de marcas"><span class="glyphicon glyphicon-refresh"></span></button>
                                                <a href="../marcas.jsp" class="btn btn-success" target="_blank" title="Dar de alta una marca"><span class="glyphicon glyphicon-plus"></span> Alta</a>
                                            </div>
                                            <input value="<%=rset.getString("p.F_ClaProve")%>" name="claPro" id="claPro" class="hidden" onkeypress="return tabular(event, this)" />
                                        </div>
                                        <div class="col-md-6 form-group">
                                            <strong>Confirmar Marca</strong>
                                            <select class="form-control"  onKeyPress="return tabular(event, this)" id="confirm-list_marca" onfocusout="confirmaCampo('list_marca')">
                                                <option value="">Marca</option>
                                                <%
                                                    try {
                                                        con.conectar();
                                                        //ResultSet rset3 = con.consulta("SELECT F_ClaMar,F_DesMar FROM tb_marca order by F_DesMar");
                                                        rset3 = con.consulta("SELECT F_ClaMar,F_DesMar FROM tb_marca where F_DesMar <> '' order by F_DesMar");
                                                        while (rset3.next()) {
                                                %>
                                                <option value="<%=rset3.getString("F_ClaMar")%>"
                                                        <%
                                                            if (rset3.getString("F_ClaMar").equals(idMarca)) {
                                                                out.println("selected");
                                                            }
                                                        %>
                                                        ><%=rset3.getString("F_DesMar")%></option>
                                                <%

                                                        }
                                                    } catch (Exception e) {
                                                        Logger.getLogger("compraAuto3.jsp").log(Level.SEVERE, null, e);
                                                    } finally {
                                                        try {
                                                            con.cierraConexion();
                                                        } catch (Exception ex) {
                                                            Logger.getLogger("compraAuto3.jsp").log(Level.SEVERE, null, ex);
                                                        }
                                                    }
                                                %>
                                            </select>
                                        </div>
                                    </div>



                                    <div class="row">

                                        <input value="<%=rset.getString("p.F_ClaProve")%>" name="claPro" id="claPro" class="hidden" onkeypress="return tabular(event, this)" />
                                    </div>

                                    <div class="row">
                                        <div class="col-sm-3 form-group">
                                            <strong>Estado del lote</strong>
                                            <select class="form-control" name="F_IdEstatus" id="F_IdEstatus" title="Por defecto VIGENTE; cámbielo solo si el lote llega en otro estado">
                                                <%=mx.medalfa.sialss.inventario.EstatusLote.opciones(mx.medalfa.sialss.inventario.EstatusLote.MEDICAMENTO, null)%>
                                            </select>
                                        </div>
                                        <div class="col-sm-2 form-group">
                                            <strong>Origen</strong>
                                            <select class="form-control" name="F_Origen" id="F_Origen"  onchange="validaOS(this.value)">
                                                <%
                                                    try {
                                                        con.conectar();
                                                        int IdOrigen = rset.getInt(8);

                                                        if (IdOrigen == 21) {
                                                            rset3 = con.consulta("SELECT F_ClaOri,F_DesOri FROM tb_origen where F_ClaOri = 21;");
                                                        } else {
                                                            rset3 = con.consulta("SELECT F_ClaOri,F_DesOri FROM tb_origen where F_ClaOri not in (21);");
                                                        }

                                                        while (rset3.next()) {
                                                %>
                                                <option value="<%=rset3.getString(1)%>"><%=rset3.getString(2)%></option>
                                                <%
                                                        }
                                                    } catch (Exception e) {
                                                        Logger.getLogger("compraAuto3.jsp").log(Level.SEVERE, null, e);
                                                    } finally {
                                                        try {
                                                            con.cierraConexion();
                                                        } catch (Exception ex) {
                                                            Logger.getLogger("compraAuto3.jsp").log(Level.SEVERE, null, ex);
                                                        }
                                                    }
                                                %>
                                            </select>
                                        </div>
                                        <div class="col-sm-2 form-group">
                                            <strong>Costo</strong>
                                            <input name="F_Costo" id="F_Costo" type="text" class="form-control" inputmode="decimal" placeholder="0.00"
                                                   title="Hasta 5 cifras enteras y 2 decimales (máximo 99,999.99)"
                                                   oninput="this.value = this.value.replace(/[^\d.]/g, ''); var ok = this.value === '' || /^\d{1,5}(\.\d{1,2})?$/.test(this.value); this.parentNode.classList.toggle('has-error', !ok); document.getElementById('F_CostoAyuda').style.display = ok ? 'none' : 'block';" />
                                            <span id="F_CostoAyuda" class="help-block" style="display: none;">Máximo 99,999.99 (5 cifras enteras y 2 decimales).</span>
                                            <% Object avisoCosto = sesion.getAttribute("avisoCosto");
                                               if (avisoCosto != null) { sesion.removeAttribute("avisoCosto"); %>
                                            <span class="help-block text-danger" role="alert"><%=avisoCosto%></span>
                                            <script>setTimeout(function () { alert(<%= "\"" + avisoCosto.toString().replace("\"", "\\\"") + "\"" %>); }, 300);</script>
                                            <% } %>

                                        </div>

                                        <div class="col-sm-2 form-group">
                                            <strong>Proyecto</strong>
                                            <select class="form-control" name="F_Proyectos" id="F_Proyectos">
                                                <%                                            try {
                                                        con.conectar();

                                                        rset3 = con.consulta("SELECT * FROM tb_proyectos where F_Id='" + proyect + "';");
                                                        while (rset3.next()) {
                                                %>
                                                <option value="<%=rset3.getString(1)%>"><%=rset3.getString(2)%></option>
                                                <%
                                                        }
                                                    } catch (Exception e) {
                                                        Logger.getLogger("compraAuto3.jsp").log(Level.SEVERE, null, e);
                                                    } finally {
                                                        try {
                                                            con.cierraConexion();
                                                        } catch (Exception ex) {
                                                            Logger.getLogger("compraAuto3.jsp").log(Level.SEVERE, null, ex);
                                                        }
                                                    }
                                                %>
                                            </select>
                                        </div>



                                        <div class="col-sm-3 form-group">
                                            <strong>Nombre Comercial</strong>
                                            <%if (nomComercial > 0) {%>
                                            <select class="form-control" name="lMarcaR" onfocusout="buttonEnable()" onKeyPress="return tabular(event, this)" id="lMarcaR" >   
                                                <option value="">Nombre Comercial</option>
                                                <%
                                                    try {
                                                        con.conectar();

                                                        rset3 = con.consulta("select F_Id,F_NombreComercial from tb_nombrecomercial where F_ClaPro = " + claveProducto);
                                                        while (rset3.next()) {
                                                %>
                                                <option value="<%=rset3.getString("F_NombreComercial")%>"><%=rset3.getString("F_NombreComercial")%></option>
                                                <%

                                                        }
                                                    } catch (Exception e) {
                                                        Logger.getLogger("compraAuto3.jsp").log(Level.SEVERE, null, e);
                                                    } finally {
                                                        try {
                                                            con.cierraConexion();
                                                        } catch (Exception ex) {
                                                            Logger.getLogger("compraAuto3.jsp").log(Level.SEVERE, null, ex);
                                                        }
                                                    }
                                                %>
                                            </select>  
                                            <%      } else {%>
                                            <select class="form-control" name="MarcaR" id="lMarcaR" disabled="" required="false"> 
                                                <option value="">Nombre Comercial</option>
                                            </select>
                                            <%  }  %>                                        

                                        </div>    
                                    </div>
                                    <br>
                                    <!--
                                  
                                   <div class="row">
                                       <div class="col-sm-4">
                                           <strong>Orden de Suministro:</strong>
                                           <input name="ordenSuministro" maxlength="40" id="ordenSuministro" type="text" onfocusout="buttonEnable()" class="form-control" onkeypress="return tabular(event, this)" onpaste="return false" style="-webkit-text-security: disc;" autocomplete="off" />
                                       </div>
                                       <div class="col-sm-4">
                                           <strong>Confirmar Orden de Suministro:</strong>
                                           <input name="confirm-ordenSuministro" maxlength="40" id="confirm-ordenSuministro" type="text" class="form-control" onkeypress="return tabular(event, this)" onpaste="return false" onfocusout="confirmaCampo('ordenSuministro')" autocomplete="off"/>
                                       </div>
                                   </div  >
                                   <div class="row">
                                       <div class="col-sm-4">
                                           <strong>Carta Canje:</strong>                                            
                                           <input name="cartaCanje" id="cartaCanje" type="text" maxlength="50" class="form-control" onkeypress="return tabular(event, this)"/>
                                       </div>
                                       <div class="col-sm-4">
                                           <strong> Unidad:</strong>
                                           <select class="form-control" name="unidadFonsabi" id="unidadFonsabi"  onChange="validaUnidad(this.value)" onfocusout="buttonEnable()" onKeyPress="return tabular(event, this)" >
                                               <option value="S/U">Sin conocimiento de unidad destino</option>
                                    <%
                                        try {
                                            con.conectar();

                                            rset3 = con.consulta("SELECT * FROM tb_uniatn AS U WHERE U.F_ClaCli LIKE '%%AI' AND F_StsCli = 'A';");
                                            while (rset3.next()) {
                                    %>
                                    <option value="<%=rset3.getString(1)%>"><%=rset3.getString(2)%></option>
                                    <%
                                            }
                                        } catch (Exception e) {
                                            Logger.getLogger("compraAuto3.jsp").log(Level.SEVERE, null, e);
                                        } finally {
                                            try {
                                                con.cierraConexion();
                                            } catch (Exception ex) {
                                                Logger.getLogger("compraAuto3.jsp").log(Level.SEVERE, null, ex);
                                            }
                                        }
                                    %>
                                </select>
                            </div>

                        </div>
                                
                                    -->
                                </div>


                                <!--
                                CANTIDADES
                                -->    
                                <div id="cantidadesTab" class="tab-pane fade">

                                    <h5><strong>Tarimas Completas</strong></h5>
                                    <div class="row form-inline" style="text-align: right;">
                                        <div class="col-md-4">
                                            <div class="form-group">
                                                <label for="tarimas">Tarimas</label>
                                                <input type="text" class="form-control" onfocusout="buttonEnable()" onpaste="return false" id="TarimasC" name="TarimasC" placeholder="0" onKeyPress="return justNumbers(event);
                                                        return handleEnter(event);" onkeyup="totalPiezas()" onclick="" style="-webkit-text-security: disc;">
                                            </div>
                                        </div>
                                        <div class="col-md-4">
                                            <div class="form-group">
                                                <label for="tarimas">Cajas x Tarima</label>
                                                <input type="text" class="form-control" onfocusout="buttonEnable()" id="CajasxTC" onpaste="return false" name="CajasxTC" placeholder="0" onKeyPress="return justNumbers(event);" onkeyup="totalPiezas()" onclick="" 
                                                       style="-webkit-text-security: disc;">
                                            </div>
                                        </div>
                                        <div class="col-md-4">
                                            <div class="form-group">
                                                <label for="PzsxCC">Piezas x Caja</label>
                                                <input type="text" class="form-control" onfocusout="buttonEnable()" id="PzsxCC" name="PzsxCC" onpaste="return false" placeholder="0" onKeyPress="return justNumbers(event);" onkeyup="totalPiezas()" onclick=""
                                                       style="-webkit-text-security: disc;">
                                            </div>
                                        </div>
                                    </div>
                                    <hr>
                                    <h5><strong>Tarimas Incompletas</strong></h5>
                                    <div class="row form-inline" style="text-align: right;">
                                        <div class="col-md-4">
                                            <div class="form-group">
                                                <label for="tarimasI">Tarimas</label>
                                                <input type="text" class="form-control" id="TarimasI" name="TarimasI" placeholder="0" onpaste="return false" onKeyPress="return justNumbers(event);
                                                        return handleEnter(event);" onkeyup="totalPiezas()" onfocusout="buttonEnable()" style="-webkit-text-security: disc;">
                                            </div>
                                        </div>
                                        <div class="col-md-4">
                                            <div class="form-group">
                                                <label for="CajasxTI">Cajas x Tarima</label>
                                                <input type="text" class="form-control" id="CajasxTI" name="CajasxTI" placeholder="0" onpaste="return false" onKeyPress="return justNumbers(event);
                                                        return handleEnter(event);" onkeyup="totalPiezas()" onfocusout="buttonEnable()" style="-webkit-text-security: disc;"> 
                                            </div>
                                        </div>
                                        <div class="col-md-4">
                                            <div class="form-group">
                                                <label for="Resto">Resto</label>
                                                <input type="text" class="form-control" id="Resto" name="Resto" placeholder="0" onpaste="return false" onKeyPress="return justNumbers(event);
                                                        return handleEnter(event);" onkeyup="totalPiezas()" onfocusout="buttonEnable()" style="-webkit-text-security: disc;">
                                            </div>
                                        </div>
                                    </div>
                                    <div class="row form-inline" style="text-align: right;">
                                        <div class="col-md-4">
                                            <div class="form-group">
                                                <label for="factor">Factor de Empaque</label>
                                                <input type="text" class="form-control" id="factorEmpaque" name="factorEmpaque" value="1" onKeyPress="return justNumbers(event);
                                                        return handleEnter(event);" onkeyup="totalPiezas()" onpaste="return false" onfocusout="buttonEnable()" style="-webkit-text-security: disc;">
                                            </div>
                                        </div>
                                    </div>

                                    <hr>
                                    <h5><strong>Totales</strong></h5>
                                    <div class="row form-inline" style="text-align: right;">
                                        <div class="col-md-4">
                                            <div class="form-group">
                                                <label for="Tarimas">Tarimas</label>
                                                <input type="text" class="form-control" id="Tarimas" name="Tarimas" placeholder="0" onpaste="return false" readonly="" onKeyPress="return justNumbers(event);
                                                        return handleEnter(event);" onkeyup="totalPiezas()" onclick="">
                                            </div>
                                        </div>
                                        <div class="col-md-4">
                                            <div class="form-group">
                                                <label for="Cajas">Cajas Completas</label>
                                                <input type="text" class="form-control" id="Cajas" name="Cajas" placeholder="0" onpaste="return false" readonly="" onKeyPress="return justNumbers(event);
                                                        return handleEnter(event);" onkeyup="totalPiezas()" onclick="">
                                            </div>
                                        </div>
                                        <div class="col-md-4">
                                            <div class="form-group">
                                                <label for="CajasIn">Cajas Incompletas</label>
                                                <input type="text" class="form-control" id="CajasIn" name="CajasIn" placeholder="0" onpaste="return false" readonly="" onKeyPress="return justNumbers(event);
                                                        return handleEnter(event);" onkeyup="totalPiezas()" onclick="">
                                            </div>
                                        </div>
                                        <br>
                                    </div>

                                    <div class="row form-inline" style="text-align: right;">
                                        <div class="col-md-4">
                                            <div class="form-group">
                                                <label for="TCajas">Total Cajas</label>
                                                <input type="text" class="form-control" id="TCajas" name="TCajas" placeholder="0" onpaste="return false" readonly="" onKeyPress="return justNumbers(event);
                                                        return handleEnter(event);" onkeyup="totalPiezas()" onclick="">
                                            </div>
                                        </div>
                                        <div class="col-md-4">
                                            <div class="form-group">
                                                <label for="Piezas">Piezas</label>
                                                <input type="text" class="form-control" id="Piezas" name="Piezas" placeholder="0" onpaste="return false" readonly="" onKeyPress="return justNumbers(event);
                                                        return handleEnter(event);" onkeyup="totalPiezas()" onclick="">
                                            </div>
                                        </div>

                                    </div>
                                    <hr>
                                    <h4><strong>Confirmar cantidades</strong></h4>
                                    <h5><strong>Tarimas Completas</strong></h5>
                                    <div class="row form-inline" style="text-align: right;">
                                        <div class="col-md-4">
                                            <div class="form-group">
                                                <label for="confirm-tarimas">Tarimas</label>
                                                <input type="text" class="form-control" id="confirm-TarimasC"  onpaste="return false" placeholder="0" onKeyPress="return justNumbers(event);
                                                        return handleEnter(event);" onfocusout="confirmaCampo('TarimasC')" onclick="">
                                            </div>
                                        </div>
                                        <div class="col-md-4">
                                            <div class="form-group">
                                                <label for="confirm-">Cajas x Tarima</label>
                                                <input type="text" class="form-control" id="confirm-CajasxTC" placeholder="0" onpaste="return false" onKeyPress="return justNumbers(event);" onclick="" 
                                                       onfocusout="confirmaCampo('CajasxTC')">
                                            </div>
                                        </div>
                                        <div class="col-md-4">
                                            <div class="form-group">
                                                <label for="tarimas">Piezas x Caja</label>
                                                <input type="text" class="form-control" id="confirm-PzsxCC"  placeholder="0" onpaste="return false" onKeyPress="return justNumbers(event);" onclick=""
                                                       onfocusout="confirmaCampo('PzsxCC')">
                                            </div>
                                        </div>
                                    </div>
                                    <hr>
                                    <h5><strong>Tarimas Incompletas</strong></h5>
                                    <div class="row form-inline" style="text-align: right;">
                                        <div class="col-md-4">
                                            <div class="form-group">
                                                <label for="confirm-tarimasI">Tarimas</label>
                                                <input type="text" class="form-control" id="confirm-TarimasI"  placeholder="0" onpaste="return false" onKeyPress="return justNumbers(event);
                                                        return handleEnter(event);" onfocusout="confirmaCampo('TarimasI')">
                                            </div>
                                        </div>
                                        <div class="col-md-4">
                                            <div class="form-group">
                                                <label for="confirm-CajasxTI">Cajas x Tarima</label>
                                                <input type="text" class="form-control" id="confirm-CajasxTI" placeholder="0" onpaste="return false" onKeyPress="return justNumbers(event);
                                                        return handleEnter(event);" onclick="" onfocusout="confirmaCampo('CajasxTI')"> 
                                            </div>
                                        </div>
                                        <div class="col-md-4">
                                            <div class="form-group">
                                                <label for="confirm-Resto">Resto</label>
                                                <input type="text" class="form-control" id="confirm-Resto"  placeholder="0" onpaste="return false" onKeyPress="return justNumbers(event);
                                                        return handleEnter(event);" onclick="" onfocusout="confirmaCampo('Resto')">
                                            </div>
                                        </div>
                                        <br>
                                    </div>
                                    <br>
                                    <div class="row form-inline" style="text-align: right;">
                                        <div class="col-md-4">
                                            <div class="form-group">
                                                <label for="confirm-factor">Factor de Empaque</label>
                                                <input type="text" class="form-control" id="confirm-factorEmpaque" onpaste="return false" value="1" onKeyPress="return justNumbers(event);
                                                        return handleEnter(event);" onclick="" onfocusout="confirmaCampo('factorEmpaque')">
                                            </div>
                                        </div>
                                    </div>
                                </div>
                                <%-- Volumetría opcional (jspf/volumetriaCaptura.jspf): pestaña propia, igual que en la Entrada manual. --%>
                                <div id="volumetriaTab" class="tab-pane fade">
                                    <%@include file="../jspf/volumetriaCaptura.jspf" %>
                                </div>
                                <%-- Registro sanitario opcional (jspf/registroSanitarioCaptura.jspf). --%>
                                <div id="registroSanitarioTab" class="tab-pane fade">
                                    <%@include file="../jspf/registroSanitarioCaptura.jspf" %>
                                </div>
                                <%-- Cartas de vicios ocultos y carta canje (opcionales) con su PDF; ligadas a OC + remisión + proveedor. --%>
                                <div id="cartasTab" class="tab-pane fade">
                                    <% request.setAttribute("cartasIdOrden", "folio"); request.setAttribute("cartasIdRemision", "folioRemi");
                                       request.setAttribute("cartasIdProveedor", "claPro"); request.setAttribute("cartasIdClave", "ClaPro");
                                       request.setAttribute("cartasIdLote", "lot"); request.setAttribute("cartasIdCaducidad", "cad"); %>
                                    <%@include file="../jspf/cartasProveedor.jspf" %>
                                </div>
                            </div>


                            <h5><strong>Observaciones</strong></h5>
                            <%-- Solo lectura (no disabled, para que siempre se envíe) hasta que estén los datos del insumo y las cantidades. --%>
                            <textarea class="form-control" id="Obser" name="Obser" readonly="" placeholder="Capture primero los datos del insumo y las cantidades."></textarea>
                            <script>
                                (function () {
                                    function val(id) { var e = document.getElementById(id); return e ? String(e.value || '').trim() : ''; }
                                    function elegido(id) { var v = val(id); return v !== '' && v !== '-'; }
                                    function numero(id) { var n = parseFloat(val(id).replace(/,/g, '')); return isNaN(n) ? 0 : n; }
                                    function actualizarObser() {
                                        var o = document.getElementById('Obser');
                                        if (!o) { return; }
                                        var listo = elegido('lot') && elegido('cad') && elegido('list_marca') && elegido('F_Proyectos')
                                                && /^\d{1,5}(\.\d{1,2})?$/.test(val('F_Costo').replace(/,/g, ''))
                                                && numero('Piezas') > 0;
                                        o.readOnly = !listo;
                                        o.placeholder = listo ? '' : 'Capture primero los datos del insumo y las cantidades.';
                                        o.style.backgroundColor = listo ? '' : '#eee';
                                    }
                                    window.actualizarObser = actualizarObser;
                                    // Piezas lo calcula totalPiezas() en keyup; por eso se revisa después de cada evento.
                                    ['input', 'change', 'keyup', 'focusout'].forEach(function (ev) {
                                        document.addEventListener(ev, function (e) {
                                            if (e.target && e.target.id !== 'Obser') { setTimeout(actualizarObser, 0); }
                                        }, true);
                                    });
                                    actualizarObser();
                                    window.addEventListener('load', actualizarObser);
                                })();
                            </script>

                            <hr/>
                            <div class="row">
                                <%
                                    //if (tipo.equals("2") || tipo.equals("3") || tipo.equals("1")) {
                                %>

                                <h4 class="col-sm-2 text-right">Folio de Remisión:</h4>
                                <div class="col-sm-4"><input class="form-control" value="<%=folioRemi%>" name="folioRemi" id="folioRemi" maxlength="40" title="Máximo 40 caracteres" onkeypress="return tabular(event, this)" /></div>

                                <div class="col-sm-6">          
                                    <button class="btn btn-block btn-success" name="accion" id="accion" value="guardarLote" onclick="return validaCompra();" >Guardar Lote</button>
                                </div>
                                <%
                                    // }
                                %>
                            </div>



                            <%
                                    }
                                    con.cierraConexion();
                                } catch (Exception e) {
                                    Logger.getLogger("compraAuto3.jsp").log(Level.SEVERE, null, e);
                                } finally {
                                    try {
                                        con.cierraConexion();
                                    } catch (Exception ex) {
                                        Logger.getLogger("compraAuto3.jsp").log(Level.SEVERE, null, ex);
                                    }
                                }
                            %>
                        </div>
                    </div>
                </div>
            </form>
            <% } else {  %>      

            <div class="row">
                <div class="panel panel-default">
                    <div class="panel-heading">
                        <div class="row">
                            <h4 class="col-sm-3">Fecha vencida:</h4>
                            <div class="col-sm-2" style="width: 61%;"><h4>La orden de compra que desea ver ya ha llegado a su fecha de vencimiento si desea continuar porfavor de comunicarse con soporte a compras.</h4></div>
                        </div>
                    </div>
                    <hr/>
                </div>
            </div>    

            <%
                        }
                    }
                } catch (Exception e) {
                    Logger.getLogger("compraAuto3.jsp").log(Level.SEVERE, null, e);
                } finally {
                    try {
                        con.cierraConexion();
                    } catch (Exception ex) {
                        Logger.getLogger("compraAuto3.jsp").log(Level.SEVERE, null, ex);
                    }
                }
            %>
            <div class="row">
                <div class="table-responsive">
                    <table class="table table-bordered table-striped" style="width: 100%">
                        <thead>
                        <th>Remisión</th>
                        <th><a name="ancla"></a>Código de Barras</th>
                        <th>CLAVE</th>
                        <th>Descripción</th>  
                        <th>Presentación</th>
                        <th>Lote</th>
                        <th>Caducidad</th>
                        <th>Estado del lote</th>
                        <!--<th>Carta canje</th>
                        <th>Orden de suministro</th>-->
                        <th>Nombre comercial</th>
                        <th>Cantidad</th>                      
                        <th>Costo U.</th>                     
                        <th>IVA</th>                       
                        <th>Importe</th>
                        <th></th>
                        </thead>
                        <%
                            int banCompra = 0;
                            try {
                                con.conectar();
                                rset = con.consulta("SELECT C.F_Cb,C.F_ClaPro,M.F_DesPro,C.F_Lote,C.F_FecCad,C.F_Pz,F_IdCom, C.F_Costo, C.F_ImpTo, C.F_ComTot, C.F_FolRemi, M.F_PrePro, C.F_OrdenSuministro, C.F_CartaCanje, C.F_MarcaComercial, IFNULL(EL.F_Estatus, '') AS estatusLote FROM tb_compratemp C INNER JOIN tb_medica M ON C.F_ClaPro=M.F_ClaPro LEFT JOIN tb_estatus_lote EL ON EL.F_IdEstatus = C.F_IdEstatus WHERE F_OrdCom='" + noCompra + "' and F_Estado = '1'");
                                while (rset.next()) {
                                    banCompra = 1;
                        %>
                        <tbody>
                        <td><%=rset.getString("C.F_FolRemi")%></td>
                        <td><%=rset.getString(1)%></td>
                        <td><%=rset.getString(2)%></td>              
                        <td><%=rset.getString(3)%></td>
                        <td><%=rset.getString(12)%></td>
                        <td><%=rset.getString(4)%></td>
                        <td><%=df3.format(df2.parse(rset.getString(5)))%></td>
                        <td><%=rset.getString("estatusLote")%></td>
                         <!--<td><%=rset.getString("C.F_CartaCanje")%></td>
                        <td><%=rset.getString(13)%></td>-->
                        <td><%=rset.getString("C.F_MarcaComercial")%></td>
                        <td><%=formatter.format(rset.getDouble(6))%></td>
                        <td><%=formatterDecimal.format(rset.getDouble("C.F_Costo"))%></td>
                        <td><%=formatterDecimal.format(rset.getDouble("C.F_ImpTo"))%></td>          
                        <td><%=formatterDecimal.format(rset.getDouble("C.F_ComTot"))%></td>              
                        <td>

                            <form method="get" action="../ModificacionesHH">
                                <input name="id" type="text" style="" class="hidden" value="<%=rset.getString(7)%>" />
                                <button class="btn btn-warning" name="accion" value="modificarCompraAuto"><span class="glyphicon glyphicon-pencil" ></span></button>
                                <button class="btn btn-success" onclick="return confirm('¿Seguro de que desea eliminar?');" name="accion" value="eliminarCompraAuto"><span class="glyphicon glyphicon-remove"></span>
                                </button>
                            </form>
                        </td>
                        </body>
                        <%
                                }
                            } catch (Exception e) {
                                Logger.getLogger("compraAuto3.jsp").log(Level.SEVERE, null, e);
                            } finally {
                                try {
                                    con.cierraConexion();
                                } catch (Exception ex) {
                                    Logger.getLogger("compraAuto3.jsp").log(Level.SEVERE, null, ex);
                                }
                            }

                        %>
                    </table>
                </div>
                <%                    if (banCompra == 1) {
                %>
            </div>
            <%-- Acciones de la compra: cancelar (secundaria, a la izquierda) e ingresar la OC (principal, a la derecha). --%>
            <%-- PDF de la remisión o factura (misma estructura que las cartas: tb_carta_proveedor REMISION/FACTURA, servlet
                 /CartasProveedor). "Ingresar OC" se habilita cuando cada remisión capturada tiene su PDF; el servidor lo vuelve
                 a revisar (ModificacionesHH). js/sialss-documento-ingreso.js --%>
            <section class="sialss-docing" id="docIngreso" data-orden="<%=noCompra%>" aria-labelledby="docIngresoTitulo">
                <div class="sialss-docing__cabeza">
                    <h5 id="docIngresoTitulo"><span class="glyphicon glyphicon-file" aria-hidden="true"></span> Remisión o factura (PDF)</h5>
                    <p>Para ingresar la OC, cada remisión capturada debe tener escaneada su remisión o su factura.</p>
                </div>
                <div class="sialss-docing__form">
                    <label>Remisión<select class="form-control" id="doc-remision"></select></label>
                    <label>Documento<select class="form-control" id="doc-tipo"><option value="REMISION">Remisión</option><option value="FACTURA">Factura</option></select></label>
                    <label>Folio <small>(opcional)</small><input type="text" class="form-control" id="doc-folio" maxlength="60"></label>
                    <label class="sialss-docing__archivo">PDF escaneado (máx. 10 MB)<input type="file" class="form-control" id="doc-archivo" accept="application/pdf,.pdf"></label>
                    <button type="button" class="btn sialss-docing__cargar" id="doc-cargar"><span class="glyphicon glyphicon-upload" aria-hidden="true"></span> Cargar PDF</button>
                </div>
                <p class="sialss-docing__estado" id="doc-estado" role="status" aria-live="polite"></p>
                <ul class="sialss-docing__lista" id="doc-lista"></ul>
            </section>
            <script src="<%=request.getContextPath()%>/js/sialss-documento-ingreso.js?v=4" defer data-ctx="<%=request.getContextPath()%>"
                    data-token="<%=mx.medalfa.sialss.inventario.CartasProveedorServlet.token(request.getSession())%>"></script>
            <div class="sialss-compra-acciones">
                <form action="../nuevoAutomaticaLotes" method="post">
                    <input name="fol_gnkl" type="hidden" value="<%=noCompra%>" />
                    <button value="Eliminar" name="accion" class="btn sialss-compra-acciones__cancelar" onclick="return confirm('¿Seguro que desea eliminar la compra?');"><span class="glyphicon glyphicon-remove" aria-hidden="true"></span> Cancelar compra</button>
                </form>
                <form action="../ModificacionesHH" method="post">
                    <input name="fol_gnkl" type="hidden" value="<%=noCompra%>" />
                    <button value="verificarCompraAuto" name="accion" id="btnIngresarOC" class="btn sialss-compra-acciones__ingresar" onclick="return confirm('¿Seguro que desea verificar la compra?');"><span class="glyphicon glyphicon-ok" aria-hidden="true"></span> Ingresar OC</button>
                </form>
            </div>
            <%
                }
            %>

        </div>



        <!--
        Modal
        -->
        <div class="modal fade" id="Rechazar" tabindex="-1" role="dialog" aria-labelledby="basicModal" aria-hidden="true">
            <div class="modal-dialog modal-lg">
                <div class="modal-content">
                    <form action="Rechazos" method="get">
                        <div class="modal-header">
                            <div class="row">
                                <div class="col-sm-5">
                                    <h4 class="modal-title" id="myModalLabel">Rechazar Orden de Compra</h4>
                                </div>
                                <div class="col-sm-2">
                                    <input name="NoCompraRechazo" id="NoCompraRechazo" value="<%=noCompra%>" class="form-control" readonly="" />
                                </div>
                            </div>
                            <div class="row">
                                <%
                                    try {
                                        con.conectar();
                                        rset = con.consulta("select i.F_NoCompra, i.F_FecSur, i.F_HorSur, p.F_NomPro, p.F_ClaProve from tb_pedido_sialss i, tb_proveedor p where i.F_Provee = p.F_ClaProve and F_StsPed = '1' and F_NoCompra = '" + noCompra + "' and F_recibido='0' group by F_NoCompra");
                                        while (rset.next()) {
                                %>
                                <div class="col-sm-12">
                                    Proveedor:<%=rset.getString("p.F_NomPro")%>
                                </div>
                                <div class="col-sm-12">
                                    Fecha y Hora <%=rset.getString("i.F_FecSur")%> - <%=rset.getString("i.F_HorSur")%>
                                </div>
                                <%
                                        }
                                    } catch (Exception e) {
                                        Logger.getLogger("compraAuto3.jsp").log(Level.SEVERE, null, e);
                                    } finally {
                                        try {
                                            con.cierraConexion();
                                        } catch (Exception ex) {
                                            Logger.getLogger("compraAuto3.jsp").log(Level.SEVERE, null, ex);
                                        }
                                    }
                                %>
                            </div>
                        </div>
                        <div class="modal-body">
                            <div class="row">
                                <div class="col-sm-12">
                                    <h4>Observaciones de Rechazo</h4>
                                </div>
                                <div class="col-sm-12">
                                    <textarea class="form-control" placeholder="Observaciones" name="rechazoObser" id="rechazoObser" rows="5"></textarea>
                                </div>
                            </div>
                            <div class="row">
                                <div class="col-sm-12">
                                    <h4>Fecha de nueva recepción</h4>
                                </div>
                                <div class="col-sm-6">
                                    <input type="date" min="<%=df2.format(new Date())%>" class="form-control" id="FechaOrden" name="FechaOrden" />
                                </div>
                                <div class="col-sm-6">
                                    <select class="form-control" id="HoraOrden" name="HoraOrden">
                                        <%
                                            for (int i = 0; i < 24; i++) {
                                                if (i != 24) {
                                        %>
                                        <option value="<%=i%>:00"><%=i%>:00</option>
                                        <option value="<%=i%>:30"><%=i%>:30</option>
                                        <%
                                        } else {
                                        %>
                                        <option value="<%=i%>:00"><%=i%>:00</option>
                                        <%
                                                }
                                            }
                                        %>
                                    </select>
                                </div>
                            </div>

                            <div class="row">
                                <div class="col-sm-12">
                                    <h4>Correo del proveedor</h4>
                                    <input type="email" class="form-control" id="correoProvee" name="correoProvee" />
                                </div>
                            </div>
                            <div class="row">
                                <div class="col-sm-6">
                                    <h4>Claves a Cancelar</h4>
                                    <h6>*Deseleccione las claves que no va a cancelar</h6>
                                </div>
                                <div class="col-sm-6">
                                    <div class="checkbox">
                                        <label>
                                            <h4><input type="checkbox" checked name="todosChk" id="todosChk" onclick="checkea(this)">Seleccionar todas</h4>
                                        </label>
                                    </div>
                                </div>
                            </div>
                            <div class="row">
                                <div class="col-sm-12">
                                    <%
                                        try {
                                            con.conectar();
                                            rset = con.consulta("select F_Clave from tb_pedido_sialss where F_NoCompra = '" + noCompra + "' ");
                                            int columna = 1;
                                            while (rset.next()) {
                                                if (columna == 1) {
                                                }
                                    %>

                                    <div class="checkbox">
                                        <label>
                                            <input type="checkbox" checked="" name="chkCancela" value="<%=rset.getString(1)%>"><%=rset.getString(1)%>
                                        </label>
                                    </div>
                                    <%
                                                if (columna % 5 == 0) {
                                                    columna = 0;
                                                }
                                                columna++;
                                            }
                                        } catch (Exception e) {
                                            Logger.getLogger("compraAuto3.jsp").log(Level.SEVERE, null, e);
                                        } finally {
                                            try {
                                                con.cierraConexion();
                                            } catch (Exception ex) {
                                                Logger.getLogger("compraAuto3.jsp").log(Level.SEVERE, null, ex);
                                            }
                                        }
                                    %>

                                </div>
                            </div>
                            <div class="text-center sialss-cargando" role="status" aria-label="Cargando" id="imagenCarga" style="display: none;" > 
                                <img src="../imagenes/carga%20info/sialss_cargando.gif">
                            </div>
                        </div>
                        <div class="modal-footer">
                            <button type="submit" class="btn btn-success" onclick="return validaRechazo();" name="accion" value="Rechazar">Rechazar OC</button>
                            <button type="button" class="btn btn-default" data-dismiss="modal">Cerrar</button>
                        </div>
                    </form>
                </div>
            </div>
        </div>

        <%@include file="../jspf/piePagina.jspf" %>
    </body>

    <script src="../js/jquery-2.1.4.min.js" type="text/javascript"></script>
    <script src="../js/bootstrap.js"></script>
    <script src="../js/funcIngresos.js"></script>
    <script src="../js/select2.js"></script>

    <script type="text/javascript">

                                $("#selectClave").select2();
                                $("#list_marca").select2();
                                $("#unidadFonsabi").select2();
                                $("#Proveedor").select2();
                                $("#NoCompra").select2();

                                function checkea(obj) {
                                    var cbs = document.getElementsByName('chkCancela');
                                    if (obj.checked) {
                                        for (var i = 0; i < cbs.length; i++)
                                        {
                                            cbs[i].checked = true;
                                        }
                                    } else {
                                        for (var i = 0; i < cbs.length; i++)
                                        {
                                            cbs[i].checked = false;
                                        }
                                    }
                                }

                                function validaRechazo() {

                                    var obser = document.getElementById('rechazoObser').value;
                                    var fechaN = document.getElementById('FechaOrden').value;
                                    var horaN = document.getElementById('HoraOrden').value;
                                    var correoProvee = document.getElementById('correoProvee').value;

                                    if (obser === "") {

                                        alert('Ingrese las observaciones del rechazo.');
                                        return false;

                                    }

                                    if (fechaN === "") {

                                        alert('Ingrese nueva fecha de recepción.');

                                        return false;

                                    }

                                    if (horaN === "0:00") {

                                        alert('Ingrese nueva hora de recepción.');

                                        return false;

                                    }

                                    if (correoProvee === "0:00") {

                                        alert('Ingrese correo de proveedor.');

                                        return false;

                                    }

                                    var con = confirm('¿Seguro que desea rechazar la OC?');

                                    if (con === false) {

                                        return false;

                                    }

                                    document.getElementById('imagenCarga').style.display = 'block';

                                }


                                function justNumbers(e)

                                {

                                    var keynum = window.event ? window.event.keyCode : e.which;

                                    if ((keynum === 8) || (keynum === 46))
                                        return true;

                                    return /\d/.test(String.fromCharCode(keynum));

                                }


                                otro = 0;

                                function LP_data(e, esto) {

                                    var key = (document.all) ? e.keyCode : e.which; //codigo de tecla. 

                                    if (key < 48 || key > 57)//si no es numero 
                                        return false; //anula la entrada de texto.

                                    else
                                        anade(esto);

                                }

                                function anade(esto) {


                                    if (esto.value.length > otro) {

                                        if (esto.value.length === 2) {

                                            esto.value += "/";

                                        }

                                    }

                                    if (esto.value.length > otro) {

                                        if (esto.value.length === 5) {

                                            esto.value += "/";

                                        }

                                    }

                                    if (esto.value.length < otro) {

                                        if (esto.value.length === 2 || esto.value.length === 5) {

                                            esto.value = esto.value.substring(0, esto.value.length - 1);

                                        }

                                    }

                                    otro = esto.value.length;

                                }


                                var formatNumber = {

                                    separador: ",", sepDecimal: '.',

                                    formatear: function (num) {

                                        num += '';

                                        var splitStr = num.split('.');

                                        var splitLeft = splitStr[0];

                                        var splitRight = splitStr.length > 1 ? this.sepDecimal + splitStr[1] : '';

                                        var regx = /(\d+)(\d{3})/;

                                        while (regx.test(splitLeft)) {

                                            splitLeft = splitLeft.replace(regx, '$1' + this.separador + '$2');

                                        }

                                        return this.simbol + splitLeft + splitRight;

                                    },

                                    new : function (num, simbol) {

                                        this.simbol = simbol || '';
                                        return this.formatear(num);
                                    }

                                };

                                function totalPiezas() {

                                    var totalTarimas = 0;

                                    var TarimasC = document.getElementById('TarimasC').value;

                                    var CajasxTC = document.getElementById('CajasxTC').value;

                                    var PzsxCC = document.getElementById('PzsxCC').value;

                                    var TarimasI = document.getElementById('TarimasI').value;

                                    var CajasxTI = document.getElementById('CajasxTI').value;

                                    var Resto = document.getElementById('Resto').value;

                                    //alert("Resto = "+Resto);

                                    if (TarimasC === "") {

                                        TarimasC = 0;

                                    }

                                    if (CajasxTC === "") {

                                        CajasxTC = 0;

                                    }

                                    if (PzsxCC === "") {

                                        PzsxCC = 0;

                                    }

                                    if (TarimasI === "" || TarimasI === "0") {

                                        TarimasI = 0;

                                    }

                                    if (CajasxTI === "") {

                                        CajasxTI = 0;

                                    }


                                    if (Resto === "" || Resto === "0") {

                                        Resto = 0;

                                    }


                                    var totalCajas = parseInt(CajasxTC) * parseInt(TarimasC) + parseInt(CajasxTI);

                                    document.getElementById('TCajas').value = formatNumber.new(totalCajas);

                                    if (Resto === 0)

                                    {

                                        document.getElementById('CajasIn').value = formatNumber.new(0);

                                    } else

                                    {

                                        document.getElementById('TCajas').value = formatNumber.new(totalCajas + 1);

                                        document.getElementById('CajasIn').value = formatNumber.new(1);

                                    }

                                    if (parseInt(CajasxTI) !== parseInt(0)) {

                                        TarimasI = parseInt(1);

                                    }


                                    if ((parseInt(CajasxTI) === parseInt(0)) && (parseInt(TarimasC) !== parseInt(0))) {

                                        totalTarimas = parseInt(TarimasC);

                                    } else {

                                        totalTarimas = parseInt(TarimasC) + parseInt(TarimasI);

                                    }

                                    if (totalTarimas === 0 && Resto !== 0) {

                                        totalTarimas = totalTarimas + 1;

                                    }

                                    document.getElementById('Tarimas').value = formatNumber.new(totalTarimas);

                                    var totalCajas = parseInt(CajasxTC) * parseInt(TarimasC) + parseInt(CajasxTI);

                                    document.getElementById('Cajas').value = formatNumber.new(totalCajas);

                                    var totalPiezas = parseInt(PzsxCC) * parseInt(totalCajas);

                                    document.getElementById('Piezas').value = formatNumber.new(totalPiezas + parseInt(Resto));

                                }

                                function validaCadu() {

                                    var cad = document.getElementById('cad').value;
                                    var cartaCanje = document.getElementById('cartaCanje').value;

                                    if (cad === "") {

                                        alert("Falta Caducidad");

                                        document.getElementById('cad').focus();

                                        cartaCanje === "";

                                        return false;

                                    } else {

                                        if (cad.length < 10) {

                                            alert("Caducidad Incorrecta");

                                            document.getElementById('cad').focus();

                                            cartaCanje === "";

                                            return false;

                                        } else {

                                            var dtFechaActual = new Date();

                                            var sumarDias = parseInt(1);

                                            dtFechaActual.setDate(dtFechaActual.getDate() + sumarDias);

                                            var fechaSpl = cad.split("/");

                                            var Caducidad = fechaSpl[2] + "-" + fechaSpl[1] + "-" + fechaSpl[0];

                                            cartaCanje === "";

                                            if (Date.parse(dtFechaActual) >= Date.parse(Caducidad)) {

                                                alert("Verifique la caducidad");
                                                document.getElementById('cad').focus();
                                                return false;
                                            }
                                        }
                                    }
                                }


                                // Habilita "orden de suministro" y "unidad FONSABI" según el origen.
                                // Los campos solo existen cuando ya se eligió una orden: si no están, no hace nada.
                                function validaOS(value) {
                                    var origen = String(value);
                                    var conOrden = ['4', '5', '10', '11', '14', '15', '16', '17', '18', '19', '20', '22'].indexOf(origen) !== -1;
                                    function campo(id, deshabilitar) {
                                        var c = document.getElementById(id);
                                        if (!c) { return; }
                                        if (deshabilitar) { c.value = ""; }
                                        c.disabled = deshabilitar;
                                    }
                                    campo('ordenSuministro', !conOrden);
                                    campo('confirm-ordenSuministro', !conOrden);
                                    campo('unidadFonsabi', origen !== '19');
                                }

                                validaOS(0);

                                function validaUnidad(value) {

                                    var unidadFonsabi = document.getElementById('unidadFonsabi').options[document.getElementById('unidadFonsabi').selectedIndex].text;
                                    if (unidadFonsabi !== "") {
                                        alert("\t La unidad seleccionada es: \n \t" + unidadFonsabi);
                                    }
                                }
                                ;

                                function validaCompra() {

                                    var origen = document.getElementById('F_Origen').value;
                                    if (origen === '4' || origen === '5' || origen === '10' || origen === '11' || origen === '14' || origen === '15' || origen === '16' || origen === '17' || origen === '18' || origen === '19' || origen === '22' || origen === '20') {
                                        var ordenSuministro = document.getElementById('ordenSuministro').value;

                                        var confirmordenSuministro = document.getElementById('confirm-ordenSuministro').value;
                                        var coincide = (ordenSuministro === confirmordenSuministro);
                                        if (ordenSuministro === "") {
                                            alert("Falta Orden de Suministro");
                                            document.getElementById('ordenSuministro').focus();
                                            return false;
                                        }
                                        if (!coincide) {
                                            alert("No coinciden los datos de la orden de suministro");
                                            return false;
                                        }
                                    }

                                    if (origen === '19') {
                                        var unidad = document.getElementById('unidadFonsabi').value;
                                        console.log("unidad: " + unidad);
                                        if (unidad === "" || unidad === null) {
                                            alert("Falta seleccionar unidad");
                                            return false;
                                        } else {
                                            var unidadFonsabi = document.getElementById('unidadFonsabi').options[document.getElementById('unidadFonsabi').selectedIndex].text;

                                            var conf = confirm("\tConfirmar si la unidad seleccionada es: \n\n\t" + unidadFonsabi);
                                            if (conf === false) {
                                                return false;
                                            }
                                        }

                                    }

                                    var folioRemi = document.getElementById('folioRemi').value;
                                    if (folioRemi === "") {
                                        alert("Falta Folio de Remisión");
                                        document.getElementById('folioRemi').focus();
                                        return false;
                                    }
                                    if (folioRemi.length > 40) {
                                        alert("El Folio de Remisión no puede tener más de 40 caracteres.");
                                        document.getElementById('folioRemi').focus();
                                        return false;
                                    }

                                    var codBar = document.getElementById('codbar').value;
                                    if (codBar === "") {
                                        alert("Falta Código de Barras");
                                        document.getElementById('codbar').focus();
                                        return false;
                                    }

                                    var lot = document.getElementById('lot').value;
                                    if (lot === "" || lot === "-") {
                                        alert("Falta Lote");
                                        document.getElementById('lot').focus();
                                        return false;
                                    }

                                    var marca = document.getElementById('list_marca').value;
                                    if (marca === "" || marca === "-") {
                                        alert("Falta Marca");
                                        document.getElementById('list_marca').focus();
                                        return false;
                                    }

                                    var F_Costo = document.getElementById('F_Costo').value.replace(/,/g, '').trim();
                                    if (F_Costo === "" || F_Costo === "-") {
                                        alert("Falta Costo");
                                        document.getElementById('F_Costo').focus();
                                        return false;
                                    }
                                    // Hasta 5 cifras enteras y 2 decimales (máximo 99,999.99); el servidor valida lo mismo.
                                    if (!/^\d{1,5}(\.\d{1,2})?$/.test(F_Costo)) {
                                        alert("El costo debe ser un número de hasta 5 cifras enteras y 2 decimales (máximo 99,999.99).");
                                        document.getElementById('F_Costo').focus();
                                        return false;
                                    }
                                    document.getElementById('F_Costo').value = F_Costo;
                                    var F_Proyectos = document.getElementById('F_Proyectos').value;
                                    if (F_Proyectos === "" || F_Proyectos === "-") {
                                        alert("Seleccione Proyecto");
                                        document.getElementById('F_Proyectos').focus();
                                        return false;
                                    }

                                    var cadu = document.getElementById('cad').value;
                                    var tipoInsumo = document.getElementById('tipoInsumo').value;
                                    if (tipoInsumo === "CONTROLADO") {
                                        cartaCanje === "";
                                        var fechaActual = new Date();
                                        var sumarMes = parseInt(6);
                                        fechaActual.setMonth(fechaActual.getMonth() + sumarMes);

                                        var fechaSpl = cadu.split("/");
                                        var Caducidad2 = fechaSpl[2] + "-" + fechaSpl[1] + "-" + fechaSpl[0];

                                        if (Date.parse(fechaActual) >= Date.parse(Caducidad2)) {

                                            var mensaje = confirm("Deseas ingresar insumo CONTROLADO con caducidad menor a 6 meses");

                                            if (mensaje) {
                                                var cartaCanje = document.getElementById('cartaCanje').value;
                                                if (cartaCanje === "") {
                                                    alert("Ingresar Carta Canje");
                                                    document.getElementById('cartaCanje').focus();
                                                    return false;
                                                }
                                            } else {
                                                return false;
                                                cartaCanje === "";
                                            }
                                        } else {
                                            var dtFechaActual = new Date();
                                            var sumYear = parseInt(1);
                                            dtFechaActual.setFullYear(dtFechaActual.getFullYear() + sumYear);
                                            var fechaSpl = cadu.split("/");
                                            var Caducidad = fechaSpl[2] + "-" + fechaSpl[1] + "-" + fechaSpl[0];
                                            cartaCanje === "";

                                            if (Date.parse(dtFechaActual) >= Date.parse(Caducidad)) {
                                                var cartaCanje = document.getElementById('cartaCanje').value;
                                                if (cartaCanje === "") {
                                                    alert("Ingresar Carta Canje");
                                                    document.getElementById('cartaCanje').focus();
                                                    return false;
                                                }
                                            }
                                        }
                                    }


                                    var Piezas = document.getElementById('Piezas').value;
                                    if (Piezas === "" || Piezas === "0") {
                                        document.getElementById('Piezas').focus();
                                        alert("Favor de llenar todos los datos");
                                        return false;
                                    }

                                    var cantRecibida = document.getElementById('cantRecibida').value;
                                    var cantTotal = document.getElementById('cantRecibir').value;
                                    cantRecibida = cantRecibida.replace(/,/gi, "");
                                    cantTotal = cantTotal.replace(/,/gi, "");
                                    Piezas = Piezas.replace(/,/gi, "");
                                    var nCantidad = parseInt(Piezas) + parseInt(cantRecibida);
                                    if (nCantidad > parseInt(cantTotal)) {
                                        alert("Excede la cantidad a recibir, favor de verificar");
                                        return false;

                                    }

        <%if (nomComercial > 0) { %>

                                    var nomcomer = document.getElementById('lMarcaR').value;
                                    if (nomcomer === "" && codBar !== "") {
                                        console.log("nomcomer: " + nomcomer + " cb: " + codBar);
                                        document.getElementById('lMarcaR').focus();
                                        alert("Seleccionar nombre comercial");
                                        return false;
                                    }
        <% }%>
                                }


                                function tabular(e, obj)
                                {
                                    tecla = (document.all) ? e.keyCode : e.which;
                                    if (tecla !== 13)
                                        return;
                                    frm = obj.form;
                                    for (i = 0; i < frm.elements.length; i++)
                                        if (frm.elements[i] === obj)
                                        {
                                            if (i === frm.elements.length - 1)
                                                i = -1;
                                            break
                                        }
                                    if (frm.elements[i + 1].disabled === true)
                                        tabular(e, frm.elements[i + 1]);
                                    else
                                        frm.elements[i + 1].focus();
                                    return false;
                                }

                                function cambiaLoteCadu(elemento) {
                                    var indice = elemento.selectedIndex;
                                    document.getElementById('list_cadu').selectedIndex = indice;
                                    document.getElementById('lot').value = document.getElementById('list_lote').value;
                                    document.getElementById('cad').value = document.getElementById('list_cadu').value;
                                }


                                function checkKey(e, obj) {
                                    tecla = (document.all) ? e.keyCode : e.which;
                                    if (tecla !== 13)
                                        return;
                                    frm = obj.form;
                                    for (i = 0; i < frm.elements.length; i++)
                                        if (frm.elements[i] === obj)
                                        {
                                            if (i === frm.elements.length - 1)
                                                i = -1;
                                            break
                                        }
                                    if (frm.elements[i + 1].disabled === true)
                                        tabular(e, frm.elements[i + 1]);
                                    else
                                        frm.elements[i + 1].focus();
                                    document.getElementById('CodigoBarras').click();
                                    return false;
                                }
                                function confirmaCampo(idCampo) {
                                    var valor = $("#" + idCampo).val();
                                    var confirm = $("#confirm-" + idCampo).val();
                                    if (valor !== confirm) {
                                        $("#accion").prop("disabled", true);
                                        document.getElementById("confirm-" + idCampo).style.border = "3px solid #a94442";
                                    } else {
                                        $("#confirm-" + idCampo).css("border-color", "#3c763d");
                                        document.getElementById("confirm-" + idCampo).style.border = "1px solid #3c763d";
                                        buttonEnable(true);
                                    }
                                }

                                function buttonEnable(confirm) {
                                    $("#accion").prop("disabled", false);
                                    var fields = ['lot', 'cad', 'list_marca', 'TarimasC', 'CajasxTC', 'PzsxCC', 'TarimasI', 'CajasxTI', 'Resto'];
                                    var volumetriaFields = ['pesoPieza',
                                        'unidadPesoPieza', 'pesoCaja', 'unidadPesoCaja', 'pesoConcentrada', 'unidadPesoConcentrada', 'pesoTarima', 'unidadPesoTarima',
                                        'altoPieza', 'largoPieza', 'anchoPieza', 'unidadVolPieza', 'altoCaja', 'largoCaja', 'anchoCaja', 'unidadVolCaja', 'altoConcentrada',
                                        'largoConcentrada', 'anchoConcentrada', 'unidadVolConcentrada', 'altoTarima', 'largoTarima', 'anchoTarima', 'unidadVolTarima'];
                                    // La volumetría es opcional y no lleva campos de confirmación (jspf/volumetriaCaptura.jspf).
                                    for (var i = 0; i < fields.length; i++) {
                                        var idCampo = fields[i];
                                        var enable = ($("#" + idCampo).val() === $("#confirm-" + idCampo).val()) && $("#" + idCampo).val();
                                        if (!enable) {
                                            if (!confirm) {
                                                document.getElementById("confirm-" + fields[i]).style.border = "3px solid #a94442";
                                            }
                                            console.log("CAMPO NO COINCIDE: " + fields[i]);
                                            $("#accion").prop("disabled", true);
                                            break;
                                        }
                                    }
                                    //            var enable= $("#").val() === $("#confirm-"+idCampo).val();

                                }



                                function validaCad() {
                                    var cad = document.getElementById('cad').value;
                                    var tipoInsumo = document.getElementById('tipoInsumo').value;
                                    if (tipoInsumo === "CONTROLADO") {
                                        var dtFechaActual = new Date();
                                        var sumarDias = parseInt(1);
                                        dtFechaActual.setFullYear(dtFechaActual.getFullYear() + sumarDias);
                                        var fechaSpl = cad.split("/");
                                        var Caducidad = fechaSpl[2] + "-" + fechaSpl[1] + "-" + fechaSpl[0];

                                        if (Date.parse(dtFechaActual) <= Date.parse(Caducidad)) {

                                            document.getElementById('cartaCanje').disabled = true;
                                            document.getElementById('cartaCanje').value = "";

                                        } else
                                            document.getElementById('cartaCanje').disabled = false;
                                    } else
                                        document.getElementById('cartaCanje').disabled = true;

                                }
                                $("#cartaCanje").prop("disabled", true);




                                $("#accion").prop("disabled", true);



    </script>

    <script src="<%=request.getContextPath()%>/js/sialss-pestanas.js?v=2"></script>
</html>
