/*
 * Almacén › Inventario › Transferencia entre Proyectos (hh/transferenciaProyectos.jsp).
 * Varias claves (autocompletar) → lotes → cantidad, proyecto nuevo y ubicación (por defecto la que tiene) → lista
 * "Transferencias por confirmar" → confirmar todo junto con motivo y contraseña en /TransferenciaProyectos.
 * La lista y las claves se guardan en sessionStorage. El servidor vuelve a revisar todo (proyecto, catálogo del
 * proyecto nuevo, ubicación, disponible, reglas de origen y destino) y asigna un folio de lote nuevo a cada lote.
 */
(function ($) {
    'use strict';

    var pagina = $('#tp-pagina');
    var URL = pagina.data('url');
    var TOKEN = String(pagina.data('token'));
    var GUARDA_LISTA = 'sialss.transferencia.lista';
    var GUARDA_CLAVES = 'sialss.transferencia.claves';
    var MOTIVO_MINIMO = 5;
    var MOTIVO_MAXIMO = 100;

    var claves = leerGuardado(GUARDA_CLAVES);
    var lista = leerGuardado(GUARDA_LISTA);
    var lotes = [];
    var proyectos = [];

    function leerGuardado(llave) {
        try {
            var v = JSON.parse(sessionStorage.getItem(llave) || '[]');
            return $.isArray(v) ? v : [];
        } catch (e) {
            return [];
        }
    }

    function guardar() {
        try {
            sessionStorage.setItem(GUARDA_LISTA, JSON.stringify(lista));
            sessionStorage.setItem(GUARDA_CLAVES, JSON.stringify(claves));
        } catch (e) { /* sin almacenamiento: la lista vive solo en la página */ }
    }

    function esc(t) {
        return String(t === null || t === undefined ? '' : t)
            .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;').replace(/'/g, '&#39;');
    }

    function miles(n) {
        return String(n).replace(/\B(?=(\d{3})+(?!\d))/g, ',');
    }

    function cargando(si) {
        $('#tp-cargando').prop('hidden', !si);
    }

    function error(xhr, porDefecto) {
        var r = xhr && xhr.responseJSON;
        if (!r && xhr && xhr.responseText) {
            try { r = JSON.parse(xhr.responseText); } catch (e) { r = null; }
        }
        return (r && r.error) || porDefecto;
    }

    function aviso(titulo, texto, foco) {
        swal({title: titulo, text: texto || '', type: 'error'}, function () {
            if (foco) { setTimeout(function () { foco.focus(); }, 50); }
        });
    }

    /* ------------------------------------------------------------------ claves */

    function pintarClaves() {
        var ul = $('#tp-claves').empty();
        $.each(claves, function (i, c) {
            ul.append('<li class="sialss-rv__clave">' + esc(c) + ' <button type="button" data-quitar="' + i
                + '" aria-label="Quitar la clave ' + esc(c) + '">×</button></li>');
        });
        if (!claves.length) {
            ul.append('<li class="sialss-rv__vacio">Todavía no hay claves elegidas.</li>');
        }
    }

    function agregarClave(texto) {
        var c = $.trim(texto || '');
        $('#tp-aviso-clave').text('');
        if (!c) {
            $('#tp-aviso-clave').text('Escriba una clave o un lote.');
            return;
        }
        if ($.inArray(c, claves) >= 0) {
            $('#tp-aviso-clave').text('La clave ' + c + ' ya está en la lista.');
            return;
        }
        if (claves.length >= 50) {
            $('#tp-aviso-clave').text('Puede elegir hasta 50 claves a la vez.');
            return;
        }
        claves.push(c);
        $('#tp-clave').val('');
        guardar();
        pintarClaves();
        cargarLotes();
    }

    $('#tp-clave').autocomplete({
        minLength: 2,
        delay: 250,
        source: function (req, responder) {
            $.getJSON(URL, {accion: 'claves', texto: req.term})
                .done(function (d) { responder($.isArray(d) ? d : []); })
                .fail(function () { responder([]); });
        },
        focus: function (e, ui) {
            if (e.originalEvent && e.originalEvent.originalEvent && /^key/.test(e.originalEvent.originalEvent.type)) {
                $('#tp-clave').val(ui.item.clave);
            }
            return false;
        },
        select: function (e, ui) {
            agregarClave(ui.item.clave);
            return false;
        }
    }).data('ui-autocomplete')._renderItem = function (ul, item) {
        return $('<li>').data('ui-autocomplete-item', item)
            .append('<a><strong>' + esc(item.clave) + '</strong> · existencia ' + miles(item.existencia)
                + '<span class="sialss-rv__sug-desc">' + esc(item.descripcion) + '</span></a>')
            .appendTo(ul);
    };

    $('#tp-clave').on('keydown', function (e) {
        if (e.which === 13 && !$('.ui-autocomplete:visible').length) {
            e.preventDefault();
            agregarClave($(this).val());
        }
    });
    $('#tp-agregar-clave').on('click', function () { agregarClave($('#tp-clave').val()); });
    $('#tp-claves').on('click', 'button[data-quitar]', function () {
        claves.splice(Number($(this).data('quitar')), 1);
        guardar();
        pintarClaves();
        cargarLotes();
    });

    /* ------------------------------------------------------------------ lotes */

    function cargarLotes() {
        var cuerpo = $('#tp-lotes-cuerpo');
        if (!claves.length) {
            lotes = [];
            cuerpo.html('<tr><td colspan="11" class="sialss-rv__vacio">Agregue una clave para ver sus lotes.</td></tr>');
            return;
        }
        cuerpo.html('<tr><td colspan="11" class="sialss-rv__vacio">Buscando lotes…</td></tr>');
        $.getJSON(URL, {accion: 'lotes', claves: claves.join(',')}).done(function (d) {
            lotes = d.lotes || [];
            pintarLotes();
        }).fail(function (xhr) {
            cuerpo.html('<tr><td colspan="11" class="sialss-rv__vacio">' + esc(error(xhr, 'No se pudieron consultar los lotes.')) + '</td></tr>');
        });
    }

    function enLista(idLote) {
        var n = 0;
        $.each(lista, function (i, m) { if (m.id === idLote) { n += m.cantidad; } });
        return n;
    }

    function opcionesProyecto(actual) {
        var html = '<option value="">Elija…</option>';
        $.each(proyectos, function (i, p) {
            if (p.id !== actual) {
                html += '<option value="' + p.id + '">' + esc(p.id + ' · ' + p.nombre) + '</option>';
            }
        });
        return html;
    }

    function pintarLotes() {
        var cuerpo = $('#tp-lotes-cuerpo').empty();
        if (!lotes.length) {
            cuerpo.html('<tr><td colspan="11" class="sialss-rv__vacio">No hay lotes con existencia para las claves elegidas.</td></tr>');
            return;
        }
        $.each(lotes, function (i, l) {
            var ya = enLista(l.id);
            var libre = l.disponible - ya;
            var bloqueado = !!l.noMovible || libre <= 0;
            var motivo = l.noMovible ? l.noMovible : (libre <= 0 ? 'todo lo disponible ya está en la lista' : '');
            var tr = $('<tr>').attr('data-id', l.id).toggleClass('sialss-rv__bloqueado', bloqueado);
            tr.append('<td>' + esc(l.desProyecto) + '</td>');
            tr.append('<td><strong>' + esc(l.clave) + '</strong></td>');
            tr.append('<td>' + esc(l.lote) + '</td>');
            tr.append('<td>' + esc(l.caducidad) + '</td>');
            tr.append('<td>' + esc(l.folio) + '</td>');
            tr.append('<td>' + esc(l.desUbicacion) + '</td>');
            tr.append('<td class="sialss-rv__num">' + miles(l.disponible)
                + (l.apartado > 0 ? '<span class="sialss-rv__motivo">' + miles(l.apartado) + ' apartadas</span>' : '')
                + (ya > 0 ? '<span class="sialss-rv__en-lista">' + miles(ya) + ' en la lista</span>' : '') + '</td>');
            var dis = bloqueado ? ' disabled' : '';
            tr.append('<td><input class="form-control tp-cantidad" type="number" inputmode="numeric" min="1" step="1" max="'
                + Math.max(libre, 0) + '" aria-label="Cantidad a transferir del lote ' + esc(l.lote) + '"' + dis + '></td>');
            tr.append('<td><select class="form-control tp-proyecto" aria-label="Proyecto nuevo del lote ' + esc(l.lote) + '"' + dis + '>'
                + opcionesProyecto(l.proyecto) + '</select></td>');
            tr.append('<td><input class="form-control sialss-rv__destino tp-destino" autocomplete="off" maxlength="40" value="'
                + esc(l.ubicacion) + '" aria-label="Ubicación donde queda el lote ' + esc(l.lote) + ' (la misma o una nueva)"' + dis + '></td>');
            tr.append('<td><button class="btn btn-success btn-sm tp-agregar" type="button"' + dis + '>Agregar</button>'
                + (motivo ? '<span class="sialss-rv__motivo">' + esc(motivo) + '</span>' : '') + '</td>');
            cuerpo.append(tr);
        });
        cuerpo.find('.tp-destino:enabled').each(function () { autocompletarUbicacion($(this)); });
        filtrar();
    }

    function autocompletarUbicacion(input) {
        input.autocomplete({
            minLength: 2,
            delay: 250,
            source: function (req, responder) {
                $.getJSON(URL, {accion: 'ubicaciones', texto: req.term})
                    .done(function (d) { responder($.isArray(d) ? d : []); })
                    .fail(function () { responder([]); });
            },
            select: function (e, ui) {
                input.val(ui.item.ubicacion);
                return false;
            }
        }).data('ui-autocomplete')._renderItem = function (ul, item) {
            return $('<li>').data('ui-autocomplete-item', item)
                .append('<a><strong>' + esc(item.ubicacion) + '</strong>'
                    + '<span class="sialss-rv__sug-desc">CB ' + esc(item.cb) + (item.descripcion !== item.ubicacion ? ' · ' + esc(item.descripcion) : '') + '</span></a>')
                .appendTo(ul);
        };
    }

    $('#tp-lotes-cuerpo').on('click', '.tp-agregar', function () {
        var tr = $(this).closest('tr');
        var id = Number(tr.data('id'));
        var l = $.grep(lotes, function (x) { return x.id === id; })[0];
        if (!l) { return; }
        var inCant = tr.find('.tp-cantidad');
        var inProy = tr.find('.tp-proyecto');
        var inDest = tr.find('.tp-destino');
        var cantidad = $.trim(inCant.val());
        var libre = l.disponible - enLista(id);
        if (!/^\d+$/.test(cantidad) || Number(cantidad) <= 0) {
            aviso('Escriba la cantidad a transferir (piezas enteras mayores a 0).', '', inCant);
            return;
        }
        cantidad = Number(cantidad);
        if (cantidad > libre) {
            aviso('La cantidad no puede ser mayor a lo disponible.', 'Disponible: ' + miles(libre)
                + (libre < l.disponible ? ' (ya hay ' + miles(l.disponible - libre) + ' de este lote en la lista)' : '') + '.', inCant);
            return;
        }
        var proyecto = Number(inProy.val());
        if (!proyecto) {
            aviso('Elija el proyecto nuevo.', '', inProy);
            return;
        }
        var nombreProyecto = inProy.find('option:selected').text();
        var destino = $.trim(inDest.val()).toUpperCase();
        if (!destino || destino === String(l.ubicacion).toUpperCase()) {
            agregarMovimiento(l, cantidad, proyecto, nombreProyecto, '', l.ubicacion);
            return;
        }
        var boton = $(this).prop('disabled', true);
        $.getJSON(URL, {accion: 'ubicacion', texto: destino}).done(function (u) {
            var misma = String(u.ubicacion).toUpperCase() === String(l.ubicacion).toUpperCase();
            agregarMovimiento(l, cantidad, proyecto, nombreProyecto, misma ? '' : u.ubicacion, u.ubicacion);
        }).fail(function (xhr) {
            aviso(error(xhr, 'No se pudo revisar la ubicación.'), '', inDest);
        }).always(function () { boton.prop('disabled', false); });
    });

    function agregarMovimiento(l, cantidad, proyecto, nombreProyecto, destino, ubicacion) {
        var junto = $.grep(lista, function (m) {
            return m.id === l.id && m.proyecto === proyecto && m.destino === destino;
        })[0];
        if (junto) {
            junto.cantidad += cantidad;
        } else {
            lista.push({id: l.id, cantidad: cantidad, proyecto: proyecto, nombreProyecto: nombreProyecto, destino: destino,
                ubicacion: ubicacion, origen: l.ubicacion, desProyecto: l.desProyecto, clave: l.clave, lote: l.lote,
                caducidad: l.caducidad});
        }
        guardar();
        pintarLista();
        pintarLotes();
        $('#tp-estado').empty();
    }

    function filtrar() {
        var t = $.trim($('#tp-filtro').val()).toUpperCase();
        $('#tp-lotes-cuerpo tr[data-id]').each(function () {
            $(this).toggle(!t || $(this).text().toUpperCase().indexOf(t) >= 0);
        });
    }
    $('#tp-filtro').on('input', filtrar);

    /* ------------------------------------------------------------------ lista */

    function piezas() {
        var n = 0;
        $.each(lista, function (i, m) { n += m.cantidad; });
        return n;
    }

    function pintarLista(conError) {
        var cuerpo = $('#tp-lista-cuerpo').empty();
        if (!lista.length) {
            cuerpo.html('<tr><td colspan="9" class="sialss-rv__vacio">Todavía no hay transferencias. Capture cantidad y proyecto nuevo de un lote y pulse "Agregar".</td></tr>');
        }
        $.each(lista, function (i, m) {
            var tr = $('<tr>').toggleClass('sialss-rv__fila-error', !!(conError && conError[i + 1]));
            tr.append('<td>' + (i + 1) + '</td><td><strong>' + esc(m.clave) + '</strong></td><td>' + esc(m.lote) + '</td><td>'
                + esc(m.caducidad) + '</td><td>' + esc(m.desProyecto) + '</td><td><strong>' + esc(m.nombreProyecto) + '</strong></td><td>'
                + (m.destino ? esc(m.origen) + ' → <strong>' + esc(m.destino) + '</strong>' : esc(m.origen) + ' <span class="sialss-tp__nota">(la misma)</span>')
                + '</td><td class="sialss-rv__num">' + miles(m.cantidad) + '</td>'
                + '<td><button class="btn btn-default btn-sm" type="button" data-quitar-mov="' + i + '" aria-label="Quitar la transferencia '
                + (i + 1) + '">Quitar</button></td>');
            cuerpo.append(tr);
        });
        var n = piezas();
        $('#tp-total').text(lista.length ? miles(lista.length) + (lista.length === 1 ? ' transferencia, ' : ' transferencias, ')
            + miles(n) + (n === 1 ? ' pieza' : ' piezas') : '');
        $('#tp-confirmar, #tp-vaciar').prop('disabled', !lista.length);
    }

    $('#tp-lista-cuerpo').on('click', 'button[data-quitar-mov]', function () {
        lista.splice(Number($(this).data('quitar-mov')), 1);
        guardar();
        pintarLista();
        pintarLotes();
        $('#tp-estado').empty();
    });

    $('#tp-vaciar').on('click', function () {
        swal({title: '¿Vaciar la lista de transferencias?', text: 'No se transfiere nada.', type: 'warning', showCancelButton: true,
            cancelButtonText: 'Cancelar', confirmButtonText: 'Vaciar'}, function () {
            lista = [];
            guardar();
            pintarLista();
            pintarLotes();
            $('#tp-estado').empty();
        });
    });

    function mostrarErrores(titulo, errores) {
        var porNumero = {};
        var html = '<div class="sialss-rv__estado sialss-rv__estado--error"><strong>' + esc(titulo) + '</strong>';
        if (errores && errores.length) {
            html += '<ul class="sialss-captura__errores">';
            $.each(errores, function (i, e) {
                var m = /^Movimiento (\d+):/.exec(e);
                if (m) { porNumero[Number(m[1])] = true; }
                html += '<li>' + esc(e) + '</li>';
            });
            html += '</ul>';
        }
        $('#tp-estado').html(html + '</div>');
        pintarLista(porNumero);
        var reducir = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
        $('html, body').animate({scrollTop: $('#tp-estado').offset().top - 80}, reducir ? 0 : 200);
    }

    /* ------------------------------------------------------------------ autorizar: motivo y contraseña */

    var foco = null;

    function abrirModal() {
        var n = piezas();
        foco = document.activeElement;
        $('#tp-modal-resumen').text(lista.length + (lista.length === 1 ? ' transferencia' : ' transferencias') + ', '
            + miles(n) + (n === 1 ? ' pieza' : ' piezas') + '. Cada lote recibe un folio de lote nuevo en el proyecto nuevo. '
            + 'No podrá deshacer este paso.');
        $('#tp-modal-error').text('');
        $('#tp-contrasena').val('');
        $('#tp-modal').prop('hidden', false);
        $('#tp-motivo').focus();
    }

    function cerrarModal() {
        $('#tp-modal').prop('hidden', true);
        $('#tp-contrasena').val('');
        if (foco) { foco.focus(); }
    }

    $('#tp-confirmar').on('click', function () {
        if (lista.length) { abrirModal(); }
    });
    $('#tp-modal-x, #tp-modal-cancelar').on('click', cerrarModal);
    $('#tp-modal').on('click', function (e) { if (e.target === this) { cerrarModal(); } });
    $(document).on('keydown', function (e) {
        if (e.key === 'Escape' && !$('#tp-modal').prop('hidden')) { cerrarModal(); }
    });

    $('#tp-autorizar').on('submit', function (e) {
        e.preventDefault();
        var motivo = $.trim($('#tp-motivo').val()).replace(/\s+/g, ' ');
        var contrasena = $('#tp-contrasena').val();
        if (motivo.length < MOTIVO_MINIMO || motivo.length > MOTIVO_MAXIMO) {
            $('#tp-modal-error').text('Escriba el motivo (de ' + MOTIVO_MINIMO + ' a ' + MOTIVO_MAXIMO + ' letras).');
            $('#tp-motivo').focus();
            return;
        }
        if (!contrasena) {
            $('#tp-modal-error').text('Escriba su contraseña.');
            $('#tp-contrasena').focus();
            return;
        }
        enviar(motivo, contrasena);
    });

    function enviar(motivo, contrasena) {
        cargando(true);
        $('#tp-modal-confirmar').prop('disabled', true);
        var movimientos = $.map(lista, function (m) {
            return {id: m.id, cantidad: m.cantidad, proyecto: m.proyecto, destino: m.destino, motivo: motivo};
        });
        $.ajax({url: URL, type: 'POST', dataType: 'json',
            data: {accion: 'confirmar', token: TOKEN, movimientos: JSON.stringify(movimientos), contrasena: contrasena}})
            .done(function (d) {
                lista = [];
                guardar();
                $('#tp-motivo').val('');
                cerrarModal();
                pintarLista();
                $('#tp-estado').html('<div class="sialss-rv__estado">' + esc(d.mensaje) + '</div>');
                cargarLotes();
                setTimeout(function () { swal('Transferencia guardada', d.mensaje, 'success'); }, 100);
            })
            .fail(function (xhr) {
                var r = xhr.responseJSON || {};
                if (!r.error && xhr.responseText) { try { r = JSON.parse(xhr.responseText); } catch (e) { r = {}; } }
                if (r.pideContrasena) {
                    $('#tp-modal-error').text(r.error);
                    $('#tp-contrasena').val('').focus();
                    return;
                }
                cerrarModal();
                mostrarErrores(r.error || 'No se pudo guardar. Intente de nuevo.', r.errores);
            })
            .always(function () {
                cargando(false);
                $('#tp-modal-confirmar').prop('disabled', false);
            });
    }

    /* ------------------------------------------------------------------ inicio */

    pintarClaves();
    pintarLista();
    $.getJSON(URL, {accion: 'proyectos'}).done(function (d) {
        proyectos = $.isArray(d) ? d : [];
        cargarLotes();
    }).fail(function (xhr) {
        $('#tp-lotes-cuerpo').html('<tr><td colspan="11" class="sialss-rv__vacio">' + esc(error(xhr, 'No se pudieron consultar los proyectos.')) + '</td></tr>');
    });
}(jQuery));
