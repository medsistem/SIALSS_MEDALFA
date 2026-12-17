<%--
    Document   : NuevoUsuario
    Created on : 17/02/2014, 03:34:46 PM
    Author     : sistemas_cedis
    Updated on : 17/12/2026
--%>

<%@page import="java.util.logging.Logger"%>
<%@page import="java.util.logging.Level"%>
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
        return;
    }
    // Alta de usuarios: solo superusuario, ADMINISTRADOR y ADMIN ALMACEN (ModificacionPass también lo valida).
    if (!mx.medalfa.sialss.seguridad.PoliticaSesion.esAdministrador(sesion)) {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        request.getRequestDispatcher("/sinPermiso.jsp").forward(request, response);
        return;
    }

    ConectionDB con = new ConectionDB();
    String F_Nombre="",F_Apellido="",F_ApellidoM="",F_Correo="",F_Id="",F_Usu="";
    try{
        F_Nombre = (String) sesion.getAttribute("F_Nombre");
        F_Apellido = (String) sesion.getAttribute("F_Apellido");
        F_ApellidoM = (String) sesion.getAttribute("F_ApellidoM");
        F_Correo = (String) sesion.getAttribute("F_Correo");
        F_Id = (String) sesion.getAttribute("F_Id");
        F_Usu = (String) sesion.getAttribute("F_Usu");
        
    }catch(Exception e){
        System.out.println(e.getMessage());
    }
    if(F_Nombre == null){ F_Nombre = ""; }
    if(F_Apellido == null){ F_Apellido = ""; }
    if(F_ApellidoM == null){ F_ApellidoM = ""; }
    if(F_Correo == null){ F_Correo = ""; }
    if(F_Id == null){ F_Id = ""; }
    if(F_Usu == null){ F_Usu = ""; }

    // Cuando ModificacionPass rechaza el alta regresa aquí con el motivo; se conserva lo capturado, menos la contraseña.
    String errorAlta = (String) request.getAttribute("errorAlta");
    java.util.Map<String, String> capturado = new java.util.HashMap<>();
    for (String campo : new String[]{"Nombre", "ApellidoP", "ApellidoM", "Correo", "Usuario", "TipUsuario", "Area", "ListProyect"}) {
        String v = errorAlta == null ? null : request.getParameter(campo);
        capturado.put(campo, v == null ? "" : mx.medalfa.sialss.seguridad.Html.escapar(v));
    }
