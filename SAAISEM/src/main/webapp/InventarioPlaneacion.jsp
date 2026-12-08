<%--
    Document   : InventarioPlaneacion
    Created on : 08/12/2026
    Author     : sistemas_cedis
    Updated on : 08/12/2026
--%><%-- Almacén › Inventario › Planeación de Inventarios: crea un inventario total o cíclico (por ubicación, clave,
     clasificación ABC o al azar), congela la existencia, asigna contadores y cancela. Servlet /InventarioFisico
     (mx.medalfa.sialss.inventario.fisico). Requiere despliegue/inventario_fisico.sql. --%>
<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%
    HttpSession sesion = request.getSession();
    if (sesion.getAttribute("nombre") == null) {
        response.sendRedirect(request.getContextPath() + "/indexalmacen.jsp");
        return;
    }
    if (!mx.medalfa.sialss.inventario.fisico.InventarioServlet.autorizado(sesion, mx.medalfa.sialss.inventario.fisico.InventarioServlet.PLANEACION)) {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        request.getRequestDispatcher("/sinPermiso.jsp").forward(request, response);
        return;
    }
    String tipo = (String) sesion.getAttribute("Tipo");
    request.setAttribute("catSinSalir", Boolean.TRUE);
    String catTitulo = "Planeación de Inventarios";
    String catDescripcion = "Programe un inventario total o un cíclico. Al crearlo se congela la existencia de sus ubicaciones; luego se cuenta a ciegas en Captura de Conteo y se ajusta en Revisión y Ajuste de Inventario.";
