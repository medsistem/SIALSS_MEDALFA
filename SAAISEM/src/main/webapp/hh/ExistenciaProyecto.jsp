<%--
    Document   : ExistenciaProyecto
    Created on : 17/02/2014, 03:34:46 PM
    Author     : sistemas_cedis
    Updated on : 07/12/2026
--%>

<%@page import="java.text.DecimalFormatSymbols"%>
<%@page import="java.text.DecimalFormat"%>
<%@page import="java.sql.ResultSet"%>
<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@page import="conn.*" %>
<!DOCTYPE html>
<%
    double importeTotal = 0;
    float importeTotalTotal = 0;

    /**
     * Para generar las remisiones a partir de los marbetes
     */
    DecimalFormat formatter = new DecimalFormat("#,###,###");
    DecimalFormat formatterDecimal = new DecimalFormat("#,###,##0.00");
    DecimalFormatSymbols custom = new DecimalFormatSymbols();
    custom.setDecimalSeparator('.');
    custom.setGroupingSeparator(',');
    formatter.setDecimalFormatSymbols(custom);
    formatterDecimal.setDecimalFormatSymbols(custom);
    HttpSession sesion = request.getSession();
    String usua = "", tipo = "";
    if (sesion.getAttribute("nombre") != null) {
        usua = (String) sesion.getAttribute("nombre");
        tipo = (String) sesion.getAttribute("Tipo");
    } else {
        response.sendRedirect("index.jsp");
    }
%>
<html>
    <head>
        <meta http-equiv="Content-Type" content="text/html; charset=UTF-8">
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <!-- Estilos CSS -->
        <link href="../css/bootstrap.css" rel="stylesheet">
        <link href="../css/select2.css" rel="stylesheet" type="text/css"/>
        <link href="../css/sweetalert.css" rel="stylesheet" type="text/css"/>
        <link rel="stylesheet" href="../css/cupertino/jquery-ui-1.10.3.custom.css" />
        <link rel="stylesheet" type="text/css" href="../css/jquery.dataTables.css">
        <!---->
        <title>SIALSS · Existencias por proyecto</title>
    </head>
    <body>
        <% request.setAttribute("catSinSalir", Boolean.TRUE); // se entra desde el menú: sin botón Salir
           String catTitulo = "Existencias por proyecto";
           String catDescripcion = "Elige el proyecto y cómo agrupar: global por clave, por lote (con su tarima) o por ubicación (con tarima y bodega). Descarga el mismo detalle en Excel."; %>
        <%@include file="../jspf/catalogoEncabezado.jspf" %>
        <div class="container sialss-catv sialss-exi">
            <section class="sialss-exi__filtros" aria-label="Filtros de la consulta">
                <div class="sialss-exi__campo">
                    <label for="Nombre">Proyecto</label>
                    <select id="Nombre" name="Nombre" class="form-control"></select>
                </div>
                <fieldset class="sialss-exi__vista">
                    <legend>Ver existencias</legend>
                    <label><input type="radio" name="Consulta" value="1" checked> Global</label>
                    <label><input type="radio" name="Consulta" value="2"> Por lote</label>
                    <label><input type="radio" name="Consulta" value="3"> Por ubicación</label>
                </fieldset>
                <button type="button" class="sialss-boton sialss-boton--primario sialss-exi__descargar" id="Descargar">
                    <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round"
                         stroke-linejoin="round" aria-hidden="true"><path d="M12 4v11"/><path d="m7 10 5 5 5-5"/><path d="M5 20h14"/></svg>
                    Descargar Excel
                </button>
                <button type="button" class="hidden" id="Mostrar">Mostrar todos</button>
            </section>

            <div class="sialss-exi__totales" id="Registro" style="display:none;" aria-live="polite">
                <div><span>Piezas en existencia</span><strong id="total"></strong></div>
                <div><span>Claves con existencia</span><strong id="totalClave"></strong></div>
            </div>

            <section class="sialss-exi__resultado" id="folDetalle" aria-label="Existencias">
                <div id="tableTot"><div id="dynamic"><p class="sialss-exi__vacio">Elige un proyecto para ver sus existencias.</p></div></div>
            </section>
        </div>
        <%@include file="../jspf/piePagina.jspf" %>
        <!-- 
    ================================================== -->
        <!-- Se coloca al final del documento para que cargue mas rapido -->
        <!-- Se debe de seguir ese orden al momento de llamar los JS -->
        <!--script src="js/jquery-1.9.1.js"></script>
        <script src="js/jquery-2.1.4.min.js"></script>
        
        
        <script src="js/jquery.dataTables.js"></script-->
        <script src="../js/jquery-1.12.4.js"></script>
        <script src="../js/bootstrap.js"></script>
        <script src="../js/jquery-ui.js"></script>
        <script src="../js/jquery.dataTables.min_1.js"></script>
        <script src="../js/select2.js" type="text/javascript"></script>
        <script src="../js/sweetalert.min.js" type="text/javascript"></script>
        <script src="../js/existencia/ExistenciaProyecto_1.js?v=2"></script>
        <!--script src="js/jquery-1.9.1.js"></script-->
    </body>

</html>

