<%--
    Document   : Editapassword
    Created on : 17/02/2014, 03:34:46 PM
    Author     : sistemas_cedis
    Updated on : 17/12/2026
--%>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@page import="java.util.Date"%>
<%@page import="java.text.DecimalFormat"%>
<%@page import="java.text.DecimalFormatSymbols"%>
<%@page import="java.sql.ResultSet"%>
<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@page import="conn.*" %>
<!DOCTYPE html>
<%
    /**
     * Para verificar las compras que están en proceso de ingreso
     */
    DecimalFormat formatter = new DecimalFormat("#,###,###");
    DecimalFormat formatterDecimal = new DecimalFormat("#,###,##0.00");
    DecimalFormatSymbols custom = new DecimalFormatSymbols();
    custom.setDecimalSeparator('.');
    custom.setGroupingSeparator(',');
    formatter.setDecimalFormatSymbols(custom);
    formatterDecimal.setDecimalFormatSymbols(custom);
    HttpSession sesion = request.getSession();
    String usua = "", tipo = "", pedido = "", IdUsu = "", Usuario = "",Area="";

    //Verifica que este logeado el usuario
    if (sesion.getAttribute("nombre") != null) {
        usua = (String) sesion.getAttribute("nombre");
        tipo = (String) sesion.getAttribute("Tipo");
        IdUsu = (String) sesion.getAttribute("IdUsu");
        Usuario = (String) sesion.getAttribute("Usuario");
        Area = (String) sesion.getAttribute("Area");
    } else {
        response.sendRedirect("index.jsp");
    }

    