%>
<!DOCTYPE html>
<html lang="es">
    <head>
        <meta charset="utf-8">
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <link href="css/bootstrap.css" rel="stylesheet">
        <title>SIALSS · Planeación de Inventarios</title>
    </head>
    <body>
        <%@include file="jspf/catalogoEncabezado.jspf" %>
        <div class="container sialss-catv sialss-if">
            <section class="sialss-if__tarjeta" aria-labelledby="if-nuevo-titulo">
                <h2 id="if-nuevo-titulo">Nuevo inventario</h2>
                <form id="if-plan" autocomplete="off" novalidate>
                    <div class="sialss-if__rejilla">
                        <div class="sialss-mr__campo sialss-if__ancho">
                            <label for="if-criterio">¿Qué se va a contar?</label>
                            <select class="form-control" id="if-criterio" required>
                                <option value="TODO">Inventario total: todo el almacén (ubicaciones con existencia)</option>
                                <option value="UBICACION">Cíclico por ubicación: zona, pasillo o rack</option>
                                <option value="CLAVE">Cíclico por clave</option>
                                <option value="ABC">Cíclico por clasificación ABC (rotación)</option>
                                <option value="AZAR">Cíclico al azar: muestra de ubicaciones</option>
                            </select>
                        </div>
                        <div class="sialss-mr__campo">
                            <label for="if-proyecto">Proyecto</label>
                            <select class="form-control" id="if-proyecto"><option value="">Todos los proyectos</option></select>
                        </div>
                        <div class="sialss-mr__campo sialss-if__ancho" id="if-campo-filtro" hidden>
                            <label for="if-filtro" id="if-filtro-etiqueta">Prefijos de ubicación</label>
                            <textarea class="form-control" id="if-filtro" rows="2" maxlength="5000"></textarea>
                            <small class="sialss-if__ayuda" id="if-filtro-ayuda">Separe con comas o en renglones. Ejemplo: MDE-3, PS7-L3</small>
                        </div>
                        <fieldset class="sialss-mr__campo" id="if-campo-abc" hidden>
                            <legend class="sialss-if__leyenda">Clases a contar</legend>
                            <div class="sialss-if__checks">
                                <label><input type="checkbox" name="if-clase" value="A" checked> A · cada 30 días</label>
                                <label><input type="checkbox" name="if-clase" value="B"> B · cada 90 días</label>
                                <label><input type="checkbox" name="if-clase" value="C"> C · cada 180 días</label>
                                <label><input type="checkbox" id="if-vencidas" checked> Solo las claves que ya toca contar</label>
                            </div>
                        </fieldset>
                        <div class="sialss-mr__campo" id="if-campo-azar" hidden>
                            <label for="if-azar">Ubicaciones al azar</label>
                            <input class="form-control" id="if-azar" type="number" min="1" max="3000" value="20">
                        </div>
                        <div class="sialss-mr__campo sialss-if__ancho">
                            <label for="if-descripcion">Descripción</label>
                            <input class="form-control" id="if-descripcion" maxlength="150" required
                                   placeholder="Ejemplo: Cíclico semanal pasillo MDE-3">
                        </div>
                        <div class="sialss-mr__campo">
                            <label for="if-fecha">Fecha programada</label>
                            <input class="form-control" id="if-fecha" type="date" required>
                        </div>
                        <div class="sialss-mr__campo">
                            <label for="if-tolerancia">Tolerancia (piezas)</label>
                            <input class="form-control" id="if-tolerancia" type="number" min="0" max="100000" value="0">
                            <small class="sialss-if__ayuda">Si la diferencia de un lote es mayor, otra persona vuelve a contar la ubicación.</small>
                        </div>
                    </div>
                    <div class="sialss-mr__acciones">
                        <button type="button" class="sialss-boton" id="if-previa">Vista previa</button>
                        <button type="submit" class="sialss-boton sialss-boton--primario" id="if-crear">Crear inventario</button>
                    </div>
                </form>
                <p class="sialss-mr__estado" id="if-estado-plan" role="status" aria-live="polite"></p>
                <div class="sialss-if__previa" id="if-previa-caja" hidden></div>
            </section>

            <section class="sialss-if__tarjeta" aria-labelledby="if-abiertos-titulo">
                <h2 id="if-abiertos-titulo">Inventarios abiertos</h2>
                <p class="sialss-mr__estado" id="if-estado-lista" role="status" aria-live="polite"></p>
                <div class="sialss-mr__desplaza">
                    <table class="sialss-mr__tabla">
                        <caption class="sr-only">Inventarios abiertos y su avance</caption>
                        <thead><tr><th scope="col">#</th><th scope="col">Tipo</th><th scope="col">Descripción</th><th scope="col">Criterio</th>
                                <th scope="col">Programado</th><th scope="col">Avance</th><th scope="col">Tolerancia</th><th scope="col">Creó</th>
                                <th scope="col">Acciones</th></tr></thead>
                        <tbody id="if-abiertos"><tr><td colspan="9" class="sialss-mr__vacio">Cargando…</td></tr></tbody>
                    </table>
                </div>
            </section>

            <section class="sialss-if__tarjeta" aria-labelledby="if-abc-titulo">
                <h2 id="if-abc-titulo">Clasificación ABC</h2>
                <p class="sialss-secundario">Por rotación: piezas que salieron en los últimos 180 días (sin ajustes, transferencias ni redistribución). A llega al 80 % de las salidas, B al 95 % y C el resto. Se usa el proyecto elegido arriba.</p>
                <div class="sialss-mr__acciones">
                    <button type="button" class="sialss-boton" id="if-ver-abc">Ver clasificación ABC</button>
                    <span class="sialss-mr__resumen" id="if-abc-resumen"></span>
                </div>
                <div class="sialss-mr__desplaza" id="if-abc-caja" hidden>
                    <table class="sialss-mr__tabla">
                        <caption class="sr-only">Claves con su clase ABC y su próximo conteo</caption>
                        <thead><tr><th scope="col">Clase</th><th scope="col">Clave</th><th scope="col">Descripción</th>
                                <th scope="col" class="sialss-if__num">Salidas 180 días</th><th scope="col" class="sialss-if__num">Existencia</th>
                                <th scope="col">Último inventario</th><th scope="col">Toca contar</th></tr></thead>
                        <tbody id="if-abc"></tbody>
                    </table>
                </div>
            </section>
        </div>

        <div class="sialss-modal" id="if-modal-asignar" role="dialog" aria-modal="true" aria-labelledby="if-asignar-titulo" hidden>
            <form class="sialss-modal__caja" id="if-form-asignar" autocomplete="off">
                <div class="sialss-modal__cabeza">
                    <h2 class="sialss-modal__titulo" id="if-asignar-titulo">Asignar contador</h2>
                    <button type="button" class="sialss-modal__cerrar" data-cerrar aria-label="Cerrar">&times;</button>
                </div>
                <div class="sialss-modal__cuerpo">
                    <p id="if-asignar-inv"></p>
                    <label for="if-contador">Contador</label>
                    <select class="form-control" id="if-contador"><option value="">Cualquier contador</option></select>
                    <label for="if-prefijo" class="sialss-if__separa">Solo las ubicaciones que empiezan con (opcional)</label>
                    <input class="form-control" id="if-prefijo" maxlength="40" placeholder="Ejemplo: MDE-3">
                    <p class="sialss-if__ayuda">Se asignan las ubicaciones pendientes. El contador solo verá esas ubicaciones.</p>
                </div>
                <div class="sialss-modal__pie">
                    <button type="button" class="sialss-boton" data-cerrar>Cancelar</button>
                    <button type="submit" class="sialss-boton sialss-boton--primario">Asignar</button>
                </div>
            </form>
        </div>

        <div class="sialss-modal" id="if-modal-cancelar" role="dialog" aria-modal="true" aria-labelledby="if-cancelar-titulo" hidden>
            <form class="sialss-modal__caja" id="if-form-cancelar" autocomplete="off">
                <div class="sialss-modal__cabeza">
                    <h2 class="sialss-modal__titulo" id="if-cancelar-titulo">Cancelar inventario</h2>
                    <button type="button" class="sialss-modal__cerrar" data-cerrar aria-label="Cerrar">&times;</button>
                </div>
                <div class="sialss-modal__cuerpo">
                    <p id="if-cancelar-inv"></p>
                    <label for="if-motivo-cancelar">Motivo (5 a 200 letras)</label>
                    <textarea class="form-control" id="if-motivo-cancelar" rows="2" maxlength="200" required></textarea>
                    <p class="sialss-if__ayuda">No se ajusta nada; los conteos quedan guardados y las ubicaciones se liberan.</p>
                </div>
                <div class="sialss-modal__pie">
                    <button type="button" class="sialss-boton" data-cerrar>Regresar</button>
                    <button type="submit" class="sialss-boton sialss-boton--peligro">Cancelar inventario</button>
                </div>
            </form>
        </div>

        <div class="sialss-cargando" id="if-cargando" hidden>
            <img src="imagenes/carga%20info/sialss_cargando.gif" alt="Procesando">
        </div>
        <script src="<%=request.getContextPath()%>/js/inventario/inventarioFisico.js?v=1" defer data-ctx="<%=request.getContextPath()%>"
                data-token="<%=mx.medalfa.sialss.inventario.fisico.InventarioServlet.token(sesion)%>"></script>
        <script src="<%=request.getContextPath()%>/js/inventario/inventarioPlaneacion.js?v=1" defer></script>
        <%@include file="jspf/piePagina.jspf" %>
    </body>
</html>
