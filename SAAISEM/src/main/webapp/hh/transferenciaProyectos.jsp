<%--
    Document   : transferenciaProyectos
    Created on : 07/12/2026
    Author     : sistemas_cedis
    Updated on : 07/12/2026
--%><%--
    Almacén › Inventario › Transferencia entre Proyectos. Se agregan varias claves (autocompletar), en cada lote se
    captura la cantidad, el proyecto nuevo y la ubicación (por defecto la que ya tiene), se juntan en "Transferencias
    por confirmar" y se confirman todas juntas con un motivo y la contraseña del usuario (servlet /TransferenciaProyectos,
    mx.medalfa.sialss.inventario.TransferenciaServlet). Cada lote que cambia de proyecto recibe un folio de lote nuevo;
    el motivo queda en la observación del kardex (conceptos 60 salida y 9 entrada).
--%>
<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%
    HttpSession sesion = request.getSession();
    if (sesion.getAttribute("nombre") == null) {
        response.sendRedirect("../index.jsp");
        return;
    }
    if (!mx.medalfa.sialss.inventario.TransferenciaServlet.autorizado(sesion)) {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        request.getRequestDispatcher("/sinPermiso.jsp").forward(request, response);
        return;
    }
    String tipo = (String) sesion.getAttribute("Tipo");
    String tpToken = mx.medalfa.sialss.inventario.TransferenciaServlet.token(sesion);
    boolean tpExcel = mx.medalfa.sialss.cargas.CargaArchivoServlet.autorizado(sesion, "/CargaArchivoTransferencia");
