<%--
    Document   : CitasEntrega
    Created on : 02/12/2026
    Author     : sistemas_cedis
    Updated on : 07/12/2026
--%><%-- Agenda de citas de entrega de proveedores (menú ENTRADA). Datos: servlet /CitasEntrega (mx.medalfa.sialss.citas),
     pantalla: js/sialss-citas.js, estilos .sialss-citas en css/sialss-app.css. Tablas: despliegue/citas_entrega.sql. --%>
<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%
    HttpSession sesion = request.getSession();
    mx.medalfa.sialss.seguridad.Acceso menuAcceso = mx.medalfa.sialss.seguridad.PoliticaSesion.acceso(sesion);
    if (menuAcceso == null || sesion.getAttribute("nombre") == null) {
        response.sendRedirect(request.getContextPath() + "/indexalmacen.jsp");
        return;
    }
    String tipo = (String) sesion.getAttribute("Tipo");   // lo usa jspf/menuSialss.jspf
%>
<!DOCTYPE html>
<html lang="es">
    <head>
        <meta charset="utf-8">
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <link href="css/bootstrap.css" rel="stylesheet">
        <title>SIALSS · Agenda de citas de proveedores</title>
    </head>
    <body>
        <%@include file="jspf/sialssBarra.jspf"%>
        <%@include file="jspf/menuSialss.jspf"%>
        <div class="container sialss-mr sialss-citas" id="ci" data-ctx="<%=request.getContextPath()%>">
            <h1>Agenda de citas de proveedores</h1>
            <p class="sialss-secundario">Agenda cada entrega de una orden de compra en un día hábil, de 8:00 a 17:00.
                El sistema reparte las entregas entre la fecha de la OC y su fecha de entrega, estima la duración por el
                vehículo y recomienda horarios que no se cruzan con otros proveedores.</p>
            <p class="sialss-mr__estado" id="ci-estado" role="status" aria-live="polite"></p>

            <div class="sialss-citas__rejilla">
                <section class="sialss-citas__panel" aria-labelledby="ci-oc-titulo">
                    <h2 id="ci-oc-titulo">1. Orden de compra</h2>
                    <label for="ci-oc">Orden de compra abierta</label>
                    <select class="form-control" id="ci-oc"><option value="">Cargando órdenes…</option></select>
                    <p class="sialss-citas__ayuda">Solo órdenes no cerradas con piezas pendientes o con citas agendadas, de la fecha de entrega más próxima a la más lejana.</p>

                    <dl class="sialss-citas__resumen" id="ci-resumen" hidden></dl>

                    <div class="sialss-citas__recomendacion" id="ci-reco" hidden>
                        <h3 id="ci-reco-titulo">Recomendación</h3>
                        <p id="ci-reco-texto"></p>
                        <div class="sialss-citas__opciones" id="ci-opciones" role="group" aria-labelledby="ci-reco-titulo"></div>
                        <ul class="sialss-citas__avisos" id="ci-avisos"></ul>
                    </div>

                    <form id="ci-form" class="sialss-citas__form" novalidate hidden>
                        <h2 id="ci-form-titulo">2. Cita</h2>
                        <input type="hidden" id="ci-id">
                        <div class="sialss-citas__campos">
                            <div>
                                <label for="ci-fecha">Día</label>
                                <input type="date" class="form-control" id="ci-fecha" required aria-describedby="ci-fecha-ayuda">
                                <small id="ci-fecha-ayuda" class="sialss-citas__ayuda">Lunes a viernes, sin feriados ni días inhábiles.</small>
                            </div>
                            <div>
                                <label for="ci-hora">Hora de llegada</label>
                                <select class="form-control" id="ci-hora" required></select>
                            </div>
                            <div>
                                <label for="ci-vehiculo">Vehículo</label>
                                <select class="form-control" id="ci-vehiculo" required></select>
                            </div>
                            <div>
                                <label for="ci-minutos">Duración estimada</label>
                                <select class="form-control" id="ci-minutos" required></select>
                            </div>
                            <div>
                                <label for="ci-piezas">Piezas estimadas</label>
                                <input type="number" class="form-control" id="ci-piezas" min="0" step="1" inputmode="numeric">
                            </div>
                            <div class="sialss-citas__ancho">
                                <label for="ci-obs">Observaciones <span class="sialss-citas__opcional">(opcional)</span></label>
                                <input type="text" class="form-control" id="ci-obs" maxlength="300" autocomplete="off">
                            </div>
                        </div>
                        <p class="sialss-citas__cruce-aviso" id="ci-cruce" hidden></p>
                        <div class="sialss-citas__acciones">
                            <button type="submit" class="sialss-boton sialss-boton--primario" id="ci-guardar">Agendar cita</button>
                            <button type="button" class="sialss-boton" id="ci-nueva" hidden>Dejar de reprogramar</button>
                        </div>
                    </form>

                    <div id="ci-citas-oc" hidden>
                        <h2>3. Citas de esta orden</h2>
                        <div class="sialss-tabla-scroll">
                            <table class="sialss-mr__tabla">
                                <caption class="sr-only">Citas de la orden de compra seleccionada</caption>
                                <thead><tr><th scope="col">Entrega</th><th scope="col">Día</th><th scope="col">Horario</th>
                                    <th scope="col">Vehículo</th><th scope="col">Estado</th><th scope="col"><span class="sr-only">Acciones</span></th></tr></thead>
                                <tbody id="ci-citas"></tbody>
                            </table>
                        </div>
                    </div>
                </section>

                <section class="sialss-citas__panel" aria-labelledby="ci-cal-titulo">
                    <div class="sialss-citas__cal-cabeza">
                        <button type="button" class="sialss-boton" id="ci-ant" aria-label="Mes anterior">‹</button>
                        <h2 id="ci-cal-titulo">Calendario</h2>
                        <button type="button" class="sialss-boton" id="ci-sig" aria-label="Mes siguiente">›</button>
                        <button type="button" class="sialss-boton" id="ci-hoy">Hoy</button>
                    </div>
                    <div class="sialss-citas__cal" id="ci-cal" role="grid" aria-labelledby="ci-cal-titulo"></div>
                    <p class="sialss-citas__leyenda">
                        <span class="sialss-citas__muestra sialss-citas__muestra--libre"></span> Hábil
                        <span class="sialss-citas__muestra sialss-citas__muestra--inhabil"></span> Inhábil
                        <span class="sialss-citas__muestra sialss-citas__muestra--sel"></span> Día elegido
                        · La barra indica qué tanto del horario está ocupado.</p>

                    <h3 id="ci-dia-titulo">Agenda del día</h3>
                    <div class="sialss-citas__dia" id="ci-dia" aria-labelledby="ci-dia-titulo"></div>
                </section>
            </div>

            <details class="sialss-citas__panel sialss-citas__inhabiles" id="ci-inh">
                <summary>Días inhábiles</summary>
                <p class="sialss-secundario">Sábados, domingos y feriados oficiales (Ley Federal del Trabajo) ya se consideran.
                    Agrega aquí otros días sin recepción, por ejemplo inventario o Jueves y Viernes Santo.</p>
                <form id="ci-inh-form" class="sialss-citas__campos" novalidate>
                    <div>
                        <label for="ci-inh-fecha">Día</label>
                        <input type="date" class="form-control" id="ci-inh-fecha" required>
                    </div>
                    <div class="sialss-citas__ancho">
                        <label for="ci-inh-desc">Motivo</label>
                        <input type="text" class="form-control" id="ci-inh-desc" maxlength="120" required autocomplete="off">
                    </div>
                    <div class="sialss-citas__acciones"><button type="submit" class="sialss-boton sialss-boton--primario">Agregar día inhábil</button></div>
                </form>
                <table class="sialss-mr__tabla">
                    <caption id="ci-inh-anio">Días inhábiles del año</caption>
                    <thead><tr><th scope="col">Día</th><th scope="col">Motivo</th><th scope="col">Tipo</th><th scope="col"><span class="sr-only">Acciones</span></th></tr></thead>
                    <tbody id="ci-inh-lista"></tbody>
                </table>
            </details>

            <dialog class="sialss-citas__dialogo" id="ci-dlg" aria-labelledby="ci-dlg-titulo">
                <form method="dialog">
                    <h2 id="ci-dlg-titulo"></h2>
                    <div id="ci-dlg-cuerpo"></div>
                    <div id="ci-dlg-motivo" hidden>
                        <label for="ci-dlg-texto">Motivo</label>
                        <textarea class="form-control" id="ci-dlg-texto" maxlength="300" rows="3"></textarea>
                    </div>
                    <div class="sialss-citas__acciones">
                        <button type="submit" class="sialss-boton" value="no">Regresar</button>
                        <button type="submit" class="sialss-boton sialss-boton--primario" value="si" id="ci-dlg-si"></button>
                    </div>
                </form>
            </dialog>
        </div>
        <script src="<%=request.getContextPath()%>/js/sialss-citas.js?v=2" defer></script>
        <%@include file="jspf/piePagina.jspf" %>
    </body>
</html>
