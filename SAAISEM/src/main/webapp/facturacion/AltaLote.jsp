<%--
    Document   : AltaLote
    Created on : 26/02/2025
    Author     : sistemas_cedis
    Updated on : 07/12/2026
--%><%--
    Alta de lote nuevo. Se abre desde Captura Movimiento › Buscar lotes › Nuevo Lote y guarda con
    FacturacionManual (accion=NuevoLote). Los id y name de los campos los leen el servlet y valida_alta().
--%>
<%@page import="java.sql.ResultSet"%>
<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@page import="conn.*" %>
<!DOCTYPE html>
<%
    HttpSession sesion = request.getSession();
    String usua = "", DesProyecto = "", Proyecto = "", clave = "", desClave = "", tipo = "";
    if (sesion.getAttribute("nombre") != null) {
        usua = (String) sesion.getAttribute("nombre");
        tipo = sesion.getAttribute("Tipo") != null ? (String) sesion.getAttribute("Tipo") : "";
    } else {
        response.sendRedirect("../index.jsp");
        return;
    }
    DesProyecto = request.getParameter("DesProyecto") != null ? request.getParameter("DesProyecto") : "";
    Proyecto = request.getParameter("Proyecto") != null ? request.getParameter("Proyecto") : "";
    clave = sesion.getAttribute("ClaProFM") != null ? (String) sesion.getAttribute("ClaProFM") : "";
    desClave = sesion.getAttribute("DesProFM") != null ? (String) sesion.getAttribute("DesProFM") : "";
    ConectionDB con = new ConectionDB();
    // Equipo o medicamento (EquipoDao.esEquipo): proyecto TI o clave que no es medicamento ni material de curación.
    // Equipo: pide el modelo, la caducidad es opcional (31/12/2035) y el lote también se registra en tb_equipo.
    boolean esEquipo = false;
    java.util.List<String[]> modelos = new java.util.ArrayList<>();
    int proyectoId = 0;
    try {
        proyectoId = Integer.parseInt(Proyecto.trim());
    } catch (NumberFormatException e) {
        proyectoId = mx.medalfa.sialss.config.ProyectoUsuario.deSesion(sesion);
    }
    try (java.sql.Connection eqCon = mx.medalfa.sialss.config.BaseDatos.GENERAL.conexion()) {
        esEquipo = !clave.isEmpty() && new mx.medalfa.sialss.inventario.EquipoDao(eqCon).esEquipo(clave, proyectoId);
        if (esEquipo) {
            for (mx.medalfa.sialss.dao.Fila f : mx.medalfa.sialss.dao.Consultas.lista(eqCon, mx.medalfa.sialss.inventario.EquipoDao.MODELOS)) {
                modelos.add(new String[]{f.get(1), f.get(2), f.get(3) == null ? "" : f.get(3)});
            }
        }
    } catch (java.sql.SQLException e) {
        java.util.logging.Logger.getLogger("AltaLote.jsp").log(java.util.logging.Level.SEVERE, null, e);
    }
    String aplicaEstatus = esEquipo ? mx.medalfa.sialss.inventario.EstatusLote.EQUIPO : mx.medalfa.sialss.inventario.EstatusLote.MEDICAMENTO;
