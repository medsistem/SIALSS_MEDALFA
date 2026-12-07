<%--
    Document   : catalogoUnidades
    Created on : 17/02/2014, 03:34:46 PM
    Author     : sistemas_cedis
    Updated on : 07/12/2026
--%>

<%@page import="java.sql.ResultSet"%>
<%@page import="conn.*" %>
<%@page contentType="text/html" pageEncoding="UTF-8"%>
<!DOCTYPE html>
<%java.text.DateFormat df = new java.text.SimpleDateFormat("yyyyMMddhhmmss"); %>
<%java.text.DateFormat df2 = new java.text.SimpleDateFormat("yyyy-MM-dd"); %>
<%java.text.DateFormat df3 = new java.text.SimpleDateFormat("dd/MM/yyyy"); %>
<%

    HttpSession sesion = request.getSession();
    String usua = "", tipo = "";
    if (sesion.getAttribute("nombre") != null) {
        usua = (String) sesion.getAttribute("nombre");
        tipo = (String) sesion.getAttribute("Tipo");
    } else {
        response.sendRedirect("index.jsp");
    }
    ConectionDB con = new ConectionDB();
%>
<html>
    <head>
        <meta http-equiv="Content-Type" content="text/html; charset=utf-8" />

        <!-- Estilos CSS -->
        <link href="css/bootstrap.css" rel="stylesheet">
        <link href="css/select2.css" rel="stylesheet">
        <link rel="stylesheet" href="css/cupertino/jquery-ui-1.10.3.custom.css" />
        <link rel="stylesheet" type="text/css" href="css/dataTables.bootstrap.css">
        <link href="css/bootstrap-switch.css" rel="stylesheet" type="text/css"/>

        <!---->
        <title>SIALSS</title>
            <%-- Tablas anchas con scroll horizontal (css/sialss-app.css + js/sialss-tablas.js) --%>
        <link href="<%=request.getContextPath()%>/css/sialss-app.css?v=2.0.63" rel="stylesheet">
        <script src="<%=request.getContextPath()%>/js/sialss-tablas.js?v=3" defer></script>
</head>
    <body>
        <% String catTitulo = "Catálogo de unidades"; String catDescripcion = "Unidades de atención (tb_uniatn): alta, consulta y cambios."; %>
        <% request.setAttribute("catCargaUrl", "CargaArchivoUnidades.jsp"); %>
        <%@include file="jspf/catalogoEncabezado.jspf" %>
