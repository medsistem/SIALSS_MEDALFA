<%--
    Document   : catalogo
    Created on : 17/02/2014, 03:34:46 PM
    Author     : sistemas_cedis
    Updated on : 07/12/2026
--%>

<%@page import="java.sql.ResultSet"%>
<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@page import="conn.*" %>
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
    }
    else {
       response.sendRedirect("index.jsp");
    }
    ConectionDB con = new ConectionDB();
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
            <%-- Tablas anchas con scroll horizontal (css/sialss-app.css + js/sialss-tablas.js) --%>
        <link href="<%=request.getContextPath()%>/css/sialss-app.css?v=2.0.63" rel="stylesheet">
        <script src="<%=request.getContextPath()%>/js/sialss-tablas.js?v=3" defer></script>
</head>
    <body>
        <% String catTitulo = "Catálogo de proveedores"; String catDescripcion = "Proveedores dados de alta (tb_proveedor)."; %>
        <% request.setAttribute("catCargaUrl", "CargaArchivoProveedores.jsp"); %>
        <%@include file="jspf/catalogoEncabezado.jspf" %>
        <div class="container sialss-catv">
            <div class="panel panel-success">
                   <% if(tipo.equals("1") || tipo.equals("11") || tipo.equals("13")){ %>
                <div class="panel-body sialss-insumo">
                    <form role="form" name="formulario1" id="formulario1" method="post" action="Proveedores">
                        <%-- Mismo diseño que el alta de insumo (sialss-insumo__*); nombres de campos sin cambio. --%>
                        <div class="sialss-insumo__rejilla">
                            <div class="sialss-insumo__campo sialss-insumo__campo--doble">
                                <label for="Nombre">Nombre *</label>
                                <input type="text" class="form-control" id="Nombre" name="Nombre" maxlength="60" onKeyPress="return tabular(event, this)" required />
                            </div>
                            <div class="sialss-insumo__campo">
                                <label for="RFC">RFC</label>
                                <input type="text" class="form-control" id="RFC" name="RFC" maxlength="15" onKeyPress="return tabular(event, this)" />
                            </div>
                            <div class="sialss-insumo__campo">
                                <label for="Telefono">Teléfono *</label>
                                <input name="Telefono" type="text" class="form-control" id="Telefono" placeholder="(XXX) XXX-XXXX" inputmode="tel" onKeyPress="LP_data();
                                        anade(this);
                                        return isNumberKey(event, this);" maxlength="14" required />
                            </div>
                            <div class="sialss-insumo__campo sialss-insumo__campo--doble">
                                <label for="Direccion">Dirección</label>
                                <input type="text" class="form-control" id="Direccion" maxlength="50" name="Direccion" onKeyPress="return tabular(event, this)" />
                            </div>
                            <div class="sialss-insumo__campo">
                                <label for="Colonia">Colonia</label>
                                <input type="text" class="form-control" id="Colonia" name="Colonia" maxlength="40" onKeyPress="return tabular(event, this)" />
                            </div>
                            <div class="sialss-insumo__campo">
                                <label for="CP">C.P.</label>
                                <input type="text" class="form-control" id="CP" name="CP" maxlength="5" inputmode="numeric" onKeyPress="return isNumberKey(event, this);" />
                            </div>
                            <div class="sialss-insumo__campo sialss-insumo__campo--doble">
                                <label for="Mail">Correo electrónico</label>
                                <input type="email" class="form-control" id="Mail" name="Mail" maxlength="60" onKeyPress="return tabular(event, this)" />
                            </div>
                            <div class="sialss-insumo__campo">
                                <label for="FAX">Fax</label>
                                <input type="text" class="form-control" id="FAX" name="FAX" placeholder="(XXX) XXX-XXXX" maxlength="14" onKeyPress="LP_data();
                                        anade(this);
                                        return isNumberKey(event, this);" />
                            </div>
                        </div>
                        <div class="sialss-insumo__botones">
                            <button class="btn btn-success" type="submit" name="accion" value="guardar" onclick="return valida_alta();">Guardar proveedor</button>
                        </div>
                    </form>
                    <p class="sialss-insumo__nota">Los campos marcados con * son obligatorios.</p>
                </div>
                <% } %>
                <div class="panel-footer">
                    <table cellpadding="0" cellspacing="0" border="0" class="table table-striped table-bordered" id="datosProv">
                        <thead>
                            <tr>
                                <td>Clave</td>
                                <td>Nombre</td>
                                <td>Dirección</td>
                                <td>Teléfono</td>
                            </tr>
                        </thead>
                        <tbody>
                            <%
                                try {
                                    con.conectar();
                                    ResultSet rset = con.consulta("SELECT * FROM tb_proveedor GROUP BY F_NomPro ORDER BY F_NomPro ASC");
                                    while (rset.next()) {
                            %>
                            <tr class="odd gradeX">
                                <td><small><%=rset.getString(1)%></small></td>
                                <td><small><%=rset.getString(2)%></small></td>
                                <td><small><%=rset.getString(3)%></small></td>
                                <td><small><%=rset.getString(6)%></small></td>                            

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
        
        <%@include file="../jspf/piePagina.jspf" %>
    </body>
</html>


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
                            $(document).ready(function() {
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


    function valida_alta() {
        /*var Clave = document.formulario1.Clave.value;*/
        var Nombre = document.formulario1.Nombre.value;
        var Telefono = document.formulario1.Telefono.value;
        if (Nombre === "" || Telefono === "") {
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