%>
<html lang="es">
    <head>
        <meta http-equiv="Content-Type" content="text/html; charset=UTF-8">
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <link href="../css/bootstrap.css" rel="stylesheet">
        <link href="../css/cupertino/jquery-ui-1.10.3.custom.css" rel="stylesheet" />
        <link href="../css/select2.css" rel="stylesheet" type="text/css"/>
        <title>SIALSS · Alta de lote</title>
        <style>
            /* Campo con botón al lado (igual que en Entrada Automática, hh/compraAuto3.jsp). */
            .sialss-campo-botones { display: flex; gap: 8px; align-items: stretch; }
            .sialss-campo-botones > .form-control { flex: 1 1 auto; min-width: 0; }
            .sialss-campo-botones > .btn { flex: 0 0 auto; white-space: nowrap; }
            /* Tipo del lote (Equipo / Medicamento) arriba del formulario. */
            .sialss-tipo-lote { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; margin: 0 0 14px; }
            .sialss-tipo-lote__etiqueta { display: inline-flex; align-items: center; gap: 6px; padding: 4px 12px; border-radius: 999px;
                font-size: 13px; font-weight: 600; background: var(--s-activo-fondo); color: var(--s-turquesa-osc); }
            .sialss-tipo-lote__etiqueta--equipo { background: var(--s-aviso-fondo); color: var(--s-aviso-texto); }
            .sialss-tipo-lote__texto { font-size: 13px; color: var(--s-texto-2); }
            /* select2 (Origen, Marca, Modelo, Proveedor, Ubicación) del mismo alto y borde que los demás campos. */
            .sialss-insumo .select2-container .select2-selection--single { height: 40px; border: 1px solid var(--s-borde); border-radius: var(--s-radio); }
            .sialss-insumo .select2-container .select2-selection--single .select2-selection__rendered { line-height: 38px; padding-left: 11px; }
            .sialss-insumo .select2-container .select2-selection--single .select2-selection__arrow { height: 38px; }
            .sialss-insumo .select2-container--focus .select2-selection--single,
            .sialss-insumo .select2-container--open .select2-selection--single { border-color: var(--s-turquesa); box-shadow: 0 0 0 3px var(--s-foco); }
        </style>
    </head>
    <body>
        <%
            String catTitulo = esEquipo ? "Alta de lote de equipo" : "Alta de lote";
            String catDescripcion = "Registra un lote nuevo de la clave para usarlo en el movimiento. Al guardar, vuelve a "
                    + "la ventana de Captura Movimiento y pulse Buscar para verlo en la lista de lotes.";
            request.setAttribute("catSinSalir", Boolean.TRUE);
        %>
        <%@include file="../jspf/catalogoEncabezado.jspf" %>
        <div class="container sialss-catv sialss-insumo">
            <section class="panel panel-default">
                <div class="panel-body">
                    <div class="sialss-tipo-lote">
                        <% if (esEquipo) { %>
                        <span class="sialss-tipo-lote__etiqueta sialss-tipo-lote__etiqueta--equipo"><span class="glyphicon glyphicon-hdd" aria-hidden="true"></span> Equipo</span>
                        <span class="sialss-tipo-lote__texto">Pide el modelo; la caducidad es opcional y el lote también se registra en la tabla de equipos.</span>
                        <% } else { %>
                        <span class="sialss-tipo-lote__etiqueta"><span class="glyphicon glyphicon-plus-sign" aria-hidden="true"></span> Medicamento o material de curación</span>
                        <% } %>
                    </div>
                    <form role="form" name="formulario1" id="formulario1" method="post" action="../FacturacionManual" autocomplete="off">
                        <div class="sialss-insumo__rejilla">
                            <div class="sialss-insumo__campo">
                                <label for="clave">Clave *</label>
                                <input type="text" class="form-control" id="clave" name="clave" value="<%=mx.medalfa.sialss.config.ProyectoUsuario.html(clave)%>" readonly>
                            </div>
                            <div class="sialss-insumo__campo sialss-insumo__campo--doble">
                                <label for="desClave">Descripción</label>
                                <input type="text" class="form-control" id="desClave" value="<%=mx.medalfa.sialss.config.ProyectoUsuario.html(desClave)%>" readonly tabindex="-1">
                            </div>
                            <div class="sialss-insumo__campo">
                                <label for="DesProyecto">Proyecto</label>
                                <input type="text" readonly class="form-control" name="DesProyecto" id="DesProyecto" value="<%=mx.medalfa.sialss.config.ProyectoUsuario.html(DesProyecto)%>" tabindex="-1"/>
                            </div>
                        </div>

                        <div class="sialss-insumo__rejilla">
                            <div class="sialss-insumo__campo">
                                <label for="lote"><%= esEquipo ? "Serie o lote *" : "Lote *" %></label>
                                <input type="text" class="form-control" id="lote" name="lote" maxlength="30" onKeyPress="return tabular(event, this)" />
                            </div>
                            <div class="sialss-insumo__campo">
                                <label for="caducidad"><%= esEquipo ? "Caducidad" : "Caducidad *" %></label>
                                <input type="text" class="form-control" id="caducidad" name="caducidad" oncopy="return false" onpaste="return false" onkeypress="return false;" maxlength="10" placeholder="<%= esEquipo ? "Sin caducidad: 31/12/2035" : "dd/mm/aaaa" %>" />
                            </div>
                            <div class="sialss-insumo__campo">
                                <label for="Fec_Fac">Fabricación *</label>
                                <input type="text" class="form-control" id="Fec_Fac" name="Fec_Fac" oncopy="return false" onpaste="return false" onkeypress="return false;" maxlength="10" placeholder="dd/mm/aaaa" />
                            </div>
                            <div class="sialss-insumo__campo sialss-insumo__campo--doble">
                                <label for="cb">Código de barras *</label>
                                <div class="sialss-campo-botones">
                                    <input type="text" class="form-control" id="cb" name="cb" inputmode="numeric" onKeyPress="return isNumberKey(event, this)" maxlength="13" minlength="3" placeholder="Escríbalo o pulse Generar" aria-describedby="cbAyuda" />
                                    <button class="btn btn-default" type="button" id="GeneraCodigo" title="Generar código de barras"><span class="glyphicon glyphicon-barcode" aria-hidden="true"></span> Generar</button>
                                </div>
                                <small id="cbAyuda" class="sialss-insumo__nota" role="status" style="margin:0"></small>
                            </div>
                        </div>

                        <div class="sialss-insumo__rejilla">
                            <div class="sialss-insumo__campo">
                                <label for="origen">Origen *</label>
                                <select id="origen" name="origen" style="width:100%">
                                    <option value="" selected>Seleccione…</option>
                                    <%
                                        try {
                                            con.conectar();
                                            ResultSet rset = con.consulta("SELECT F_ClaOri,F_DesOri FROM tb_origen;");
                                            while (rset.next()) {
                                    %>
                                    <option value="<%=rset.getString(1)%>"><%=mx.medalfa.sialss.config.ProyectoUsuario.html(rset.getString(2))%></option>
                                    <%
                                            }
                                            con.cierraConexion();
                                        } catch (Exception e) {
                                            out.println(e.getMessage());
                                        }
                                    %>
                                </select>
                            </div>
                            <div class="sialss-insumo__campo">
                                <label for="Marca">Marca *</label>
                                <select id="Marca" name="Marca" style="width:100%">
                                    <option value="" selected>Seleccione…</option>
                                    <%
                                        try {
                                            con.conectar();
                                            ResultSet rset = con.consulta("SELECT F_ClaMar,F_DesMar FROM tb_marca ORDER BY F_DesMar;");
                                            while (rset.next()) {
                                    %>
                                    <option value="<%=rset.getString(1)%>"><%=mx.medalfa.sialss.config.ProyectoUsuario.html(rset.getString(2))%></option>
                                    <%
                                            }
                                            con.cierraConexion();
                                        } catch (Exception e) {
                                            out.println(e.getMessage());
                                        }
                                    %>
                                </select>
                            </div>
                            <% if (esEquipo) { %>
                            <%-- Modelo (tb_modelo): los de la marca elegida y los que no tienen marca; o uno nuevo. --%>
                            <div class="sialss-insumo__campo">
                                <label for="Modelo">Modelo *</label>
                                <select id="Modelo" name="Modelo" style="width:100%">
                                    <option value="" selected>Seleccione…</option>
                                    <% for (String[] m : modelos) { %>
                                    <option value="<%=m[0]%>" data-marca="<%=mx.medalfa.sialss.config.ProyectoUsuario.html(m[2])%>"><%=mx.medalfa.sialss.config.ProyectoUsuario.html(m[1])%></option>
                                    <% } %>
                                </select>
                            </div>
                            <div class="sialss-insumo__campo">
                                <label for="ModeloNuevo">Otro modelo</label>
                                <input type="text" class="form-control" id="ModeloNuevo" name="ModeloNuevo" maxlength="80" placeholder="Si no está en la lista" aria-describedby="modeloAyuda" />
                                <small id="modeloAyuda" class="sialss-insumo__nota" style="margin:0">Se da de alta en la marca elegida.</small>
                            </div>
                            <% } %>
                            <div class="sialss-insumo__campo sialss-insumo__campo--doble">
                                <label for="proveedor">Proveedor *</label>
                                <select id="proveedor" name="proveedor" style="width:100%">
                                    <option value="" selected>Seleccione…</option>
                                    <%
                                        try {
                                            con.conectar();
                                            ResultSet rset = con.consulta("SELECT F_ClaProve,F_NomPro FROM tb_proveedor ORDER BY F_NomPro;");
                                            while (rset.next()) {
                                    %>
                                    <option value="<%=rset.getString(1)%>"><%=mx.medalfa.sialss.config.ProyectoUsuario.html(rset.getString(2))%></option>
                                    <%
                                            }
                                            con.cierraConexion();
                                        } catch (Exception e) {
                                            out.println(e.getMessage());
                                        }
                                    %>
                                </select>
                            </div>
                            <div class="sialss-insumo__campo">
                                <label for="UbicaNueva">Ubicación *</label>
                                <select id="UbicaNueva" name="UbicaNueva" style="width:100%">
                                    <option value="" selected>Seleccione…</option>
                                    <%
                                        try {
                                            con.conectar();
                                            ResultSet rset = null;
                                            if (tipo.equals("14")) {
                                                rset = con.consulta("SELECT u.IdUbi, u.DescUbi FROM tb_ubicanueva AS u WHERE u.status = 'A' AND u.F_ClaCli = 2 ORDER BY u.IdUbi ASC");
                                            } else {
                                                rset = con.consulta("SELECT * FROM tb_ubicanueva;");
                                            }
                                            while (rset.next()) {
                                    %>
                                    <option value="<%=mx.medalfa.sialss.config.ProyectoUsuario.html(rset.getString(2))%>"><%=mx.medalfa.sialss.config.ProyectoUsuario.html(rset.getString(2))%></option>
                                    <%
                                            }
                                            con.cierraConexion();
                                        } catch (Exception e) {
                                            out.println(e.getMessage());
                                        }
                                    %>
                                </select>
                            </div>
                        </div>
                        <div class="sialss-insumo__rejilla">
                            <div class="sialss-insumo__campo">
                                <label for="F_IdEstatus">Estado del lote *</label>
                                <select class="form-control" name="F_IdEstatus" id="F_IdEstatus" aria-describedby="estatusAyuda">
                                    <%=mx.medalfa.sialss.inventario.EstatusLote.opciones(aplicaEstatus, null)%>
                                </select>
                                <small id="estatusAyuda" class="sialss-insumo__nota" style="margin:0">Por defecto <%= esEquipo ? "DISPONIBLE" : "VIGENTE" %>; cámbielo solo si el lote llega en otro estado.</small>
                            </div>
                        </div>
                        <input type="hidden" name="Proyecto" id="Proyecto" value="<%=mx.medalfa.sialss.config.ProyectoUsuario.html(Proyecto)%>"/>

                        <div class="sialss-insumo__botones">
                            <button class="btn btn-success" type="submit" name="accion" value="NuevoLote" onclick="return valida_alta();">Guardar lote</button>
                            <button class="btn btn-default" type="button" id="cerrarVentana">Cerrar ventana</button>
                        </div>
                    </form>
                    <p class="sialss-insumo__nota">Los campos marcados con * son obligatorios. La caducidad debe ser posterior a hoy y la
                        fabricación, de hace al menos 3 días.<% if (esEquipo) { %> Sin caducidad, el equipo queda con 31/12/2035.<% } %></p>
                </div>
            </section>
        </div>
        <%@include file="../jspf/piePagina.jspf" %>

        <script src="../js/jquery-1.9.1.js"></script>
        <script src="../js/bootstrap.js"></script>
        <script src="../js/jquery-ui-1.10.3.custom.js"></script>
        <script src="../js/select2.js" type="text/javascript"></script>
        <script>
            var esEquipo = <%= esEquipo %>;
            $("#origen, #Marca, #proveedor, #UbicaNueva").select2();

            // Modelos: solo los de la marca elegida y los que no tienen marca (se guarda la lista completa una vez).
            if (esEquipo) {
                var todosModelos = $('#Modelo option').slice(1).clone();
                var filtraModelos = function () {
                    var marca = $('#Marca').val(), sel = $('#Modelo').val(), m = $('#Modelo');
                    m.find('option').slice(1).remove();
                    todosModelos.each(function () {
                        var mm = $(this).attr('data-marca');
                        if (mm === '' || mm === marca) { m.append($(this).clone()); }
                    });
                    m.val(m.find('option[value="' + sel + '"]').length ? sel : '').trigger('change');
                };
                $('#Modelo').select2();
                $('#Marca').on('change', filtraModelos);
                filtraModelos();
                $('#ModeloNuevo').on('input', function () {
                    if ($.trim(this.value) !== '' && $('#Modelo').val()) { $('#Modelo').val('').trigger('change'); }
                });
                $('#Modelo').on('change', function () {
                    if ($(this).val()) { $('#ModeloNuevo').val(''); }
                });
            }
            $("#caducidad").datepicker({dateFormat: 'dd/mm/yy', minDate: 1, changeMonth: true, changeYear: true});
            $("#Fec_Fac").datepicker({dateFormat: 'dd/mm/yy', maxDate: -3, changeMonth: true, changeYear: true});

            // Cerrar: la ventana se abrió desde Captura Movimiento; si el navegador no deja cerrarla, regresa a esa pantalla.
            $('#cerrarVentana').on('click', function () {
                window.close();
                setTimeout(function () { window.location = 'CapturaMovi.jsp'; }, 300);
            });

            // Generar: toma el siguiente código del consecutivo (tb_gencb), el mismo de Entrada Automática.
            $('#GeneraCodigo').on('click', function () {
                var boton = $(this), ayuda = $('#cbAyuda');
                if ($.trim($('#cb').val()) !== '' && !confirm('¿Reemplazar el código de barras escrito por uno generado?')) {
                    return;
                }
                boton.prop('disabled', true);
                ayuda.text('Generando…');
                $.ajax({url: '../FacturacionManual', type: 'POST', data: {accion: 'GeneraCodigoLote'}, dataType: 'json'})
                        .done(function (r) {
                            if (r && r.cb) {
                                $('#cb').val(r.cb);
                                ayuda.text('Código generado: ' + r.cb + '.');
                            } else {
                                ayuda.text('');
                                alert((r && r.error) || 'No se pudo generar el código de barras.');
                            }
                        })
                        .fail(function () {
                            ayuda.text('');
                            alert('No se pudo generar el código de barras. Revise que la sesión siga abierta.');
                        })
                        .always(function () { boton.prop('disabled', false); });
            });

            function valida_alta() {
                var f = document.formulario1;
                var reglas = [
                    [f.clave, 'Falta la clave: búsquela de nuevo en Captura Movimiento.'],
                    [f.lote, 'Escriba el lote.'],
                    [f.caducidad, 'Elija la fecha de caducidad.'],
                    [f.Fec_Fac, 'Elija la fecha de fabricación.'],
                    [f.cb, 'Escriba el código de barras.'],
                    [f.origen, 'Seleccione el origen.'],
                    [f.Marca, 'Seleccione la marca.'],
                    [f.proveedor, 'Seleccione el proveedor.'],
                    [f.UbicaNueva, 'Seleccione la ubicación.']
                ];
                if (esEquipo) {
                    // Equipo: la caducidad es opcional (31/12/2035) y el modelo es obligatorio.
                    reglas = $.grep(reglas, function (r) { return r[0] !== f.caducidad; });
                    if ($.trim($('#Modelo').val() || '') === '' && $.trim($('#ModeloNuevo').val()) === '') {
                        reglas.push([f.Modelo, 'Elija el modelo o escríbalo en Otro modelo.']);
                    }
                }
                for (var i = 0; i < reglas.length; i++) {
                    var v = $.trim(reglas[i][0].value);
                    if (v === '' || v === '0') {
                        alert(reglas[i][1]);
                        if ($(reglas[i][0]).data('select2')) { $(reglas[i][0]).select2('open'); } else { reglas[i][0].focus(); }
                        return false;
                    }
                }
                if (f.cb.value.length < 3) {
                    alert('El código de barras debe tener de 3 a 13 dígitos.');
                    f.cb.focus();
                    return false;
                }
                var modeloTxt = esEquipo ? ', modelo ' + ($.trim($('#ModeloNuevo').val()) || $.trim($('#Modelo option:selected').text())) : '';
                return confirm('¿Registrar ' + (esEquipo ? 'el equipo (serie o lote) ' : 'el lote ') + $.trim(f.lote.value)
                        + ' de la clave ' + f.clave.value + modeloTxt
                        + ' en la ubicación ' + f.UbicaNueva.value + ' con estado '
                        + $.trim($(f.F_IdEstatus).find(':selected').text()) + '?');
            }

            // Solo números en el código de barras; Enter pasa al siguiente campo.
            function isNumberKey(evt, obj) {
                var charCode = evt.which ? evt.which : evt.keyCode;
                if (charCode === 13) {
                    return tabular(evt, obj);
                }
                return !(charCode > 31 && (charCode < 48 || charCode > 57));
            }

            // Enter pasa al siguiente campo en lugar de enviar el formulario.
            function tabular(e, obj) {
                var tecla = e.which ? e.which : e.keyCode;
                if (tecla !== 13) {
                    return true;
                }
                var campos = $(obj.form).find('input:not([type=hidden]):not([readonly]), select, button').toArray();
                var i = campos.indexOf(obj);
                if (i >= 0 && i + 1 < campos.length) {
                    campos[i + 1].focus();
                }
                return false;
            }
        </script>
    </body>
</html>
