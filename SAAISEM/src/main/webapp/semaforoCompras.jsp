<%--
    Document   : semaforoCompras
    Created on : 02-jul-2014, 23:24:11
    Author     : sistemas_cedis
    Updated on : 16/12/2026
--%>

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
    DecimalFormat formatter2 = new DecimalFormat("#,###,###.##");
    DecimalFormatSymbols custom = new DecimalFormatSymbols();
    custom.setDecimalSeparator(',');
    formatter.setDecimalFormatSymbols(custom);
    HttpSession sesion = request.getSession();
    String Clave = "";
    int Cantidad = 0;
    Double monto = 0.0;
    String F_Ruta = "", F_FecEnt = "", Unidad1 = "", Unidad2 = "", Kardex = "";
    ResultSet rset = null;
    ResultSet rset2 = null;
    String usua = "", tipo = "", IdUsu = "", Proyecto = "";
    if (sesion.getAttribute("nombre") != null) {
        usua = (String) sesion.getAttribute("nombre");
        IdUsu = (String) sesion.getAttribute("IdUsu");
        tipo = (String) sesion.getAttribute("Tipo");
        Proyecto = (String) sesion.getAttribute("Proyecto");
    } else {
        response.sendRedirect("indexCompras.jsp");
    }
    Kardex = request.getParameter("kardex");
    if (Kardex == null) {
        Kardex = "";
    }
    ConectionDB con = new ConectionDB();
