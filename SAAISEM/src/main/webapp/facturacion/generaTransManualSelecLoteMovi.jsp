<%--
    Document   : generaTransManualSelecLoteMovi
    Created on : 17/02/2014, 03:34:46 PM
    Author     : sistemas_cedis
    Updated on : 07/12/2026
--%>

<%@page import="java.util.Date"%>
<%@page import="java.sql.ResultSet"%>
<!--%@page contentType="text/html" pageEncoding="UTF-8"%-->
<%@page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>

<%@page import="conn.*" %>
<!DOCTYPE html>
<%java.text.DateFormat df2 = new java.text.SimpleDateFormat("yyyy-MM-dd"); %>
<%
request.setCharacterEncoding("UTF-8");
response.setContentType("text/html;charset=UTF-8");
    HttpSession sesion = request.getSession();
    String usua = "", tipo = "";
    if (sesion.getAttribute("nombre") != null) {
        usua = (String) sesion.getAttribute("nombre");
        tipo = (String) sesion.getAttribute("Tipo");
    } else {
        response.sendRedirect("../index.jsp");
    }
    ConectionDB con = new ConectionDB();

    String ClaCli = "", FechaEnt = "", ClaPro = "", DesPro = "", Cantidad = "", Mov = "", DesProyecto = "", Proyecto = "";

    try {
        ClaCli = (String) sesion.getAttribute("ClaCliFM");
        FechaEnt = (String) sesion.getAttribute("FechaEntFM");
        ClaPro = (String) sesion.getAttribute("ClaProFM");
        DesPro = (String) sesion.getAttribute("DesProFM");
        Cantidad = (String) request.getAttribute("Cantidad");
        Mov = (String) request.getAttribute("Mov");
        DesProyecto =(String) request.getAttribute("DesProyecto");
        Proyecto = (String) request.getAttribute("Proyecto");
        System.out.println("DesProyecto: "+DesProyecto);
    } catch (Exception e) {

    }
    if (ClaCli == null) {
        ClaCli = "";
    }
    if (FechaEnt == null) {
        FechaEnt = "";
    }
    if (ClaPro == null) {
        ClaPro = "";
    }
    if (DesPro == null) {
        DesPro = "";
    }
    if (Cantidad == null) {
        Cantidad = "";
    }
    if (Mov == null) {
        Mov = "0";
    }
    if (DesProyecto == null) {
        DesProyecto = "";
    }
    if (Proyecto == null) {
        Proyecto = "";
    }
    System.out.println("Movimiento: " + Mov);
    int Movi = Integer.parseInt(Mov);