<%-- Alta (perfiles 1 y 7) y lista en un mismo contenedor, con el diseño del alta de insumo (sialss-insumo__*).
             Los nombres de los campos son los que lee AltaUnidad. --%>
        <% boolean puedeEditarUnidad = tipo.equals("1") || tipo.equals("7"); %>
        <div class="container sialss-catv sialss-insumo">
            <% if (puedeEditarUnidad) { %>
            <div class="panel panel-success">
                <div class="panel-heading"><h3 class="panel-title">Nueva unidad</h3></div>
                <div class="panel-body">
                    <form name="form1" method="get" action="AltaUnidad">
                        <div class="sialss-insumo__rejilla">
                            <div class="sialss-insumo__campo">
                                <label for="Clave">Clave *</label>
                                <input type="text" class="form-control" id="Clave" name="Clave" onKeyPress="return tabular(event, this)" required autofocus>
                            </div>
                            <div class="sialss-insumo__campo sialss-insumo__campo--doble">
                                <label for="Nombre">Nombre *</label>
                                <input type="text" class="form-control" id="Nombre" name="Nombre" maxlength="60" required onKeyPress="return tabular(event, this)" />
                            </div>
                            <div class="sialss-insumo__campo">
                                <label for="IdReporte">Id de reporte</label>
                                <input class="form-control" type="number" name="IdReporte" id="IdReporte" min="1" step="1"/>
                            </div>
                            <div class="sialss-insumo__campo sialss-insumo__campo--doble">
                                <label for="juris">Jurisdicción - municipio *</label>
                                <select name="juris" id="juris" class="form-control" required>
                                    <option value="">Seleccione</option>
                                <%
                                    try {
                                        con.conectar();
                                        ResultSet rsetJM = con.consulta("SELECT F_ClaMunIS,CONCAT(j.F_DesJurIS,' - ',m.F_DesMunIS) AS F_DesMunIS FROM tb_muniis m INNER JOIN tb_juriis j ON m.F_JurMunIS=j.F_ClaJurIS;");
                                        while (rsetJM.next()) {
                                %>
                                <option value="<%=rsetJM.getString(1)%>"><%=rsetJM.getString(2)%></option>
                                <%
                                        }
                                        con.cierraConexion();
                                    } catch (Exception e) {
                                    }
                                %>
                                </select>
                            </div>
                            <div class="sialss-insumo__campo sialss-insumo__campo--doble">
                                <label for="tipo">Tipo de unidad *</label>
                                <select name="tipo" id="tipo" class="form-control" required>
                                    <option value="">Seleccione</option>
                                <%
                                    try {
                                        con.conectar();
                                        ResultSet rsetProy = con.consulta("SELECT F_idTipUni,F_NomUni,F_NomeUnidad FROM tb_tipunidad order by F_NomUni;");
                                        while (rsetProy.next()) {
                                %>
                                <option value="<%=rsetProy.getString(1)%>"><%=rsetProy.getString(2)%></option>
                                <%
                                        }
                                        con.cierraConexion();
                                    } catch (Exception e) {
                                    }
                                %>
                                </select>
                            </div>
                            <div class="sialss-insumo__campo sialss-insumo__campo--ancho">
                                <label for="Direccion">Dirección *</label>
                                <input type="text" class="form-control" id="Direccion" maxlength="100" name="Direccion" required onKeyPress="return tabular(event, this)" />
                            </div>
                        </div>
                        <div class="sialss-insumo__botones">
                            <button class="btn btn-success" type="submit" name="accion" value="guardar">Guardar unidad</button>
                        </div>
                    </form>
                    <p class="sialss-insumo__nota">Los campos marcados con * son obligatorios.</p>
                </div>
            </div>
            <% } %>
            <div class="panel panel-default">
                <div class="panel-heading"><h3 class="panel-title">Unidades registradas</h3></div>
                <div class="panel-body">
                    <table cellpadding="0" cellspacing="0" border="0" class="table table-striped table-bordered" id="datosProv">
                        <thead>
                            <tr>
                                <th>Clave</th>
                                <th>Nombre</th>
                                <th>Estatus</th>
                                <th>CLUES</th>
                                <th>Dirección</th>
                                <th>Tipo de unidad</th>
                                <th>Dispensador</th>
                                <% if (puedeEditarUnidad) { %>
                                <th>Modificar</th>
                                <% } %>
                            </tr>
                        </thead>
                        <tbody>
                            <%
                                try {
                                    con.conectar();
                                    ResultSet rset = con.consulta("SELECT F_ClaCli, F_NomCli, F_StsCli, F_ClaJur, F_ClaJurNum, F_Tipo, F_ClaMun, F_Direc, F_Ruta, F_Dispen, F_Razon, F_Clues, F_Proyecto, F_IdReporte FROM tb_uniatn ORDER BY F_ClaCli ASC");
                                    while (rset.next()) {
                            %>
                            <tr class="odd gradeX">
                                <td class="Clave"><small><%=rset.getString(1)%></small></td>
                                <td class="Nombre"><small><%=rset.getString(2)%></small></td>
                                <td class="Sts"><small><%=rset.getString(3)%></small></td>
                                <td class="clues"><small><%=rset.getString(12)%></small></td>
                                <td class="Direc"><small><%=rset.getString(8)%></small></td>
                                <td class="Tipo"><small><%=rset.getString(6)%></small></td>
                                <td class="Dispen"><small><%=rset.getString(10)%></small></td>
                                <% if (puedeEditarUnidad) { %>
                                <td>
                                    <a class="btn btn-block btn-warning rowButton" data-toggle="modal" data-target="#Devolucion" title="Modificar unidad" aria-label="Modificar unidad"><span class="glyphicon glyphicon-pencil"></span></a>
                                </td>
                                <% } %>
                            </tr>
                            <%
                                    }
                                    con.cierraConexion();
                                } catch (Exception e) {
                                }
                            %>
                        </tbody>
                    </table>
                </div>
            </div>
        </div>
        <!-- Modal para modificar la unidad -->
        <div id="Devolucion" class="modal fade" role="dialog">
            <div class="modal-dialog">
                <div class="modal-content">
                    <div class="modal-header">
                        <button type="button" class="close" data-dismiss="modal" aria-label="Cerrar">&times;</button>
                        <h4 class="modal-title">Modificar unidad</h4>
                    </div>
                    <form name="AltaUni" action="AltaUnidad" method="Post">
                        <div class="modal-body sialss-insumo">
                            <div class="sialss-insumo__rejilla">
                                <div class="sialss-insumo__campo">
                                    <label for="claveMod">Clave de la unidad</label>
                                    <input class="form-control" name="claveMod" id="claveMod" type="text" value="" readonly required>
                                </div>
                                <div class="sialss-insumo__campo">
                                    <label for="estatusMod">Estatus</label>
                                    <select name="estatusMod" id="estatusMod" class="form-control">
                                        <option value="A">Activo</option>
                                        <option value="C">Suspendido</option>
                                    </select>
                                </div>
                                <div class="sialss-insumo__campo sialss-insumo__campo--ancho">
                                    <label for="nombreMod">Nombre de la unidad *</label>
                                    <input class="form-control" name="nombreMod" id="nombreMod" type="text" value="" required>
                                </div>
                                <div class="sialss-insumo__campo sialss-insumo__campo--ancho">
                                    <label for="direccionMod">Dirección *</label>
                                    <input class="form-control" name="direccionMod" id="direccionMod" type="text" required>
                                </div>
                                <div class="sialss-insumo__campo">
                                    <label for="cluesMod">CLUES</label>
                                    <input class="form-control" name="cluesMod" id="cluesMod" type="text">
                                </div>
                                <div class="sialss-insumo__campo">
                                    <label for="tipoMod">Tipo de unidad</label>
                                    <select name="tipoMod" id="tipoMod" class="form-control">
                                        <option value="">Seleccione</option>
                                    <%
                                    try {
                                        con.conectar();
                                        ResultSet rsetProy = con.consulta("SELECT F_idTipUni,F_NomUni,F_NomeUnidad FROM tb_tipunidad order by F_NomUni;");
                                        while (rsetProy.next()) {
                                %>
                                <option value="<%=rsetProy.getString(3)%>"><%=rsetProy.getString(2)%></option>
                                <%
                                        }
                                        con.cierraConexion();
                                    } catch (Exception e) {
                                    }
                                %>
                                    </select>
                                </div>
                            </div>
                        </div>
                        <div class="modal-footer">
                            <button type="button" class="btn btn-default" data-dismiss="modal">Cancelar</button>
                            <button type="submit" class="btn btn-success" name="accion" value="Modificar">Guardar cambios</button>
                        </div>
                    </form>
                </div>
            </div>
        </div>
        <%@include file="jspf/piePagina.jspf" %>

        <!-- 
        ================================================== -->
        <!-- Se coloca al final del documento para que cargue mas rapido -->
        <!-- Se debe de seguir ese orden al momento de llamar los JS -->
        <script src="js/jquery-1.9.1.js"></script>
        <script src="js/bootstrap.js"></script>
        <script src="js/jquery-ui-1.10.3.custom.js"></script>
        <script src="js/jquery.dataTables.js"></script>
        <script src="js/dataTables.bootstrap.js"></script>
        <script src="js/select2.js"></script>
        <script src="js/bootstrap-switch.js" type="text/javascript"></script>
        <script>
                                    $(document).ready(function () {
                                        $('#datosProv').dataTable();

                                    });
                                    $(document).ready(function () {
                                        $('#estadoSwitch').bootstrapSwitch();
                                    });
        </script>
        <script>
            const input = document.querySelector('input[type=number]');

            input.addEventListener('input', (event) => {
                const value = event.target.value;
                if (value && !/^[0-9]*$/.test(value)) {
                    event.target.value = value.replace(/[^0-9]/g, '');
                }
            });
        </script> 

        <script type="text/javascript">
            $(".rowButton").click(function () {
                var $row = $(this).closest("tr");
                var clave = $row.find("td.Clave").text();
                var nombre = $row.find("td.Nombre").text();
                var sts = $row.find("td.Sts").text();
                var clues = $row.find("td.clues").text();
                var direc = $row.find("td.Direc").text();
                var tipo = $row.find("td.Tipo").text();
                var regSa = $row.find("td.RegSa").text();
                var resSa = $row.find("td.ResSa").text();



                $("#claveMod").val(clave);
                $("#nombreMod").val(nombre);
                $("#estatusMod").val(sts);
                $("#direccionMod").val(direc);
                $("#cluesMod").val(clues);
                $("#tipoMod").val(tipo);
                $("#regSaMod").val(regSa);
                $("#resSaMod").val(resSa);


            });
            $('#tipou').change(function () {
                var tipou = $('#tipou').val();
                if (tipou !== '') {
                    $('#TipoU').val(tipou);
                }
            });

            $('#juris').change(function () {
                var juris = $('#juris').val();

                if (juris !== '') {
                    $('#jurisU').val(juris);
                }
            });


        </script>
        <script>


            function isNumberKey(evt, obj)
            {
                var charCode = (evt.which) ? evt.which : event.keyCode;
                if (charCode === 13 || charCode > 31 && (charCode < 48 || charCode > 57)) {
                    if (charCode === 13) {
                        frm = obj.form;
                        for (i = 0; i < frm.elements.length; i++)
                            if (frm.elements[i] === obj)
                            {
                                if (i === frm.elements.length - 1)
                                    i = -1;
                                break
                            }
                        /*ACA ESTA EL CAMBIO*/
                        if (frm.elements[i + 1].disabled === true)
                            tabular(e, frm.elements[i + 1]);
                        else
                            frm.elements[i + 1].focus();
                        return false;
                    }
                    return false;
                }
                return true;
            }


            function valida_alta() {
                var Clave = document.getElementById('Clave').value;
                var Nombre = document.getElementById("Nombre").value;
                if (Nombre === "" || Clave === "") {
                    alert("Tiene campos vacíos, verifique.");
                    return false;
                }
            }
        </script>
        <script language="javascript">
            function justNumbers(e)
            {
                var keynum = window.event ? window.event.keyCode : e.which;
                if ((keynum == 8) || (keynum == 46))
                    return true;
                return /\d/.test(String.fromCharCode(keynum));
            }
            otro = 0;
            function LP_data() {
                var key = window.event.keyCode; //codigo de tecla. 
                if (key < 48 || key > 57) {//si no es numero 
                    window.event.keyCode = 0; //anula la entrada de texto. 
                }
            }
            function anade(esto) {
                if (esto.value === "(55") {
                    if (esto.value.length === 0) {
                        if (esto.value.length === 0) {
                            esto.value += "(";
                        }
                    }
                    if (esto.value.length > otro) {
                        if (esto.value.length === 3) {
                            esto.value += ") ";
                        }
                    }
                    if (esto.value.length > otro) {
                        if (esto.value.length === 9) {
                            esto.value += "-";
                        }
                    }
                    if (esto.value.length < otro) {
                        if (esto.value.length === 4 || esto.value.length === 9) {
                            esto.value = esto.value.substring(0, esto.value.length - 1);
                        }
                    }
                } else {
                    if (esto.value.length === 0) {
                        if (esto.value.length === 0) {
                            esto.value += "(";
                        }
                    }
                    if (esto.value.length > otro) {
                        if (esto.value.length === 4) {
                            esto.value += ") ";
                        }
                    }
                    if (esto.value.length > otro) {
                        if (esto.value.length === 9) {
                            esto.value += "-";
                        }
                    }
                    if (esto.value.length < otro) {
                        if (esto.value.length === 4 || esto.value.length === 9) {
                            esto.value = esto.value.substring(0, esto.value.length - 1);
                        }
                    }
                }
                otro = esto.value.length

            }


            function tabular(e, obj)
            {
                tecla = (document.all) ? e.keyCode : e.which;
                if (tecla != 13)
                    return;
                frm = obj.form;
                for (i = 0; i < frm.elements.length; i++)
                    if (frm.elements[i] == obj)
                    {
                        if (i == frm.elements.length - 1)
                            i = -1;
                        break
                    }
                /*ACA ESTA EL CAMBIO*/
                if (frm.elements[i + 1].disabled == true)
                    tabular(e, frm.elements[i + 1]);
                else
                    frm.elements[i + 1].focus();
                return false;
            }

        </script> 


</html>

