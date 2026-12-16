<%--
    Document   : ParametrofacturaU
    Created on : 14/04/2015, 12:58:35 PM
    Author     : sistemas_cedis
    Updated on : 16/12/2026
--%>

<%@page import="java.text.DecimalFormat"%>
<%@page import="javax.print.PrintServiceLookup"%>
<%@page import="javax.print.PrintService"%>
<%@page import="java.sql.ResultSet"%>
<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@page import="conn.*" %>
<!DOCTYPE html>
<%java.text.DateFormat df = new java.text.SimpleDateFormat("yyyyMMddhhmmss"); %>
<%java.text.DateFormat df2 = new java.text.SimpleDateFormat("yyyy-MM-dd"); %>
<%java.text.DateFormat df3 = new java.text.SimpleDateFormat("dd/MM/yyyy"); %>
<%DecimalFormat format = new DecimalFormat("####,###");%>
<%

    HttpSession sesion = request.getSession();
    String usua = "";
    String tipo = "";
    int Parametro = 0;
    String Proyecto = "", Parametro1 = "";
    mx.medalfa.sialss.facturacion.ReglaRemision.Tipo tipoRemisionUsuario = mx.medalfa.sialss.facturacion.ReglaRemision.Tipo.NORMAL;
    if (sesion.getAttribute("nombre") != null) {
        usua = (String) sesion.getAttribute("nombre");
        tipo = (String) sesion.getAttribute("Tipo");
    } else {
        response.sendRedirect("index.jsp");
    }
    ConectionDB con = new ConectionDB();
String ubicaciones = "";
    String fecha_ini = "", fecha_fin = "";
    try {
        fecha_ini = request.getParameter("fecha_ini");
        fecha_fin = request.getParameter("fecha_fin");
    } catch (Exception e) {

    }
    if (fecha_ini == null) {
        fecha_ini = "";
    }
    if (fecha_fin == null) {
        fecha_fin = "";
    }