%>
<html>
    <head>
        <meta http-equiv="Content-Type" content="text/html; charset=UTF-8">
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <!-- Estilos CSS -->
        <link href="css/bootstrap.css" rel="stylesheet">
        <link href="css/datepicker3.css" rel="stylesheet">
        <link rel="stylesheet" type="text/css" media="all" href="ValidaPass/style.css" />
        <link href="css/select2.css" rel="stylesheet" type="text/css"/>
        <!---->
        <script src="http://code.jquery.com/jquery-1.7.min.js"></script>
        <script src="ValidaPass/script.js"></script>
        
        <title>SIALSS</title>
    </head>
    <body>
        <div class="container">

            <%@include file="jspf/menuPrincipal.jspf"%>
            <% String seccionUsuarios = "nuevo"; %>
            <%@include file="jspf/usuariosSecciones.jspf"%>
            <style>
                /* ValidaPass/style.css fija los input a 328 px: aquí cada campo ocupa su columna de la rejilla. */
                .sialss-nuevo-usuario input.form-control, .sialss-nuevo-usuario select.form-control {
                    width: 100%; height: 36px; padding: 6px 12px; font-size: 14px; box-shadow: none; }
                .sialss-nuevo-usuario .sialss-insumo__campo { position: relative; }
                .sialss-nuevo-usuario .sialss-insumo__ayuda { font-size: 12px; color: var(--s-texto-2, #6b7a80); }
                .sialss-nuevo-usuario__proyectos { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; }
                @media (max-width: 560px) { .sialss-nuevo-usuario__proyectos { grid-template-columns: 1fr; } }
                .sialss-nuevo-usuario #pswd_info { top: 100%; left: 0; right: auto; z-index: 20; margin-top: 8px; }
                .sialss-nuevo-usuario #pswd_info::before { left: 20px; }
                p.sialss-mensaje { margin: 0 0 16px; }
            </style>
            <h2>Nuevo Usuario</h2>
            <% if (errorAlta != null) { %>
            <p class="sialss-mensaje sialss-mensaje--error" role="alert"><%=mx.medalfa.sialss.seguridad.Html.escapar(errorAlta)%></p>
            <% } else if ("1".equals(request.getParameter("creado"))) { %>
            <p class="sialss-mensaje sialss-mensaje--ok" role="status">Usuario creado correctamente.</p>
            <% } %>
            <form action="ModificacionPass" method="post" class="sialss-insumo sialss-nuevo-usuario">
                <input type="hidden" name="action" value="AltaUsuario" />
                <div class="sialss-insumo__rejilla">
                    <div class="sialss-insumo__campo">
                        <label for="Nombre">Nombre *</label>
                        <input type="text" class="form-control" name="Nombre" id="Nombre" value="<%=capturado.get("Nombre")%>" required="" />
                    </div>
                    <div class="sialss-insumo__campo">
                        <label for="ApellidoP">Apellido paterno *</label>
                        <input type="text" class="form-control" name="ApellidoP" id="ApellidoP" value="<%=capturado.get("ApellidoP")%>" required="" />
                    </div>
                    <div class="sialss-insumo__campo">
                        <label for="ApellidoM">Apellido materno *</label>
                        <input type="text" class="form-control" name="ApellidoM" id="ApellidoM" value="<%=capturado.get("ApellidoM")%>" required="" />
                    </div>
                    <div class="sialss-insumo__campo">
                        <label for="Correo">Correo electrónico *</label>
                        <input type="email" class="form-control" name="Correo" id="Correo" value="<%=capturado.get("Correo")%>" placeholder="nombre@empresa.com" required="" />
                    </div>
                    <div class="sialss-insumo__campo">
                        <label for="Usuario">Usuario *</label>
                        <input type="text" class="form-control" name="Usuario" id="Usuario" value="<%=capturado.get("Usuario")%>" placeholder="Con el que inicia sesión" required="" />
                    </div>
                    <div class="sialss-insumo__campo">
                        <label for="pswd">Contraseña *</label>
                        <input type="password" class="form-control" min="6" maxlength="8" name="pswd" id="pswd" autocomplete="new-password" required="" />
                        <div id="pswd_info">
                            <h4>Requerimiento del password:</h4>
                            <ul>
                                <li id="capital" class="invalid"><strong>Una Letra Mayuscula</strong></li>
                                <li id="number" class="invalid"><strong>Un Número</strong></li>
                                <li id="length" class="invalid"><strong> 8 Caracteres</strong></li>
                                <li id="igual" class="invalid"><strong> Contraseña Igual</strong></li>
                            </ul>
                        </div>
                    </div>
                    <div class="sialss-insumo__campo">
                        <label for="pswd2">Repita la contraseña *</label>
                        <input type="password" class="form-control" min="6" maxlength="8" name="pswd2" id="pswd2" autocomplete="new-password" required="" />
                        <span class="sialss-insumo__ayuda">Entréguela en persona: no se envía por correo y el sistema pedirá cambiarla en el primer acceso.</span>
                    </div>
                    <div class="sialss-insumo__campo">
                        <label for="TipUsu">Tipo de usuario *</label>
                        <select class="form-control" name="TipUsuario" id="TipUsu" required="true">
                            <option value="Tipo usuario" >Tipo Usuario</option>
                            <%                                try {
                                    con.conectar();
                                    ResultSet rset = null;

                                    // Sin perfiles suspendidos; ADMINISTRADOR y SUPERUSUARIO solo los asigna el superusuario.
                                    rset = con.consulta(mx.medalfa.sialss.usuarios.PerfilDao.consultaParaAltaDeUsuarios(con.actual(),
                                            mx.medalfa.sialss.seguridad.PoliticaSesion.esSuperusuario(session)));

                                    while (rset.next()) {
                            %>
                            <option value="<%=rset.getString(1)%>" <%=rset.getString(1).equals(capturado.get("TipUsuario")) ? "selected" : ""%>><%=rset.getString(2)%></option>
                            <%
                                    }
                                } catch (Exception e) {
                                    Logger.getLogger("NuevoUsuario.jsp").log(Level.SEVERE, null, e);
                                } finally {
                                    try {
                                        con.cierraConexion();
                                    } catch (Exception ex) {
                                        Logger.getLogger("NuevoUsuario.jsp").log(Level.SEVERE, null, ex);
                                    }
                                }
                            %>

                        </select>
                    </div>
                    <%-- Área (tb_area): solo para usuarios de Almacén; por omisión la de quien da de alta. --%>
                    <div class="sialss-insumo__campo" id="filaArea">
                        <label for="Area">Área</label>
                        <select class="form-control" name="Area" id="Area">
                            <option value="">Seleccione el área</option>
                            <% try (java.sql.Connection nuCon = mx.medalfa.sialss.config.BaseDatos.GENERAL.conexion()) { %>
                            <%= mx.medalfa.sialss.usuarios.AreaUsuario.opciones(nuCon, errorAlta == null ? (String) session.getAttribute("Area") : capturado.get("Area")) %>
                            <% } catch (java.sql.SQLException e) {
                                   Logger.getLogger("NuevoUsuario.jsp").log(Level.SEVERE, null, e);
                               } %>
                        </select>
                        <span class="sialss-insumo__ayuda">RECIBO ve al entrar las citas del día. No aplica a Compras.</span>
                    </div>
                    <div class="sialss-insumo__campo sialss-insumo__campo--doble">
                        <label for="SelectProyect">Proyectos *</label>
                        <div class="sialss-nuevo-usuario__proyectos">
                            <input type="text" name="ListProyect" class="form-control" id="ListProyect" value="<%=capturado.get("ListProyect")%>" readonly="true" placeholder="Ninguno elegido" required="true" aria-label="Proyectos elegidos"/>
                            <select name="SelectProyect" id="SelectProyect" class="form-control" aria-label="Agregar proyecto">
                        <option value="">Agregar proyecto…</option>
                        <%
                            try {
                                con.conectar();
                                ResultSet Proyect = con.consulta("SELECT P.F_Id,P.F_DesProy FROM tb_proyectos P GROUP BY P.F_Id;");
                                while (Proyect.next()) {
                        %>
                        <option value="<%=Proyect.getString(1)%>"><%=Proyect.getString(2)%></option>
                        <%
                                }
                            } catch (Exception e) {
                            } finally {
                                con.cierraSegura();
                            }
                        %>
                            </select>
                        </div>
                        <span class="sialss-insumo__ayuda">Elija uno o más; se van sumando a la izquierda. Limpiar borra la lista.</span>
                    </div>
                </div>
                <div class="sialss-insumo__botones">
                    <input class="btn btn-success" type="submit" id="action" value="Crear usuario" onclick="return valida_alta();" />
                    <input class="btn btn-default" type="button" name="limpiar" id="limpiar" value="Limpiar" onclick="window.location = 'NuevoUsuario.jsp';" />
                </div>
                <p class="sialss-insumo__nota">Los campos marcados con * son obligatorios.</p>
            </form>
                    <div style="display: none;" class="text-center sialss-cargando" role="status" aria-label="Cargando" id="Loader">
                        <img src="imagenes/carga%20info/sialss_cargando.gif" height="150" />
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
        <script>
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
                        if ($("#Usuario").val() == "") {
                            missinginfo += "\n El campo Usuario no debe de estar vacío";
                        }
                        if ($("#pswd").val() == "") {
                            missinginfo += "\n El campo Contraseña no debe de estar vacío";
                        }
                        if ($("#pswd2").val() == "") {
                            missinginfo += "\n El campo Repetir Contraseña no debe de estar vacío";
                        }
                        
                            if ($("#TipUsuario").val() == "") {
                                missinginfo += "\n El campo Tipo de Usuario no debe de estar vacío";
                            }
                            
                            if ($("#ListProyect").val() == "") {
                                missinginfo += "\n El campo Proyecto no debe de estar vacío";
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
           <script>
            $(document).ready(function () {
                $('#SelectProyect').change(function () {
                    $('#proyecto').prop('checked', true);
                    var Lista = $('#ListProyect').val();
                    var valor = $('#SelectProyect').val();
                    $('#SelectProyect').val('');  // vuelve a "Agregar proyecto…" para elegir otro
                    if (!valor || ("," + Lista + ",").indexOf("," + valor + ",") >= 0) {
                        return;  // sin proyecto o ya agregado
                    }
                    if (Lista != "") {
                        $('#ListProyect').val(Lista + "," + valor + "");
                    } else {
                        $('#ListProyect').val("" + valor + "");
                    }
                });
            });
        </script>

        <script>
            function soloLetras(e){
                key = e.keyCode || e.which;
                tecla = String.fromCharCode(key).toLowerCase();
                letras = " áéíóúabcdefghijklmnñopqrstuvwxyz";
                especiales = "8-37-39-46";
                tecla_especial = false
                    for(var i in especiales){
                    if(key == especiales[i])
                    {
                        tecla_especial = true;
                        break;
                    }
                }

                if(letras.indexOf(tecla)== -1 && !tecla_especial){
                    return false;
                }
            }
        </script>

        <script > 
        /**
         * Función para validar una dirección de correo
         * Tiene que recibir el identificador del formulario 
         **/

        function validateMail(idMail)
        {
                //Creamos un objeto 
                object=document.getElementById(idMail);
                valueForm=object.value;
 
                // Patron para el correo
                var patron=/^\w+([\.-]?\w+)*@\w+([\.-]?\w+)*(\.\w{2,4})+$/;
                if(valueForm.search(patron) == 0)
                {
                        //Mail correcto
                        object.style.color="#000";
                        return;
                }
                //Mail incorrecto
                object.style.color="#f00";
        }

        </script>
        <%@include file="jspf/piePagina.jspf" %>
    </body>
</html>
