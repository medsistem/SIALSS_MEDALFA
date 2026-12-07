<%--
    Document   : BuscarDocumento
    Created on : 8/08/2019, 05:11:25 PM
    Author     : sistemas_cedis
    Updated on : 07/12/2026
--%>
<%@page import="com.medalfa.saa.utils.StaticText" %>
<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@include file="../jspf/header.jspf" %>
<% 
    String tipoDoc = "";
    tipoDoc = request.getParameter("tipo");
    String titulo = "Folios entregados a farmacia";
    if(tipoDoc == null){
        tipoDoc = "recibo";
        titulo = "Acuse de recibo";
    }
%>
<!DOCTYPE html>
<html>
    <head>
        <meta http-equiv="Content-Type" content="text/html; charset=UTF-8">
        <meta name="viewport" content="width=device-width, initial-scale=1, shrink-to-fit=no">
        <%@include file="../jspf/librerias_css.jspf" %>

    </head>
    <body>
        <div class="container">
            <% if (ingreso.equals("normal")) {%>
            <%@include file="../jspf/menuPrincipal.jspf" %>
            <%} else {
            %>
            <%@include file="../jspf/menuPrincipalCompra.jspf" %>
            <%}%>
        </div>

        <div class="container">

            <div class="panel panel-success">
                <div class="panel-heading">
                    <h3 class="text-center">
                        <%=titulo%>
                    </h3>
                </div>

                <div class="panel-body" >
                    <%-- Nombre con autocompletar (jQuery UI): sugiere documentos al escribir 3 letras o más. --%>
                    <div class="sialss-acuse">
                        <label for="fileName">Nombre del documento</label>
                        <div class="sialss-acuse__fila">
                            <input type="text" class="form-control" id="fileName" autocomplete="off" placeholder="Escriba al menos 3 letras del nombre o folio">
                            <button type="button" class="btn btn-success" id="searchFile" title="Buscar documentos" aria-label="Buscar documentos">
                                <span class="glyphicon glyphicon-search"></span> Buscar
                            </button>
                        </div>
                    </div>
                    <style>
                        .sialss-acuse { max-width: 720px; }
                        .sialss-acuse label { display: block; font-weight: 600; margin: 0 0 6px; }
                        .sialss-acuse__fila { display: flex; gap: 10px; }
                        .sialss-acuse__fila .form-control { flex: 1 1 auto; min-width: 0; }
                        .sialss-acuse__fila .btn { flex: none; }
                        .ui-autocomplete { max-height: 320px; overflow-y: auto; overflow-x: hidden; z-index: 1050; font-size: 14px; }
                        .ui-autocomplete .ui-menu-item-wrapper { padding: 6px 10px; }
                        @media (max-width: 480px) { .sialss-acuse__fila { flex-wrap: wrap; } .sialss-acuse__fila .btn { flex: 1 1 100%; } }
                    </style>
<!--                        <div class="col-lg-1 col-md-1 col-sm-1" >
                            <button type="button" class="btn btn-block btn-success" id="downloadKardexByFecha" ><span class="glyphicon glyphicon-save"></span></button>
                        </div>-->
                    </div>
                </div>

                <br/>

                <div class="panel panel-success" >
                    <h3>Documentos</h3>
                    <div class="panel-body table-responsive" >
                        <div id="dynamic"></div>
                    </div>
                </div>
            </div>
        </div>
        <div class="modal fade" id="myModal" tabindex="-1" role="dialog" aria-labelledby="myModalLabel" aria-hidden="true">
            <div class="modal-dialog">
                <div class="modal-content">
                    <div class="modal-header">
                        <button type="button" class="close" data-dismiss="modal" aria-label="Close"><span aria-hidden="true">&times;</span></button>
                        <h4 class="modal-title" id="myModalLabel"></h4>
                    </div>
                    <div class="modal-body">
                        <div class="text-center" id="imagenCarga">
                            <img src="${generalContext}/imagenes/carga%20info/sialss_cargando.gif" alt="" />
                        </div>
                    </div>
                    <div class="modal-footer">
                    </div>
                </div>
            </div>
        </div>
        <%@include file="../jspf/piePagina.jspf" %>
        <%@include file="../jspf/librerias_js.jspf" %>
        <script>
            localStorage.setItem("tipo","<%=tipoDoc%>");
            $("#fechaBusquedaInput").datepicker({dateFormat: 'yy-mm-dd'});
            var porFecha = <%=StaticText.KARDEX_POR_FECHA%>;
        </script>
        <script src="${generalContext}/js/archivosCargados/buscarDocumento.js?v=2"></script>
    </body>
</html>