%>
<html>

    <head>
        <meta http-equiv="Content-Type" content="text/html; charset=UTF-8">
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <!-- Estilos CSS -->
        <link href="css/bootstrap.css" rel="stylesheet">
        <link rel="stylesheet" href="css/cupertino/jquery-ui-1.10.3.custom.css" />
        <link href="css/datepicker3.css" rel="stylesheet">
        <link rel="stylesheet" type="text/css" href="css/dataTables.bootstrap.css">
        <!---->

        <title>SIALSS</title>
    </head>
    <body>
        <div class="container">
            <div class="panel-title">
            </div>
            <%if ( tipo.equals("14")) {%>
            <%@include file="jspf/menuPrincipalCompra.jspf" %>
            <% } else {%>
            <%@include file="jspf/menuPrincipal.jspf" %>
            <% }%>

            <div class="panel-heading">
                <h3 class="panel-title">Parámetro de facturación para usuarios SIALSS</h3>
            </div>
            <form action="ParametroCsrd" method="post">


                <div class="panel-body">    
                    <div class="container">
                        <div class="row col-sm-12">
                            <%
                                try {
                                    con.conectar();
                                   
                                    ResultSet Consulta = con.consulta("SELECT PU.F_Id, IFNULL(P.F_DesProy, '') AS Proyecto, PU.F_Parametro FROM tb_parametrousuario PU LEFT JOIN ( SELECT F_Id, F_DesProy FROM tb_proyectos ) P ON PU.F_Proyecto = P.F_Id WHERE PU.F_Usuario = '" + usua + "';");

                                    if (Consulta.next()) {
                                        Parametro = Consulta.getInt(1);
                                        Parametro1 = Consulta.getString(3);
                                        Proyecto = Consulta.getString(2);
                                    }
                                    tipoRemisionUsuario = mx.medalfa.sialss.facturacion.ReglaRemision.deUsuario(con.actual(), usua);

                            %>   

                            <div class="sialss-filtros">
                                <div class="sialss-filtros__campo">
                                    <label for="ParametroActual">Parámetro actual</label>
                                    <input type="text" class="form-control" readonly="" id="ParametroActual" name="Proyecto" value="<%=Parametro1%>" />
                                </div>
                                <div class="sialss-filtros__campo">
                                    <label for="SltParametro">Nuevo parámetro</label>
                                    <select name="SltParametro" id="SltParametro" class="form-control" required aria-required="true" aria-describedby="SltParametro-error">
                                        <option value="0">-- Seleccione --</option>
                                        <%
                                            Consulta = con.consulta("SELECT * FROM tb_ubicafact;");
                                            while (Consulta.next()) {
                                                
                                        %>
                                        <option value="<%=Consulta.getString(1)%>"><%=Consulta.getString(2)%></option>
                                        <%

                                            }
                                        %>
                                    </select>
                                    <small id="SltParametro-error" class="sialss-campo-error" role="alert" hidden></small>
                                </div>
                                <div class="sialss-filtros__campo">
                                    <label for="ProyectoActual">Proyecto actual</label>
                                    <input type="text" class="form-control" readonly="" id="ProyectoActual" name="Proyecto" value="<%=Proyecto%>" />
                                </div>
                                <div class="sialss-filtros__campo">
                                    <label for="SltProyecto">Nuevo proyecto</label>
                                    <select name="SltProyecto" id="SltProyecto" class="form-control" required aria-required="true" aria-describedby="SltProyecto-error">
                                        <option value="0">-- Seleccione --</option>
                                        <%
                                            Consulta = con.consulta("SELECT * FROM tb_proyectos;");
                                            while (Consulta.next()) {
                                        %>
                                        <option value="<%=Consulta.getString(1)%>"><%=Consulta.getString(2)%></option>
                                        <%
                                            }
                                        %>
                                    </select>
                                    <small id="SltProyecto-error" class="sialss-campo-error" role="alert" hidden></small>
                                </div>
                                <div class="sialss-filtros__campo">
                                    <label for="SltTipoRemision">Tipo de remisión</label>
                                    <select name="SltTipoRemision" id="SltTipoRemision" class="form-control" aria-describedby="tipoRemisionRegla">
                                        <% for (mx.medalfa.sialss.facturacion.ReglaRemision.Tipo t : mx.medalfa.sialss.facturacion.ReglaRemision.Tipo.values()) { %>
                                        <option value="<%=t.name()%>" data-regla="<%=t.regla%>" <%=t == tipoRemisionUsuario ? "selected" : ""%>><%=t.nombre%><%=t == mx.medalfa.sialss.facturacion.ReglaRemision.Tipo.NORMAL ? " (por defecto)" : ""%></option>
                                        <% } %>
                                    </select>
                                    <small id="tipoRemisionRegla" class="sialss-tiporemi__ayuda"><%=tipoRemisionUsuario.regla%>.</small>
                                </div>
                            </div>
                            <p class="sialss-tiporemi__nota">El nuevo parámetro y el nuevo proyecto son obligatorios (aunque sean los mismos que el actual). El tipo de remisión
                                se aplica a la facturación automática y a la manual: solo se remisionan los lotes que cumplen su regla.</p>
                            <%
                                } catch (Exception e) {
                                    System.out.println(e.getMessage());
                                } finally {
                                    con.cierraSegura();
                                }%>
                        </div>
                    </div>
                </div>      
                <br/>
                <div class="panel-footer">
                    <div class="row center-block">
                        <div class="col-sm-6">
                            <button class="btn btn-block btn-success" id="accion" name="accion" value="ActualizarU" onclick="return confirma();">Actualizar&nbsp;<label class="glyphicon glyphicon-search"></label></button>                        
                        </div>                           
                    </div>
                </div> 
                <br/>
                <div class="panel panel-info">
                    <div class="table table-info table-responsive">
                        
                        
                        
                        <table class="table table-responsive table-bordered" id="tableparametrou">
                            <thead class="thead-dark">
                            <th scope="col">#</th>
                            <th scope="col">Ubicación</th> 
                            <th scope="col">Ubica Descripción </th>
                            <th scope="col">Código de Barras</th>
                            
                            </thead>
                            <tbody>
                                <% try {
                                con.conectar();
                                
                                ResultSet Consul0 = con.consulta("SELECT F_UbicaSQL FROM tb_ubicafact WHERE F_idUbicaFac = '"+  Parametro +"';");
                                int listado = 1;
                                while (Consul0.next()) {                                        
                                   ubicaciones = Consul0.getString(1);
                                   System.out.println("Ubicaciones:"+ubicaciones);
                                      }    
                                 ResultSet Consul = con.consulta("SELECT F_Ubica,u1.F_DesUbi, u1.F_Cb  FROM tb_lote l INNER JOIN tb_ubica u1 ON F_Ubica = F_ClaUbi  "+ ubicaciones +"  GROUP BY F_Ubica;");
                           
                               while (Consul.next()) {        
                          %>          
                                        

                                <tr>
                                    <td scope="row"><%= listado %></td>
                                    <td><%=Consul.getString(1)%></td>
                                    <td><%=Consul.getString(2)%></td>
                                    <td><%=Consul.getString(3)%></td>
                                </tr>

                            <%    listado = listado + 1;   
                                } 

                            } catch (Exception e) {
                                e.getMessage();
                            } finally {
                                con.cierraSegura();
                            }
                        %>
                            </tbody>
                        </table>
                                                  
                    </div>
                </div>
                


            </form>
        </div>


        <%@include file="jspf/piePagina.jspf" %>
        <!-- 
        ================================================== -->
        <!-- Se coloca al final del documento para que cargue mas rapido -->
        <!-- Se debe de seguir ese orden al momento de llamar los JS -->
        <script src="js/jquery-1.9.1.js"></script>
        <script src="js/bootstrap.js"></script>
        <script src="js/jquery-ui-1.10.3.custom.js"></script>
        <script src="js/bootstrap-datepicker.js"></script>
        <script src="js/jquery.dataTables.js"></script>
        <script src="js/dataTables.bootstrap.js"></script>
  <script>
            
              $(document).ready(function () {
                $('#tableparametrou').dataTable();
                $('#SltTipoRemision').on('change', function () {
                    $('#tipoRemisionRegla').text($(this).find(':selected').data('regla') + '.');
                });
                $('#SltTipoRemision').data('inicial', $('#SltTipoRemision').val());
                $('#SltParametro, #SltProyecto').on('change', function () {
                    if ($(this).val() !== '0') { marcaError($(this), ''); }
                });
             });

            // Botón Actualizar: parámetro y proyecto obligatorios; resume lo que cambia y pide confirmación antes de enviar.
            function marcaError(sel, texto) {
                var err = $('#' + sel.attr('id') + '-error');
                sel.attr('aria-invalid', texto ? 'true' : 'false');
                err.text(texto || '').prop('hidden', !texto);
            }
            function confirma() {
                var param = $('#SltParametro'), proy = $('#SltProyecto'), tipo = $('#SltTipoRemision');
                var faltan = [];
                marcaError(param, param.val() === '0' ? 'Seleccione el nuevo parámetro.' : '');
                marcaError(proy, proy.val() === '0' ? 'Seleccione el nuevo proyecto.' : '');
                if (param.val() === '0') { faltan.push('el nuevo parámetro'); }
                if (proy.val() === '0') { faltan.push('el nuevo proyecto'); }
                if (faltan.length) {
                    alert('Seleccione ' + faltan.join(' y ') + '. «-- Seleccione --» no es una opción válida.');
                    (param.val() === '0' ? param : proy).focus();
                    return false;
                }
                var nuevoParam = $.trim(param.find(':selected').text()), nuevoProy = $.trim(proy.find(':selected').text());
                var tipoAntes = $.trim(tipo.find('option[value="' + tipo.data('inicial') + '"]').text());
                var lineas = [
                    '- Parámetro: ' + ($('#ParametroActual').val() || 'sin parámetro') + ' → ' + nuevoParam,
                    '- Proyecto: ' + ($('#ProyectoActual').val() || 'sin proyecto') + ' → ' + nuevoProy,
                    '- Tipo de remisión: ' + (tipo.val() === tipo.data('inicial') ? tipoAntes + ' (sin cambio)'
                            : tipoAntes + ' → ' + $.trim(tipo.find(':selected').text()))
                ];
                return confirm('¿Desea actualizar su parámetro de facturación?\n\n' + lineas.join('\n'));
            }

             
        </script>
    </body>
</html>