%>
<!DOCTYPE html>
<html lang="es">
    <head>
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <meta http-equiv="Content-Type" content="text/html; charset=UTF-8">
        <link href="../css/bootstrap.css" rel="stylesheet">
        <link rel="stylesheet" href="../css/cupertino/jquery-ui-1.10.3.custom.css" />
        <link href="../css/sweetalert.css" rel="stylesheet" type="text/css"/>
        <title>SIALSS · Transferencia entre Proyectos</title>
    </head>
    <body>
        <div class="container" id="tp-pagina" data-url="../TransferenciaProyectos"
             data-token="<%=mx.medalfa.sialss.seguridad.Html.escapar(tpToken)%>">
            <%@include file="../jspf/menuPrincipal.jspf" %>

            <h4>Transferencia entre Proyectos</h4>
            <p class="sialss-opciones__desc">Agregue una o varias claves y, en cada lote que va a cambiar de proyecto, capture la cantidad, el proyecto nuevo y la ubicación (se propone la que ya tiene). Revise la lista y confirme todo junto con el motivo y su contraseña. Cada lote transferido recibe un folio de lote nuevo y el motivo queda en el kardex.</p>

            <div class="sialss-rv__acciones">
                <% if (tpExcel) { %>
                <a class="btn btn-default" href="../CargaArchivoTransferencia.jsp"><span class="glyphicon glyphicon-upload" aria-hidden="true"></span> Carga por Excel</a>
                <% } %>
            </div>

            <fieldset class="sialss-insumo__grupo">
                <legend>Claves a transferir</legend>
                <div class="sialss-insumo__rejilla">
                    <div class="sialss-insumo__campo sialss-insumo__campo--ancho">
                        <label for="tp-clave">Clave del insumo o lote</label>
                        <div class="sialss-rv__buscar">
                            <input class="form-control" id="tp-clave" autocomplete="off" maxlength="30" autofocus
                                   placeholder="Escriba la clave o parte de la descripción y elíjala de la lista" />
                            <button class="btn btn-success" type="button" id="tp-agregar-clave">Agregar clave</button>
                        </div>
                        <p class="sialss-rv__aviso" id="tp-aviso-clave" role="status"></p>
                    </div>
                </div>
                <ul class="sialss-rv__claves" id="tp-claves" aria-label="Claves elegidas"></ul>
            </fieldset>

            <h4>Lotes con existencia</h4>
            <div class="sialss-insumo__rejilla">
                <div class="sialss-insumo__campo">
                    <label for="tp-filtro">Buscar en la tabla</label>
                    <input class="form-control" id="tp-filtro" placeholder="Proyecto, lote, ubicación…" />
                </div>
            </div>
            <div class="sialss-rv__tabla">
                <table class="table table-striped table-bordered table-condensed" id="tp-lotes">
                    <thead>
                        <tr>
                            <th scope="col">Proyecto</th>
                            <th scope="col">Clave</th>
                            <th scope="col">Lote</th>
                            <th scope="col">Caducidad</th>
                            <th scope="col">Folio</th>
                            <th scope="col">Ubicación</th>
                            <th scope="col" class="sialss-rv__num">Disponible</th>
                            <th scope="col">Cantidad</th>
                            <th scope="col">Proyecto nuevo</th>
                            <th scope="col">Ubicación donde queda</th>
                            <th scope="col">Acción</th>
                        </tr>
                    </thead>
                    <tbody id="tp-lotes-cuerpo">
                        <tr><td colspan="11" class="sialss-rv__vacio">Agregue una clave para ver sus lotes.</td></tr>
                    </tbody>
                </table>
            </div>

            <h4>Transferencias por confirmar</h4>
            <div id="tp-estado" role="status" aria-live="polite"></div>
            <div class="sialss-rv__tabla">
                <table class="table table-striped table-bordered table-condensed" id="tp-lista">
                    <thead>
                        <tr>
                            <th scope="col">#</th>
                            <th scope="col">Clave</th>
                            <th scope="col">Lote</th>
                            <th scope="col">Caducidad</th>
                            <th scope="col">De proyecto</th>
                            <th scope="col">A proyecto</th>
                            <th scope="col">Ubicación</th>
                            <th scope="col" class="sialss-rv__num">Cantidad</th>
                            <th scope="col">Quitar</th>
                        </tr>
                    </thead>
                    <tbody id="tp-lista-cuerpo"></tbody>
                </table>
            </div>
            <div class="sialss-rv__pie">
                <span class="sialss-rv__total" id="tp-total"></span>
                <span>
                    <button class="btn btn-default" type="button" id="tp-vaciar">Vaciar lista</button>
                    <button class="btn btn-success btn-lg" type="button" id="tp-confirmar">Confirmar transferencias</button>
                </span>
            </div>
        </div>

        <div class="sialss-modal" id="tp-modal" role="dialog" aria-modal="true" aria-labelledby="tp-modal-titulo" hidden>
            <form class="sialss-modal__caja" id="tp-autorizar" autocomplete="off">
                <div class="sialss-modal__cabeza">
                    <h2 class="sialss-modal__titulo" id="tp-modal-titulo">Autorizar transferencia</h2>
                    <button type="button" class="sialss-modal__cerrar" id="tp-modal-x" aria-label="Cerrar">&times;</button>
                </div>
                <div class="sialss-modal__cuerpo">
                    <p id="tp-modal-resumen"></p>
                    <label for="tp-motivo">Motivo <span class="sialss-tp__nota">(5 a 100 letras; queda en la observación del kardex)</span></label>
                    <textarea class="form-control" id="tp-motivo" rows="2" maxlength="100" required></textarea>
                    <label for="tp-contrasena" class="sialss-tp__etiqueta">Su contraseña</label>
                    <input class="form-control" id="tp-contrasena" type="password" autocomplete="current-password" required>
                    <p class="sialss-rv__aviso" id="tp-modal-error" role="alert"></p>
                </div>
                <div class="sialss-modal__pie">
                    <button type="button" class="btn btn-default" id="tp-modal-cancelar">Cancelar</button>
                    <button type="submit" class="btn btn-success" id="tp-modal-confirmar">Confirmar</button>
                </div>
            </form>
        </div>

        <%@include file="../jspf/piePagina.jspf" %>
        <div class="sialss-cargando" id="tp-cargando" hidden>
            <img src="../imagenes/carga%20info/sialss_cargando.gif" alt="Procesando">
        </div>
    </body>
    <script src="../js/jquery-1.9.1.js"></script>
    <script src="../js/bootstrap.js"></script>
    <script src="../js/jquery-ui-1.10.3.custom.js"></script>
    <script src="../js/sweetalert.min.js" type="text/javascript"></script>
    <script src="../js/inventario/transferenciaProyectos.js?v=1"></script>
</html>