%>
<html>
    <head>
        <meta http-equiv="Content-Type" content="text/html; charset=UTF-8">
        <!-- Estilos CSS -->
        <link href="css/bootstrap.css" rel="stylesheet">
        <link href="css/datepicker3.css" rel="stylesheet">
        <link rel="stylesheet" href="css/cupertino/jquery-ui-1.10.3.custom.css" />
        <link href="//netdna.bootstrapcdn.com/bootstrap/3.0.0/css/bootstrap-glyphicons.css" rel="stylesheet">
        <link href="//netdna.bootstrapcdn.com/bootstrap/3.0.0/css/bootstrap.min.css" rel="stylesheet">
        <script src="//netdna.bootstrapcdn.com/bootstrap/3.0.0/js/bootstrap.min.js"></script>
        <!---->
        <title>SIALSS</title>



    </head>
    <body class="sialss-semaforo">
        <div class="container">
            <%@include file="jspf/menuPrincipalCompra.jspf" %>
        </div>
        <div class="container">
            <form action="semaforoCompras.jsp" method="post">
                <header class="sialss-semaforo__cabeza">
                    <div>
                        <h1 class="sialss-titulo-pagina">Semaforización de caducidades</h1>
                        <p class="sialss-semaforo__desc">Existencias por fecha de caducidad. Elige un grupo para ver solo esos lotes y descargarlos.</p>
                    </div>
                    <div class="sialss-semaforo__acciones">
                        <%if ((Kardex.equals("1")) || (Kardex.equals("2"))) {%><a class="btn btn-info" href="Procesos/gnrSemaforo.jsp?Kardex=<%=Kardex%>">Descargar <span class="glyphicon glyphicon-download-alt"></span></a><%}%>
                        <a class="btn btn-default" href="semaforoCompras.jsp">Actualizar <span class="glyphicon glyphicon-refresh"></span></a>
                    </div>
                </header>
                <div class="sialss-semaforo__filtros" role="group" aria-label="Filtrar por caducidad">
                    <a class="sialss-chip<%= (Kardex.isEmpty() || "0".equals(Kardex)) ? " sialss-chip--activo" : "" %>" href="semaforoCompras.jsp">Todos</a>
                    <label class="sialss-chip sialss-chip--rojo<%= Kardex.equals("1") ? " sialss-chip--activo" : "" %>"><input type="checkbox" name="kardex" id="kardex-menor6" value="1" onchange="this.form.submit();" <%= Kardex.equals("1") ? "checked" : "" %> /> Menor a 6 meses</label>
                    <label class="sialss-chip sialss-chip--ambar<%= Kardex.equals("2") ? " sialss-chip--activo" : "" %>"><input type="checkbox" name="kardex" id="kardex-mayor6" value="2" onchange="this.form.submit();" <%= Kardex.equals("2") ? "checked" : "" %> /> Mayor a 6 meses</label>
                </div>
                <div class="panel">

                    <div class="panel-body">
                        <table cellpadding="0" cellspacing="0" border="0" class="table table-striped table-bordered" id="datosProv">
                            <thead>
                                <tr>
                                    <td>Clave</td>
                                    <td>Nombre genérico</td>
                                    <td>Descripción</td>
                                    <td>Presentación</td>
                                    <td>Lote</td>
                                    <td>Caducidad</td>
                                    <td>Cantidad</td>
                                    <td>Origen</td>
                                    <td>Proyecto</td>
                                    <td>Semaforización</td>
                                </tr>
                            </thead>
                            <tbody>
                                <%
                                    try {
                                        con.conectar();

                                        if (Kardex.equals("1")) {
                                            rset = con.consulta("SELECT l.F_ClaPro, m.F_DesPro, l.F_ClaLot, DATE_FORMAT(l.F_FecCad, '%d/%m/%Y') AS F_FecCad, SUM(F_ExiLot), l.F_Origen, o.F_DesOri, l.F_Proyecto, p.F_DesProy, m.F_PrePro, m.F_NomGen FROM tb_lote l INNER JOIN tb_medica m ON m.F_ClaPro = l.F_ClaPro INNER JOIN tb_proyectos p ON l.F_Proyecto = p.F_Id INNER JOIN tb_origen o ON l.F_Origen = o.F_ClaOri WHERE F_ExiLot > 0 AND F_FecCad <= DATE_ADD(CURDATE(), INTERVAL 6 MONTH) GROUP BY l.F_ClaPro, l.F_ClaLot, l.F_FecCad, l.F_Origen, l.F_Proyecto;");
                                        } else if (Kardex.equals("2")) {
                                            rset = con.consulta("SELECT l.F_ClaPro, m.F_DesPro, l.F_ClaLot, DATE_FORMAT(l.F_FecCad, '%d/%m/%Y') AS F_FecCad, SUM(F_ExiLot), l.F_Origen, o.F_DesOri, l.F_Proyecto, p.F_DesProy, m.F_PrePro, m.F_NomGen FROM tb_lote l INNER JOIN tb_medica m ON m.F_ClaPro = l.F_ClaPro INNER JOIN tb_proyectos p ON l.F_Proyecto = p.F_Id INNER JOIN tb_origen o ON l.F_Origen = o.F_ClaOri WHERE F_ExiLot > 0 AND F_FecCad > DATE_ADD(CURDATE(), INTERVAL 6 MONTH) GROUP BY l.F_ClaPro, l.F_ClaLot, l.F_FecCad, l.F_Origen, l.F_Proyecto;");
                                        }
                                        while (rset.next()) {
                                %>
                                <tr>
                                    <td><%=rset.getString(1)%></td>
                                    <td><%=rset.getString(11)%></td>
                                    <td><%=rset.getString(2)%></td>
                                    <td><%=rset.getString(10)%></td>
                                    <td><%=rset.getString(3)%></td>
                                    <td><%=rset.getString(4)%></td>
                                    <td><%=rset.getString(5)%></td>
                                    <td><%=rset.getString(7)%></td>
                                    <td><%=rset.getString(9)%></td>
                                    <%if (Kardex.equals("1")) {%>

                                    <td><span class="label label-success">Menor 6 Meses</span></td>

                                    <%} else if (Kardex.equals("2")) {%>

                                    <td><span class="label label-warning">Mayor a 6 Meses</span></td>

                                    <%} else if (Kardex.equals("3")) {%>

                                    <td><span class="label label-success">Mayor a 12 Meses</span></td>
                                    <%} else {%>
                                    <td><span class="label label-success"> Mayor a 12 Meses</span></td>
                                    <%}%>


                                </tr>
                                <%
                                        }
                                        if (Kardex.equals("1")) {
                                            rset2 = con.consulta("SELECT SUM(F_ExiLot) as suma FROM tb_lote l WHERE F_FecCad <= DATE_ADD(CURDATE(), INTERVAL 6 MONTH);");
                                        } else if (Kardex.equals("2")) {
                                            rset2 = con.consulta("SELECT SUM(F_ExiLot) as suma FROM tb_lote l WHERE F_FecCad > DATE_ADD(CURDATE(), INTERVAL 6 MONTH);");
                                        }
                                        while (rset2.next()) {
                                            /*double monto1 = 0;
                                            if (rset2.getFloat("F_ClaPro") < 9999.0) {
                                                monto1 = Double.parseDouble(rset2.getString("monto"));
                                            } else {
                                                monto1 = (Double.parseDouble(rset2.getString("monto")) * 1.16);
                                            }*/
                                            Cantidad = rset2.getInt(1);
                                            //monto = monto + monto1;
                                        }
                                    } catch (Exception e) {
                                        System.out.println(e.getMessage());
                                    } finally {
                                        con.cierraSegura();
                                    }
                                %>
                            </tbody>

                        </table>
                        <div class="sialss-semaforo__total">Total de piezas <strong><%=formatter.format(Cantidad)%></strong></div>
                    </div>
                </div>
            </form>
        </div>
        <br><br><br>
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
        <script src="js/bootstrap-datepicker.js"></script>
        <script>
                                $(document).ready(function () {
                                    $('#datosProv').dataTable();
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

            function valida_clave() {
                var missinginfo = "";
                if ($("#Nombre").val() == "") {
                    missinginfo += "\n El campo Clave de la Unidad no debe de estar vacío";
                }
                if (missinginfo != "") {
                    missinginfo = "\n TE HA FALTADO INTRODUCIR LOS SIGUIENTES DATOS PARA ENVIAR PETICIÓN DE SOPORTE:\n" + missinginfo + "\n\n ¡INGRESA LOS DATOS FALTANTES Y TRATA OTRA VEZ!\n";
                    alert(missinginfo);
                    return false;
                } else {
                    return true;
                }
            }

            function valida_alta() {
                var missinginfo = "";
                if ($("#Nombre").val() == "") {
                    missinginfo += "\n El campo Clave de la Unidad no debe de estar vacío";
                }
                if ($("#FecFab").val() == "") {
                    missinginfo += "\n El campo Fecha Entrega no debe de estar vacío";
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
                        /*ACA ESTA EL CAMBIO*/
                        if (frm.elements[i + 1].disabled == true)
                            tabular(e, frm.elements[i + 1]);
                        else
                            frm.elements[i + 1].focus();
                return false;
            }

            $(function () {
                $("#FecFab").datepicker();
                $("#FecFab").datepicker('option', {dateFormat: 'dd/mm/yy'});
            });
        </script> 



    </body>
</html>