%>
<html>
    <head>
        <meta http-equiv="Content-Type" content="text/html; charset=UTF-8">
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <!-- Estilos CSS -->
        <link href="css/bootstrap.css" rel="stylesheet">
        <link href="css/datepicker3.css" rel="stylesheet">
        <!---->
        <link rel="stylesheet" type="text/css" media="all" href="ValidaPass/style.css" />	
        <script src="http://code.jquery.com/jquery-1.7.min.js"></script>
    <script src="ValidaPass/script.js"></script>
        <link href="css/select2.css" rel="stylesheet" type="text/css"/>
        <link href="css/bootstrap-switch.css" rel="stylesheet" type="text/css"/>
        <title>SIALSS IMSS</title>
    </head>
    <body>
        <div class="container">
            <h4>Módulo - Sistema de Administraci&oacute;n de Almacenes (SAA)</h4>

            <%@include file="../jspf/menuPrincipal.jspf"%>
            <div class="row">
                <div class="col-sm-12">
                    <h2>Editar Usuario</h2>
                </div>
            </div>
            <hr/>
            <c:if test="${errorUsuario != null}">
                <div class="alert alert-danger" role="alert"><c:out value="${errorUsuario}" /></div>
            </c:if>
            <form action="EditaPassword" method="post">
                <%-- El estatus solo lo cambian superusuario, ADMINISTRADOR y ADMIN ALMACEN (EditaPassword lo valida). --%>
                <div class="row"<%= mx.medalfa.sialss.seguridad.PoliticaSesion.esAdministrador(session) ? "" : " hidden style=\"display:none\"" %>>
                    <label class="col-sm-2">
                        Estatus
                    </label>
                    <div class="col-sm-4">                        
                        <%-- Estatus de tb_estatus_usuario: solo Activo inicia sesión. --%>
                        <select class="form-control" name="estatus" id="estatus" aria-label="Estatus del usuario">
                            <%=mx.medalfa.sialss.usuarios.EstatusUsuario.opciones(((modelos.Usuarios) request.getAttribute("usuario")) == null ? "A" : ((modelos.Usuarios) request.getAttribute("usuario")).getSts())%>
                        </select>
                        <small class="text-muted">Acceso: <c:out value="${usuario.acceso}" />. Solo un usuario Activo puede iniciar sesión.</small>
                    </div>
                        <div class="col-sm-2">
                            <input type="hidden" class="form-control" name="Id" id="Id" value="${usuario.id}" />
                            <input type="hidden" class="form-control" name="Usuarios" id="Usuarios" value="${usuario.usuario}" />
                            <input type="hidden" class="form-control" name="StsActual" id="StsActual" value="${usuario.sts}" />
                            <button class="form-control btn btn-info glyphicon glyphicon-random" name="action" value="ModificaSts">&nbsp;Modificar Sts</button>
                        </div>
                </div>
                <%-- Área (tb_area) del usuario de Almacén: solo superusuario, ADMINISTRADOR y ADMIN ALMACEN. --%>
                <% modelos.Usuarios edUsu = (modelos.Usuarios) request.getAttribute("usuario");
                   if (mx.medalfa.sialss.seguridad.PoliticaSesion.esAdministrador(session) && edUsu != null && "ALMACEN".equals(edUsu.getAcceso())) {
                       String edAreas = "";
                       try (java.sql.Connection edCon = mx.medalfa.sialss.config.BaseDatos.GENERAL.conexion()) {
                           edAreas = mx.medalfa.sialss.usuarios.AreaUsuario.opciones(edCon, edUsu.getArea());
                       } catch (java.sql.SQLException e) {
                           java.util.logging.Logger.getLogger("Editapassword.jsp").log(java.util.logging.Level.SEVERE, null, e);
                       } %>
                <div class="row">
                    <label class="col-sm-2" for="Area">
                        Área
                    </label>
                    <div class="col-sm-4">
                        <select class="form-control" name="Area" id="Area" aria-label="Área del usuario">
                            <% if (edUsu.getArea() == null) { %><option value="" selected>Sin área</option><% } %>
                            <%= edAreas %>
                        </select>
                        <small class="text-muted">Los usuarios del área RECIBO ven al entrar las citas de entrega del día.</small>
                    </div>
                    <div class="col-sm-2">
                        <button class="form-control btn btn-info" name="action" value="ModificaArea">Guardar área</button>
                    </div>
                </div>
                <% } %>
                <div class="row">
                    <label class="col-sm-2">
                        <h4>Nombre: </h4>
                    </label>
                    <div class="col-sm-4">
                        <input type="text" class="form-control" name="Nombre" id="Nombre" placeholder="Ingrese Nombre"  required="" readonly=""  value="${usuario.nombre}" />
                    </div>
                </div>
                <div class="row">
                    <label class="col-sm-2">
                        <h4>Apellido Paterno: </h4>
                    </label>
                    <div class="col-sm-4">
                        <input type="text" class="form-control" name="ApellidoP" id="ApellidoP" placeholder="Ingrese Apellido Paterno" required="" readonly="" value="${usuario.apaterno}" />
                    </div>                    
                </div>
                <div class="row">
                    <label class="col-sm-2">
                        <h4>Apellido Materno: </h4>
                    </label>
                    <div class="col-sm-4">
                        <input type="text" class="form-control" name="ApellidoM" id="ApellidoM" placeholder="Ingrese Apellido Materno" required="" readonly=""  value="${usuario.amaterno}" />
                    </div>
                </div>
                <div class="row">
                    <label class="col-sm-2">
                        <h4>Ingrese Correo: </h4>
                    </label>
                    <div class="col-sm-4">
                        <input type="text" class="form-control" name="Correo" id="Correo" placeholder="Ingrese Correo" value="<c:out value="${usuario.correo}" />" />
                    </div>
                </div>
                <div class="row">
                    <label for="pswd" class="col-sm-2">
                        <h4>Ingrese Contraseña: </h4>
                    </label>
                    <div class="col-sm-4">
                        <input type="password" class="form-control" min="8" maxlength="16" name="pswd" id="pswd" placeholder="Ingrese Contraseña Nueva" autofocus="autofocus" />
                    </div>                    
                </div>
                <div class="row">
                    <label class="col-sm-2">
                        <h4>Repita Contraseña: </h4>
                    </label>
                    <div class="col-sm-4">
                        <input type="password" class="form-control" min="8" maxlength="16" name="pswd2" id="pswd2" placeholder="Repita Contraseña Nueva" />
                    </div>
                </div>                
                <div class="row">
                    
                    <input class="form-control btn btn-block btn-info" type="submit" name="action" id="action" value="Actualizar" onclick="return valida_alta();" />
                    
                </div>
                <br/>
            </form>
            <div style="display: none;" class="text-center sialss-cargando" role="status" aria-label="Cargando" id="Loader">
                <img src="../imagenes/carga%20info/sialss_cargando.gif" height="150" />
            </div>
            <div id="pswd_info">
                <h4>Requerimiento del password:</h4>
                <ul>
                    <!--li id="letter" class="invalid">Al Menos <strong>Una Letra</strong></li-->
                    <li id="capital" class="invalid"><strong>Una Letra Mayuscula</strong></li>
                    <li id="number" class="invalid"><strong>Un Número</strong></li>
                    <li id="length" class="invalid"><strong> 8 min - 16 max Caracteres</strong></li>
                    <li id="igual" class="invalid"><strong> Contraseña Igual</strong></li>
                </ul>
            </div>
        </div>        
        <!-- 
        ================================================== -->
        <!-- Se coloca al final del documento para que cargue mas rapido -->
        <!-- Se debe de seguir ese orden al momento de llamar los JS -->
        <script src="js/jquery-1.9.1.js"></script>
        <script src="js/bootstrap.js"></script>
        <script src="js/bootstrap-datepicker.js"></script>    
        <script src="js/select2.js" type="text/javascript"></script>
        <script src="js/bootstrap-switch.js" type="text/javascript"></script>
        <script>
            $(document).ready(function () {
                // Estatus: lista (antes interruptor Activo/Suspendido).
            });
                        $("#usuario").select2();
                        function valida_alta() {

                            var missinginfo = "";
                            if ($("#Nombre").val() == "") {
                                missinginfo += "\n El campo Nombre no debe de estar vacío";
                            }
                            if ($("#ApellidoP").val() == "") {
                                missinginfo += "\n El campo Apellido Paterno no debe de estar vacío";
                            }
                            if ($("#ApellidoM").val() == "") {
                                missinginfo += "\n El campo Apellido Materno no debe de estar vacío";
                            }
                            if ($("#Correo").val() == "") {
                                missinginfo += "\n El campo Correo no debe de estar vacío";
                            }
                            if ($("#pswd").val() == "") {
                                missinginfo += "\n El campo Contraseña no debe de estar vacío";
                            }
                            if ($("#pswd2").val() == "") {
                                missinginfo += "\n El campo Repetir Contraseña no debe de estar vacío";
                            }

                            if (missinginfo != "") {
                                missinginfo = "\n TE HA FALTADO INTRODUCIR LOS SIGUIENTES DATOS PARA ACTUALIZAR INFORMACIÓN:\n" + missinginfo + "\n\n ¡INGRESA LOS DATOS FALTANTES Y TRATA OTRA VEZ!\n";
                                alert(missinginfo);

                                return false;
                            } else {
                                document.getElementById('Loader').style.display = 'block';
                                return true;
                            }

                        }

        </script>
        <%@include file="../jspf/piePagina.jspf" %>
    </body>
</html>
