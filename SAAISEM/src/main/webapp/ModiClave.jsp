<%--
    Document   : ModiClave
    Created on : 17/02/2014, 03:34:46 PM
    Author     : sistemas_cedis
    Updated on : 07/12/2026
--%>

<%@page import="com.gnk.util.Calendario"%>
<%@page import="java.text.DecimalFormatSymbols"%>
<%@page import="java.text.DecimalFormat"%>
<%@page import="java.sql.ResultSet"%>
<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@page import="conn.*" %>
<!DOCTYPE html>
<%java.text.DateFormat df = new java.text.SimpleDateFormat("yyyyMMddhhmmss"); %>
<%java.text.DateFormat df2 = new java.text.SimpleDateFormat("yyyy-MM-dd"); %>
<%java.text.DateFormat df3 = new java.text.SimpleDateFormat("dd/MM/yyyy"); %>
<%
    DecimalFormat formatter = new DecimalFormat("#,###,###");
    DecimalFormat formatterDecimal = new DecimalFormat("#,###,##0.00");
    DecimalFormatSymbols custom = new DecimalFormatSymbols();
    custom.setDecimalSeparator('.');
    custom.setGroupingSeparator(',');
    formatter.setDecimalFormatSymbols(custom);
    formatterDecimal.setDecimalFormatSymbols(custom);
    HttpSession sesion = request.getSession();
    String usua = "", Clave = "", DesTipo = "", F_DesPro = "",F_PrePro ="", F_StsPro = "", F_Catipo = "", F_Costo = "";
    String F_ClaProSS = "", OriNim = "", CostoNim = "", Grupo = "", Comentario = "", Catalogo = "",  F_DesOri = "";
    int tipo = 0, F_IncMen = 0, CantMax = 0, F_Origen = 0;
    int ban1 = 0, ban2 = 0, ban3 = 0, ban4 = 0, ban5 = 0, ban6 = 0, ban7 = 0, ban8 = 0, ban9 = 0, ban10 = 0, ban11 = 0, ban12 = 0, ban13 = 0, ban14 = 0, ban15 = 0, ban16 = 0, ban216 = 0, ban17 = 0, ban217 = 0, ban18 = 0, ban19 = 0, ban20 = 0, ban30 = 0;
    int bProIsem = 0;
    if (sesion.getAttribute("nombre") != null) {
        usua = (String) sesion.getAttribute("nombre");
    } else {
        response.sendRedirect("index.jsp");
    }
    try {
        Clave = request.getParameter("Clave");
    } catch (Exception e) {

    }

    //boolean editable = Calendario.first3WorkDays();
    
    ConectionDB con = new ConectionDB();

    try {
        con.conectar();

        ResultSet rset = con.consulta("SELECT F_ClaPro, F_DesPro, F_StsPro, F_TipMed, F_Costo, F_Origen, F_Catipo, F_IncMen, F_N1, F_N2, F_N3, F_N4, F_N5, F_N6, F_N7, F_N8, F_N9, F_N10, F_N11, F_N12, F_N13, F_N14, F_N15, F_N16, F_N17, F_OriNim, F_CostoNim, F_Grupo, F_Comentario, F_Catalogo, F_CantMax, F_ProIsem, F_PrePro,F_DesOri, F_ClaProSS FROM tb_medica m INNER JOIN tb_origen as o ON   F_Origen = F_ClaOri  where F_ClaPro = "+ Clave +" ORDER BY F_ClaPro+0 ASC;");
        while (rset.next()) {
            F_DesPro = rset.getString(2);
            F_StsPro = rset.getString(3);
            tipo = Integer.parseInt(rset.getString(4));
            F_Costo = rset.getString(5);
            F_PrePro = rset.getString(33);
            F_Origen = rset.getInt(6);
            F_DesOri = rset.getString(34);
            F_ClaProSS = rset.getString(35) == null ? "" : rset.getString(35);
            F_Catipo = rset.getString(7);
            F_IncMen = rset.getInt(8);
            ban1 = rset.getInt(9);
            ban2 = rset.getInt(10);
            ban3 = rset.getInt(11);
            ban4 = rset.getInt(12);
            ban5 = rset.getInt(13);
            ban6 = rset.getInt(14);
            ban7 = rset.getInt(15);
            ban8 = rset.getInt(16);
            ban9 = rset.getInt(17);
            ban10 = rset.getInt(18);
            ban11 = rset.getInt(19);
            ban12 = rset.getInt(20);
            ban13 = rset.getInt(21);
            ban14 = rset.getInt(22);
            ban15 = rset.getInt(23);
            ban16 = rset.getInt(24);
            ban17 = rset.getInt(25);
            OriNim = rset.getString(26);
            CostoNim = rset.getString(27);
            Grupo = rset.getString(28);
            Comentario = rset.getString(29);
            Catalogo = rset.getString(30);
            CantMax = rset.getInt(31);
            bProIsem = rset.getInt(32);
        }
        con.cierraConexion();
    } catch (Exception e) {

    }