%>
<html>
    <head>
        <meta http-equiv="Content-Type" content="text/html; charset=UTF-8">
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <!-- Estilos CSS -->
        <link href="css/bootstrap.css" rel="stylesheet" type="text/css"/>
        <link href="css/cupertino/jquery-ui-1.10.3.custom.css" rel="stylesheet" type="text/css"/>
        <link href="css/dataTables.bootstrap.css" rel="stylesheet" type="text/css"/>
        <link href="css/jquery.dataTables.css" rel="stylesheet" type="text/css"/>
        <!---->
        <title>SIALSS MOVI</title>
    </head>
    <body>
        <div class="container">
            <h4>Módulo - Sistema de Administración de Almacenes (SAA)</h4>

            <%if (tipo.equals("13") || tipo.equals("14")) {%>
            <%@include file="../jspf/menuPrincipalCompra.jspf" %>
            <% } else {%>
            <%@include file="../jspf/menuPrincipal.jspf" %>
            <% }%>
            <div class="row">
                <div class="col-sm-12">
                    <h2>Movimiento proyecto <%=DesProyecto%></h2>
                </div>
            </div>
            <hr/>
            <form action="FacturacionManual" method="post">
                <input type="hidden" class="form-control" name="Proyecto" id="Proyecto" value="<%=Proyecto%>"/>
                <input type="hidden" class="form-control" name="DesProyecto" id="DesProyecto" value="<%=DesProyecto%>"/>
                <div class="row">

                    <div class="panel panel-default">

                        <div class="panel-body">
                            <div class="row">
                                <div class="col-sm-1">
                                    <h4>Clave:</h4>
                                </div>
                                <div class="col-sm-2">
                                    <input class="form-control" readonly="" value="<%=ClaPro%>"/>
                                </div>
                                <div class="col-sm-2">
                                    <h4>Descripción:</h4>
                                </div>
                                <div class="col-sm-7">
                                    <textarea class="form-control" readonly=""><%=DesPro%></textarea>
                                </div>
                            </div>
                            <br/>

                        </div>
                        <div class="panel-footer">
                            <div class="row">
                                <div class="col-sm-2">
                                    <h4>Cantidad:</h4>
                                </div>
                                <div class="col-sm-2">
                                    <input class="form-control" name="Cantidad" id="Cantidad" value="<%=Cantidad%>"/>
                                </div>
                                <div class="col-sm-2 col-sm-offset-6">
                                    <a class="btn btn-block btn-default" href="facturacion/CapturaMovi.jsp">Regresar</a>
                                </div>
                            </div>

                        </div>
                        <%   if ((Movi > 1) && (Movi < 51)) {%>
                        <div class="panel-footer">
                            <div class="row">

                                <div class="col-sm-6">
                                    <a class="btn btn-block btn-default btn-primary" href="facturacion/AltaLote.jsp?DesProyecto=<%=DesProyecto%>&Proyecto=<%=Proyecto%>" target="_black"><span class="glyphicon glyphicon-cloud-upload">&nbsp;Nuevo Lote</span></a>
                                </div>  

                                <div class="col-sm-2">
                                    <input class="form-control" id="Cantidad" name="Cantidad" type="hidden" value="<%=Cantidad%>" />
                                    <input class="form-control" id="Mov" name="Mov" type="hidden" value="<%=Mov%>" />
                                    <button class="btn btn-block btn-primary glyphicon glyphicon-refresh" name="accion" value="Refresh" onclick="return validaSeleccionar();">Actualiza</button>
                                </div>

                            </div>
                        </div>   
                        <% } %>
                    </div>
                </div>
            </form>
            <div class="row">
                <div class="panel ">
                    <table class="table table-responsivetable-condensed table-striped table-bordered" id="movimien">
                        <thead>
                        <th class="text-center">Clave</th>
                        <th class="text-center">Origen</th>
                        <th class="text-center">Lote</th>
                        <th class="text-center">Caducidad</th>
                        <th class="text-center">Ubicación</th>
                        <th class="text-center">Cantidad</th>
                            <%   if (Movi > 50) { %>
                        <th class="text-center">Apartado</th>
                            <% } %>
                        <th class="text-center">Marca</th>
                        <th class="text-center">Proveedor</th>
                        <th class="text-center">Proyecto</th>
                        <th class="text-center">Seleccionar</th>
                        </thead>
                        <%
                            try {
                                ResultSet rset = null;
                                con.conectar();
                                if ((Movi > 1) && (Movi < 51)) {
                                    // rset = con.consulta("SELECT l.F_ClaPro, l.F_ClaLot, DATE_FORMAT( l.F_FecCad, '%d/%m/%Y' ), l.F_Ubica, l.F_ExiLot, l.F_IdLote, l.F_FolLot, m.F_DesMar, o.F_DesOri, pro.F_NomPro, p.F_DesProy FROM tb_lote AS l INNER JOIN tb_marca AS m ON l.F_ClaMar = m.F_ClaMar INNER JOIN tb_medica AS me ON me.F_ClaPro = l.F_ClaPro INNER JOIN tb_proveedor AS pro ON l.F_ClaOrg = pro.F_ClaProve INNER JOIN tb_proyectos AS p ON l.F_Proyecto = p.F_Id INNER JOIN tb_origen AS o ON l.F_Origen = o.F_ClaOri INNER JOIN tb_ubicanueva ON l.F_Ubica = tb_ubicanueva.DescUbi COLLATE utf8_general_ci WHERE l.F_ClaPro = '" + ClaPro + "' AND l.F_ClaLot != 'X' AND P.F_Id = '" + Proyecto + "' ORDER BY l.F_Origen ASC, l.F_FecCad ASC; ");
                                    rset = con.consulta("SELECT l.F_ClaPro, l.F_ClaLot, DATE_FORMAT( l.F_FecCad, '%d/%m/%Y' ), l.F_Ubica, l.F_ExiLot, l.F_IdLote, l.F_FolLot, m.F_DesMar, o.F_DesOri, pro.F_NomPro, p.F_DesProy, IF(IFNULL(cmt.F_IdLot,0) ,1,0) AS valido "
                                            + "FROM tb_lote AS l "
                                            + "INNER JOIN tb_marca AS m ON l.F_ClaMar = m.F_ClaMar "
                                            + "INNER JOIN tb_medica AS me ON me.F_ClaPro = l.F_ClaPro "
                                            + "INNER JOIN tb_proveedor AS pro ON l.F_ClaOrg = pro.F_ClaProve "
                                            + "INNER JOIN tb_proyectos AS p ON l.F_Proyecto = p.F_Id "
                                            + "INNER JOIN tb_ubicanueva ON l.F_Ubica = tb_ubicanueva.DescUbi COLLATE utf8_general_ci "
                                            + "INNER JOIN tb_origen AS o ON l.F_Origen = o.F_ClaOri "
                                            + "LEFT JOIN tb_capmovtemp AS cmt ON l.F_IdLote = cmt.F_IdLot AND cmt.F_StsFact = 3 "
                                            + "WHERE l.F_ClaPro = '" + ClaPro + "' AND l.F_ClaLot != 'X' AND P.F_Id = '" + Proyecto + "'  "
                                            + "ORDER BY l.F_Origen ASC, l.F_FecCad ASC; ");
                                } else {
                                    rset = con.consulta("SELECT l.F_ClaPro, l.F_ClaLot, DATE_FORMAT( l.F_FecCad, '%d/%m/%Y' ), l.F_Ubica, l.F_ExiLot, l.F_IdLote, l.F_FolLot, m.F_DesMar, o.F_DesOri, pro.F_NomPro, p.F_DesProy, IF(IFNULL(cmt.F_IdLot,0) ,1,0) AS valido  "
                                            + "FROM tb_lote AS l "
                                            + "INNER JOIN tb_marca AS m ON l.F_ClaMar = m.F_ClaMar "
                                            + "INNER JOIN tb_medica AS me ON me.F_ClaPro = l.F_ClaPro "
                                            + "INNER JOIN tb_proveedor AS pro ON l.F_ClaOrg = pro.F_ClaProve "
                                            + "INNER JOIN tb_proyectos AS p ON l.F_Proyecto = p.F_Id "
                                            + "INNER JOIN tb_origen AS o ON l.F_Origen = o.F_ClaOri "
                                            + "LEFT JOIN tb_capmovtemp AS cmt ON l.F_IdLote = cmt.F_IdLot AND cmt.F_StsFact = 3 "
                                            + "WHERE l.F_ClaPro = '" + ClaPro + "' and F_ExiLot!=0 AND F_Ubica NOT IN ('MODULA','MODULA2','A0S') "
                                            + "ORDER BY  l.F_Origen, F_FecCad asc;");
                                }

                                while (rset.next()) {
                                    int cant = 0, cantTemp = 0;
                                    int cantLot = rset.getInt(5);
                                    //ResultSet rset2 = con.consulta("select SUM(F_Cant) from tb_facttemp where F_IdLot = '" + rset.getString("F_IdLote") + "' and (F_StsFact = '0' or F_StsFact = '3') ");
                                    ResultSet rset2 = con.consulta("SELECT IFNULL(SUM(F_Cant),0) AS Apartado FROM tb_capmovtemp AS cmt WHERE F_IdLot = '" + rset.getString("F_IdLote") + "' AND (cmt.F_StsFact = '0' OR cmt.F_StsFact = '3')");

                                    while (rset2.next()) {
                                        if (rset2.wasNull()) {
                                            cantTemp = 0;
                                        } else {
                                            cantTemp = rset2.getInt(1);
                                        }

                                    }
                                    if ((Movi > 1) && (Movi < 51)) {
                                        cant = cantLot;
                                    } else {
                                        cant = cantLot - cantTemp;
                                    }
                                    System.out.println("cant: " + cant);
                        %>
                        <tr>
                            <td class="text-center"><%=rset.getString(1)%></td>
                            <td><%=rset.getString("F_DesOri")%></td>
                            <td class="text-center"><%=rset.getString(2)%></td>
                            <td class="text-center"><%=rset.getString(3)%></td>
                            <td><%=rset.getString(4)%></td>
                            <td class="text-center"><%=cant%></td>
                            <%   if (Movi > 50) {%>
                            <td class="text-center"><%=cantTemp%></td>
                            <%  }%>
                            <td><%=rset.getString("F_DesMar")%></td>
                            <td><%=rset.getString(10)%></td>
                            <td><%=rset.getString(11)%></td>
                            <td class="text-center">
                                <form action="FacturacionManual" method="post">

                                    <input name="FolLot" value="<%=rset.getString(7)%>" class="hidden" readonly=""/>
                                    <input name="IdLot" value="<%=rset.getString(6)%>" class="hidden" readonly=""/>
                                    <input name="Cant" id="Cant<%=rset.getString(6)%>" class="hidden" value="<%=Cantidad%>"/>
                                    <input name="CantAlm_<%=rset.getString(6)%>" class="hidden" id="CantAlm_<%=rset.getString(6)%>" value="<%=cant%>"/>

                                    <% if (rset.getInt("valido") == 1) { %>
                                    <button class="btn btn-block btn-warning" disabled><span class="glyphicon glyphicon-ok"></span></button>
                                        <%   } else {  %>
                                        <%if ((Movi > 1) && (Movi < 51)) {%>
                                    <button name="accion" value="AgregarClaveTMov" id="<%=rset.getString(6)%>" class="btn btn-block btn-primary" onclick="return validaCantidadMov(this.id);"><span class="glyphicon glyphicon-ok"></span></button>
                                        <%} else {%>
                                    <button name="accion" value="AgregarClaveTMov" id="<%=rset.getString(6)%>" class="btn btn-block btn-primary" onclick="return validaCantidad(this.id);"><span class="glyphicon glyphicon-ok"></span></button>
                                        <%}%>

                                    <%  }%>


                                </form>
                            </td>
                        </tr>
                        <%
                                }
                                con.cierraConexion();
                            } catch (Exception e) {
                                System.out.println(e.getMessage());
                            }
                        %>
                    </table>
                </div>

            </div>
            <%@include file="../jspf/piePagina.jspf" %>
    </body>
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

                                        $(document).ready(function () {
                                            $('#movimien').dataTable();

                                        });

                                        function cambiaLoteCadu(elemento) {
                                            var indice = elemento.selectedIndex;
                                            document.getElementById('SelectCadu').selectedIndex = indice;
                                        }

                                        function validaCantidad(e) {
                                            var cantidadSol = document.getElementById('Cantidad').value;
                                            document.getElementById('Cant' + e).value = cantidadSol;
                                            var cantidadAlm = document.getElementById('CantAlm_' + e).value;
                                            if (parseInt(cantidadSol) > parseInt(cantidadAlm)) {
                                                alert('La cantidad a facturar no puede ser mayor a la cantidad de esa ubicación');
                                                return false;
                                            }

                                            /*var confirma = confirm('Seguro de usar esta ubicación?');
                                             if (confirma === false) {
                                             return false;
                                             }*/
                                        }
                                        function validaCantidadMov(e) {
                                            var cantidadSol = document.getElementById('Cantidad').value;
                                            document.getElementById('Cant' + e).value = cantidadSol;
                                            var cantidadAlm = document.getElementById('CantAlm_' + e).value;


                                            /*var confirma = confirm('Seguro de usar esta ubicación?');
                                             if (confirma === false) {
                                             return false;
                                             }*/
                                        }
    </script>
</html>