%>
<html>
    <head>
        <meta http-equiv="Content-Type" content="text/html; charset=UTF-8">
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <!-- Estilos CSS -->
        <link href="css/bootstrap.css" rel="stylesheet">
        <link rel="stylesheet" href="css/cupertino/jquery-ui-1.10.3.custom.css" />
        <link rel="stylesheet" type="text/css" href="css/dataTables.bootstrap.css">
        <!---->
        <title>SIALSS</title>
        <link href="css/sialss-app.css?v=2.0.63" rel="stylesheet">
            <%-- Tablas anchas con scroll horizontal (css/sialss-app.css + js/sialss-tablas.js) --%>
        <script src="<%=request.getContextPath()%>/js/sialss-tablas.js?v=3" defer></script>
</head>
    <body>
        <%
            String[][] nivelesUnidad = {
                {"1", "UM y C"}, {"2", "CSR"}, {"3", "CSU, CAT, UNEMES y geriátricos"}, {"4", "CEAPS"},
                {"5", "CISAME"}, {"6", "MAT"}, {"7", "MOyCAE"}, {"8", "HM"},
                {"9", "HG"}, {"10", "HMI"}, {"11", "HSV"}, {"12", "HMI Pretelini"},
                {"13", "CM"}, {"14", "HP"}, {"15", "S.U.E.M."}, {"16", "LESP"}};
            int[] nivelesMarcados = {ban1, ban2, ban3, ban4, ban5, ban6, ban7, ban8, ban9, ban10, ban11, ban12, ban13, ban14, ban15, ban16};
            String grupoActual = Grupo == null ? "" : Grupo.trim();
            String oriNimActual = OriNim == null ? "" : OriNim.trim();
        %>
        <%-- Mismo diseño que AltaClave.jsp; los nombres de los campos son los que lee Medicamentos (accion=Modificar). --%>
        <div class="container sialss-insumo">
            <h1>MEDALFA</h1>
            <h4>SISTEMA INTEGRAL DE ADMINISTRACIÓN Y LOGÍSTICA PARA SERVICIOS DE SALUD (SIALSS)</h4>
            <hr/>
            <div class="panel panel-success">
                <div class="panel-heading">
                    <h3 class="panel-title">Modificar insumo para la salud</h3>
                </div>
                <div class="panel-body">
                    <form role="form" name="formulario1" id="formulario1" method="post" action="Medicamentos">
                        <div class="sialss-insumo__rejilla">
                            <div class="sialss-insumo__campo">
                                <label for="Clave">Clave</label>
                                <input type="text" class="form-control" id="Clave" name="Clave" maxlength="60" value="<%=Clave%>" readonly>
                            </div>
                            <div class="sialss-insumo__campo">
                                <label for="ClaveSSVer">Clave SS</label>
                                <input type="text" class="form-control" id="ClaveSSVer" value="<%=F_ClaProSS%>" readonly>
                            </div>
                            <fieldset class="sialss-insumo__campo">
                                <legend>Estatus</legend>
                                <div class="sialss-insumo__opciones">
                                    <label><input type="radio" name="radiosts" value="A"<%= "S".equals(F_StsPro) ? "" : " checked" %>> Activo</label>
                                    <label><input type="radio" name="radiosts" value="S"<%= "S".equals(F_StsPro) ? " checked" : "" %>> Suspendido</label>
                                </div>
                            </fieldset>
                            <div class="sialss-insumo__campo sialss-insumo__campo--ancho">
                                <label for="Descripcion">Descripción *</label>
                                <input type="text" class="form-control" id="Descripcion" maxlength="250" name="Descripcion" value="<%=F_DesPro%>" required>
                            </div>
                            <div class="sialss-insumo__campo sialss-insumo__campo--ancho">
                                <label for="Presentacion">Presentación *</label>
                                <input type="text" class="form-control" id="Presentacion" maxlength="60" name="Presentacion" value="<%=F_PrePro%>" required>
                            </div>
                            <div class="sialss-insumo__campo">
                                <label for="selectorigen">Origen *</label>
                                <select class="form-control" name="selectorigen" id="selectorigen" required>
                                    <%
                                        try {
                                            con.conectar();
                                            ResultSet rset = con.consulta("SELECT * FROM tb_origen;");
                                            while (rset.next()) {
                                    %>
                                    <option value="<%=rset.getString(1)%>"<%= rset.getInt(1) == F_Origen ? " selected" : "" %>><%=rset.getString(2)%></option>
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
                                <label for="radiotipo">Tipo de insumo *</label>
                                <select class="form-control" name="radiotipo" id="radiotipo" required>
                                    <option value="">Seleccione el tipo</option>
                                    <%
                                        try {
                                            con.conectar();
                                            ResultSet rset = con.consulta("SELECT * FROM tb_tipmed;");
                                            while (rset.next()) {
                                    %>
                                    <option value="<%=rset.getString(1)%>"<%= rset.getInt(1) == tipo ? " selected" : "" %>><%=rset.getString(2)%></option>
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

                        <fieldset class="sialss-insumo__grupo">
                            <legend>Nivel de unidad</legend>
                            <div class="sialss-insumo__acciones">
                                <button type="button" class="btn btn-default btn-sm" data-niveles="1">Marcar todos</button>
                                <button type="button" class="btn btn-default btn-sm" data-niveles="0">Quitar todos</button>
                            </div>
                            <div class="sialss-insumo__casillas">
                                <% for (int n = 0; n < nivelesUnidad.length; n++) { String[] nivel = nivelesUnidad[n]; %>
                                <label for="cat<%=nivel[0]%>"><input type="checkbox" name="cat<%=nivel[0]%>" id="cat<%=nivel[0]%>" value="<%=nivel[0]%>"<%= nivelesMarcados[n] == 1 ? " checked" : "" %>> (<%=nivel[0]%>) <%=nivel[1]%></label>
                                <% } %>
                            </div>
                        </fieldset>

                        <div class="sialss-insumo__rejilla">
                            <div class="sialss-insumo__campo">
                                <label for="Costo">Precio *</label>
                                <input type="text" class="form-control" id="Costo" name="Costo" inputmode="decimal" value="<%=F_Costo%>" required>
                            </div>
                            <div class="sialss-insumo__campo">
                                <label for="origennim">Origen NIM *</label>
                                <select name="origennim" id="origennim" class="form-control" required>
                                    <option value="">Seleccione</option>
                                    <% for (String o : new String[]{"LP", "CC", "CC/LP"}) { %>
                                    <option value="<%=o%>"<%= o.equals(oriNimActual) ? " selected" : "" %>><%=o%></option>
                                    <% } %>
                                    <% if (!oriNimActual.isEmpty() && !java.util.Arrays.asList("LP", "CC", "CC/LP").contains(oriNimActual)) { %>
                                    <option value="<%=oriNimActual%>" selected><%=oriNimActual%></option>
                                    <% } %>
                                </select>
                            </div>
                            <div class="sialss-insumo__campo">
                                <label for="GrupoNim">Grupo terapéutico *</label>
                                <select class="form-control" name="GrupoNim" id="GrupoNim" required>
                                    <option value="">Seleccione el grupo</option>
                                    <%
                                        boolean grupoEnCatalogo = false;
                                        try {
                                            con.conectar();
                                            ResultSet rset = con.consulta("SELECT * FROM tb_gruptera;");
                                            while (rset.next()) {
                                                String g = rset.getString(2);
                                                boolean esActual = g != null && g.trim().equalsIgnoreCase(grupoActual);
                                                grupoEnCatalogo |= esActual;
                                    %>
                                    <option value="<%=g%>"<%= esActual ? " selected" : "" %>><%=g%></option>
                                    <%
                                            }
                                            con.cierraConexion();
                                        } catch (Exception e) {
                                            out.println(e.getMessage());
                                        }
                                        if (!grupoEnCatalogo && !grupoActual.isEmpty() && !"0".equals(grupoActual)) {
                                    %>
                                    <option value="<%=grupoActual%>" selected><%=grupoActual%></option>
                                    <% } %>
                                </select>
                            </div>
                            <div class="sialss-insumo__campo">
                                <label for="CantRecibir">Cantidad máxima a recibir *</label>
                                <input type="number" min="0" class="form-control" id="CantRecibir" name="CantRecibir" value="<%=CantMax%>" required>
                            </div>
                        </div>

                        <% java.util.Set<String> proyectosMarcados = new java.util.TreeSet<>(String.CASE_INSENSITIVE_ORDER);
                           try (java.sql.Connection cxMarcados = mx.medalfa.sialss.config.BaseDatos.GENERAL.conexion()) {
                               proyectosMarcados = mx.medalfa.sialss.proyectos.InsumoProyectos.marcadas(cxMarcados, request.getParameter("Clave"));
                           } catch (Exception exMarcados) { } %>
                        <%@include file="jspf/proyectosInsumo.jspf" %>

                        <div class="sialss-insumo__botones">
                            <button class="btn btn-success" type="submit" name="accion" value="Modificar">Guardar cambios</button>
                            <a href="<%= (tipo == 2504 || tipo == 2505) ? "medicamento.jsp" : "catalogoEquipos.jsp" %>" class="btn btn-warning">Regresar</a>
                        </div>
                    </form>
                    <p class="sialss-insumo__nota">Los campos marcados con * son obligatorios.</p>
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
        <script>
            // Nivel de unidad: marcar o quitar todos.
            document.querySelectorAll('[data-niveles]').forEach(function (b) {
                b.addEventListener('click', function () {
                    var valor = b.getAttribute('data-niveles') === '1';
                    document.querySelectorAll('.sialss-insumo__casillas input[type=checkbox]').forEach(function (c) { c.checked = valor; });
                });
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
                var missinginfo = "";
                var radiotipo = ($("#radiotipo1")).val();
                alert(radiotipo);
                if ($("#Clave").val() == "") {
                    missinginfo += "\n El campo Clave no debe de estar vacío";
                }
                if ($("#Descripcion").val() == "") {
                    missinginfo += "\n El campo Descripcion no debe de estar vacío";
                }
                if ($("#radiosts").val() == "") {
                    missinginfo += "\n El campo Descripcion no debe de estar vacío";
                }
                if ($("#Costo").val() == "") {
                    missinginfo += "\n El campo Costo no debe de estar vacío";
                }
                if (missinginfo != "") {
                    missinginfo = "\n TE HA FALTADO INTRODUCIR LOS SIGUIENTES DATOS PARA ENVIAR PETICIÓN DE SOPORTE:\n" + missinginfo + "\n\n ¡INGRESA LOS DATOS FALTANTES Y TRATA OTRA VEZ!\n";
                    alert(missinginfo);

                    return false;
                } else {

                    return true;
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
                var key = window.event.keyCode;//codigo de tecla. 
                if (key < 48 || key > 57) {//si no es numero 
                    window.event.keyCode = 0;//anula la entrada de texto. 
                }
            }
            function anade(esto) {
                if (esto.value.length === 0) {
                    if (esto.value.length == 0) {
                        esto.value += "(";
                    }
                }
                if (esto.value.length > otro) {
                    if (esto.value.length == 4) {
                        esto.value += ") ";
                    }
                }
                if (esto.value.length > otro) {
                    if (esto.value.length == 9) {
                        esto.value += "-";
                    }
                }
                if (esto.value.length < otro) {
                    if (esto.value.length == 4 || esto.value.length == 9) {
                        esto.value = esto.value.substring(0, esto.value.length - 1);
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
        <script type="text/javascript">
            function selecOp()
            {
                var select = $("#ComentarioNimSelect").val();

                $("#ComentarioNim").val(select);


            }
        </script> 
    </body>
</html>



