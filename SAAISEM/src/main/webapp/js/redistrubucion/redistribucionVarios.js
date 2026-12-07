/*
 * Redistribución HH › Por clave de insumo (hh/leerInsRedistClave.jsp).
 * Varias claves (autocompletar) → lotes → cantidad y ubicación nueva → lista "Movimientos por confirmar" → confirmar
 * todo junto en /RedistribucionVarios. La lista y las claves se guardan en sessionStorage para no perderlas al recargar.
 * El servidor vuelve a revisar todo (misma ubicación, proyecto, disponible, reglas de origen y destino).
 * A merma, destrucción, cuarentena o resguardo se pide un motivo al agregar (queda en la observación del kardex) y la
 * contraseña del usuario al confirmar.
 */
(function ($) {
    'use strict';

    var pagina = $('#rv-pagina');
    var URL = pagina.data('url');
    var TOKEN = String(pagina.data('token'));
    var GUARDA_LISTA = 'sialss.redistribucion.lista';
    var GUARDA_CLAVES = 'sialss.redistribucion.claves';

    var claves = leerGuardado(GUARDA_CLAVES);
    var lista = leerGuardado(GUARDA_LISTA);
    var lotes = [];
    var modoPorUbicar = false;
    var MOTIVO_MINIMO = 5;
    var MOTIVO_MAXIMO = 100;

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
        $('#rv-cargando').prop('hidden', !si);
    }

    function error(xhr, porDefecto) {
        var r = xhr && xhr.responseJSON;
        if (!r && xhr && xhr.responseText) {
            try { r = JSON.parse(xhr.responseText); } catch (e) { r = null; }
        }
        return (r && r.error) || porDefecto;
    }

    /* ------------------------------------------------------------------ claves */

    function pintarClaves() {
        var ul = $('#rv-claves').empty();
        if (modoPorUbicar) {
            ul.append('<li class="sialss-rv__clave">Por ubicar <button type="button" data-quitar-por-ubicar="1" aria-label="Quitar Por ubicar">×</button></li>');
        }
        $.each(claves, function (i, c) {
            ul.append('<li class="sialss-rv__clave">' + esc(c) + ' <button type="button" data-quitar="' + i
                + '" aria-label="Quitar la clave ' + esc(c) + '">×</button></li>');
        });
        if (!claves.length && !modoPorUbicar) {
            ul.append('<li class="sialss-rv__vacio">Todavía no hay claves elegidas.</li>');
        }
    }

    function agregarClave(texto) {
        var c = $.trim(texto || '');
        $('#rv-aviso-clave').text('');
        if (!c) {
            $('#rv-aviso-clave').text('Escriba una clave o un lote.');
            return;
        }
        if ($.inArray(c, claves) >= 0) {
            $('#rv-aviso-clave').text('La clave ' + c + ' ya está en la lista.');
            return;
        }
        if (claves.length >= 50) {
            $('#rv-aviso-clave').text('Puede elegir hasta 50 claves a la vez.');
            return;
        }
        claves.push(c);
        modoPorUbicar = false;
        $('#rv-clave').val('');
        guardar();
        pintarClaves();
        cargarLotes();
    }

    $('#rv-clave').autocomplete({
        minLength: 2,
        delay: 250,
        source: function (req, responder) {
            $.getJSON(URL, {accion: 'claves', texto: req.term})
                .done(function (d) { responder($.isArray(d) ? d : []); })
                .fail(function () { responder([]); });
        },
        focus: function (e, ui) {
            // Solo con flechas del teclado: al pasar el mouse no se cambia lo que el usuario escribió.
            if (e.originalEvent && e.originalEvent.originalEvent && /^key/.test(e.originalEvent.originalEvent.type)) {
                $('#rv-clave').val(ui.item.clave);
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

    $('#rv-clave').on('keydown', function (e) {
        if (e.which === 13 && !$('.ui-autocomplete:visible').length) {
            e.preventDefault();
            agregarClave($(this).val());
        }
    });
    $('#rv-agregar-clave').on('click', function () { agregarClave($('#rv-clave').val()); });
    $('#rv-claves').on('click', 'button[data-quitar]', function () {
        claves.splice(Number($(this).data('quitar')), 1);
        guardar();
        pintarClaves();
        cargarLotes();
    }).on('click', 'button[data-quitar-por-ubicar]', function () {
        modoPorUbicar = false;
        pintarClaves();
        cargarLotes();
    });
    $('#rv-por-ubicar').on('click', function () {
        modoPorUbicar = true;
        pintarClaves();
        cargarLotes();
    });

    /* ------------------------------------------------------------------ lotes */

    function cargarLotes() {
        var cuerpo = $('#rv-lotes-cuerpo');
        if (!modoPorUbicar && !claves.length) {
            lotes = [];
            cuerpo.html('<tr><td colspan="11" class="sialss-rv__vacio">Agregue una clave para ver sus lotes.</td></tr>');
            return;
        }
        cuerpo.html('<tr><td colspan="11" class="sialss-rv__vacio">Buscando lotes…</td></tr>');
        var datos = modoPorUbicar ? {accion: 'porUbicar'} : {accion: 'lotes', claves: claves.join(',')};
        $.getJSON(URL, datos).done(function (d) {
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

    function pintarLotes() {
        var cuerpo = $('#rv-lotes-cuerpo').empty();
        if (!lotes.length) {
            cuerpo.html('<tr><td colspan="11" class="sialss-rv__vacio">No hay lotes con existencia para '
                + (modoPorUbicar ? 'la ubicación por ubicar.' : 'las claves elegidas.') + '</td></tr>');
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
            tr.append('<td>' + esc(l.desUbicacion) + '</td>');
            tr.append('<td class="sialss-rv__num">' + miles(l.existencia) + '</td>');
            tr.append('<td class="sialss-rv__num">' + miles(l.disponible)
                + (l.apartado > 0 ? '<span class="sialss-rv__motivo">' + miles(l.apartado) + ' apartadas</span>' : '')
                + (ya > 0 ? '<span class="sialss-rv__en-lista">' + miles(ya) + ' en la lista</span>' : '') + '</td>');
            tr.append('<td>' + esc(l.origen) + '</td>');
            tr.append('<td><input class="form-control rv-cantidad" type="number" inputmode="numeric" min="1" step="1" max="'
                + Math.max(libre, 0) + '" aria-label="Cantidad a mover del lote ' + esc(l.lote) + '"' + (bloqueado ? ' disabled' : '') + '></td>');
            tr.append('<td><input class="form-control sialss-rv__destino rv-destino" autocomplete="off" maxlength="40" placeholder="Clave o CB"'
                + ' aria-label="Ubicación nueva del lote ' + esc(l.lote) + '"' + (bloqueado ? ' disabled' : '') + '></td>');
            tr.append('<td><button class="btn btn-success btn-sm rv-agregar" type="button"' + (bloqueado ? ' disabled' : '') + '>Agregar</button>'
                + (motivo ? '<span class="sialss-rv__motivo">' + esc(motivo) + '</span>' : '') + '</td>');
            cuerpo.append(tr);
        });
        cuerpo.find('.rv-destino:enabled').each(function () { autocompletarUbicacion($(this)); });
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

    function aviso(titulo, texto, foco) {
        swal({title: titulo, text: texto || '', type: 'error'}, function () {
            if (foco) { setTimeout(function () { foco.focus(); }, 50); }
        });
    }

    $('#rv-lotes-cuerpo').on('click', '.rv-agregar', function () {
        var tr = $(this).closest('tr');
        var id = Number(tr.data('id'));
        var l = $.grep(lotes, function (x) { return x.id === id; })[0];
        if (!l) { return; }
        var inCant = tr.find('.rv-cantidad');
        var inDest = tr.find('.rv-destino');
        var cantidad = $.trim(inCant.val());
        var destino = $.trim(inDest.val()).toUpperCase();
        var libre = l.disponible - enLista(id);
        if (!/^\d+$/.test(cantidad) || Number(cantidad) <= 0) {
            aviso('Escriba la cantidad a mover (piezas enteras mayores a 0).', '', inCant);
            return;
        }
        cantidad = Number(cantidad);
        if (cantidad > libre) {
            aviso('La cantidad a mover no puede ser mayor a lo disponible.', 'Disponible: ' + miles(libre)
                + (libre < l.disponible ? ' (ya hay ' + miles(l.disponible - libre) + ' de este lote en la lista)' : '') + '.', inCant);
            return;
        }
        if (!destino) {
            aviso('Escriba o lea la ubicación nueva.', '', inDest);
            return;
        }
        if (destino === String(l.ubicacion).toUpperCase() || destino === String(l.desUbicacion).toUpperCase()
            || destino === String(l.cbUbicacion)) {
            aviso('La ubicación nueva no puede ser la misma de la que sale.', 'El lote está en ' + l.ubicacion + '.', inDest);
            return;
        }
        var boton = $(this).prop('disabled', true);
        $.getJSON(URL, {accion: 'ubicacion', texto: destino}).done(function (u) {
            if (String(u.ubicacion).toUpperCase() === String(l.ubicacion).toUpperCase()) {
                aviso('La ubicación nueva no puede ser la misma de la que sale.', 'El lote está en ' + l.ubicacion + '.', inDest);
                return;
            }
            if (!u.pideMotivo) {
                agregarMovimiento(l, cantidad, u.ubicacion, '');
                return;
            }
            pedirMotivo(u, function (motivo) { agregarMovimiento(l, cantidad, u.ubicacion, motivo); });
        }).fail(function (xhr) {
            aviso(error(xhr, 'No se pudo revisar la ubicación nueva.'), '', inDest);
        }).always(function () { boton.prop('disabled', false); });
    });

    /** Merma, destrucción, cuarentena o resguardo: el motivo queda en la observación del kardex. */
    function pedirMotivo(u, listo) {
        swal({
            title: 'Motivo del movimiento a ' + u.ubicacion,
            text: (u.descripcion && u.descripcion !== u.ubicacion ? u.descripcion + ': ' : '')
                + 'es una ubicación de merma, destrucción, cuarentena o resguardo. Escriba el motivo; se guarda en la '
                + 'observación del kardex y al confirmar se pedirá su contraseña.',
            type: 'input', inputPlaceholder: 'Motivo (' + MOTIVO_MINIMO + ' a ' + MOTIVO_MAXIMO + ' letras)',
            showCancelButton: true, cancelButtonText: 'Cancelar', confirmButtonText: 'Agregar', closeOnConfirm: false,
            confirmButtonColor: '#0b7d74'
        }, function (texto) {
            if (texto === false) { return false; }
            var m = $.trim(String(texto)).replace(/\s+/g, ' ');
            if (m.length < MOTIVO_MINIMO) {
                swal.showInputError('Escriba el motivo (al menos ' + MOTIVO_MINIMO + ' letras).');
                return false;
            }
            if (m.length > MOTIVO_MAXIMO) {
                swal.showInputError('El motivo tiene ' + m.length + ' letras; el máximo es ' + MOTIVO_MAXIMO + '.');
                return false;
            }
            swal.close();
            listo(m);
        });
    }

    function agregarMovimiento(l, cantidad, destino, motivo) {
        var junto = $.grep(lista, function (m) {
            return m.id === l.id && m.destino === destino && (m.motivo || '') === motivo;
        })[0];
        if (junto) {
            junto.cantidad += cantidad;
        } else {
            lista.push({id: l.id, cantidad: cantidad, destino: destino, motivo: motivo, proyecto: l.desProyecto, clave: l.clave,
                lote: l.lote, caducidad: l.caducidad, origen: l.ubicacion});
        }
        guardar();
        pintarLista();
        pintarLotes();
        $('#rv-estado').empty();
    }

    function filtrar() {
        var t = $.trim($('#rv-filtro').val()).toUpperCase();
        $('#rv-lotes-cuerpo tr[data-id]').each(function () {
            $(this).toggle(!t || $(this).text().toUpperCase().indexOf(t) >= 0);
        });
    }
    $('#rv-filtro').on('input', filtrar);

    /* ------------------------------------------------------------------ lista y confirmación */

    function pintarLista(conError) {
        var cuerpo = $('#rv-lista-cuerpo').empty();
        var piezas = 0;
        if (!lista.length) {
            cuerpo.html('<tr><td colspan="9" class="sialss-rv__vacio">Todavía no hay movimientos. Capture cantidad y ubicación nueva de un lote y pulse "Agregar".</td></tr>');
        }
        $.each(lista, function (i, m) {
            piezas += m.cantidad;
            var tr = $('<tr>').toggleClass('sialss-rv__fila-error', !!(conError && conError[i + 1]));
            tr.append('<td>' + (i + 1) + '</td><td>' + esc(m.proyecto) + '</td><td><strong>' + esc(m.clave) + '</strong></td><td>'
                + esc(m.lote) + '</td><td>' + esc(m.caducidad) + '</td><td>' + esc(m.origen) + '</td><td><strong>' + esc(m.destino)
                + '</strong>' + (m.motivo ? '<span class="sialss-rv__motivo-kardex">Motivo: ' + esc(m.motivo) + '</span>' : '') + '</td><td class="sialss-rv__num">' + miles(m.cantidad) + '</td>'
                + '<td><button class="btn btn-default btn-sm" type="button" data-quitar-mov="' + i + '" aria-label="Quitar el movimiento '
                + (i + 1) + '">Quitar</button></td>');
            cuerpo.append(tr);
        });
        $('#rv-total').text(lista.length ? miles(lista.length) + (lista.length === 1 ? ' movimiento, ' : ' movimientos, ')
            + miles(piezas) + (piezas === 1 ? ' pieza' : ' piezas') : '');
        $('#rv-confirmar, #rv-vaciar').prop('disabled', !lista.length);
    }

    $('#rv-lista-cuerpo').on('click', 'button[data-quitar-mov]', function () {
        lista.splice(Number($(this).data('quitar-mov')), 1);
        guardar();
        pintarLista();
        pintarLotes();
        $('#rv-estado').empty();
    });

    $('#rv-vaciar').on('click', function () {
        swal({title: '¿Vaciar la lista de movimientos?', text: 'No se mueve nada.', type: 'warning', showCancelButton: true,
            cancelButtonText: 'Cancelar', confirmButtonText: 'Vaciar'}, function () {
            lista = [];
            guardar();
            pintarLista();
            pintarLotes();
            $('#rv-estado').empty();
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
        $('#rv-estado').html(html + '</div>');
        pintarLista(porNumero);
    }

    $('#rv-confirmar').on('click', function () {
        if (!lista.length) { return; }
        var piezas = 0;
        var conMotivo = 0;
        $.each(lista, function (i, m) { piezas += m.cantidad; if (m.motivo) { conMotivo++; } });
        var texto = miles(piezas) + (piezas === 1 ? ' pieza' : ' piezas') + ' cambian de ubicación. No podrá deshacer este paso.';
        if (conMotivo) {
            pedirContrasena(texto, conMotivo, '');
            return;
        }
        swal({
            title: '¿Confirmar ' + lista.length + (lista.length === 1 ? ' movimiento?' : ' movimientos?'),
            text: texto,
            type: 'warning', showCancelButton: true, cancelButtonText: 'Cancelar', confirmButtonText: 'Confirmar',
            confirmButtonColor: '#0b7d74'
        }, function () { enviar(''); });
    });

    /** Hay movimientos a merma, destrucción, cuarentena o resguardo: confirmar con la contraseña del usuario. */
    function pedirContrasena(texto, conMotivo, problema) {
        swal({
            title: problema || ('Confirme ' + lista.length + (lista.length === 1 ? ' movimiento' : ' movimientos') + ' con su contraseña'),
            text: texto + ' ' + conMotivo + (conMotivo === 1 ? ' va' : ' van') + ' a merma, destrucción, cuarentena o resguardo.',
            type: 'input', inputType: 'password', inputPlaceholder: 'Contraseña', showCancelButton: true,
            cancelButtonText: 'Cancelar', confirmButtonText: 'Confirmar', closeOnConfirm: false, confirmButtonColor: '#0b7d74'
        }, function (contrasena) {
            if (contrasena === false) { return false; }
            if (!contrasena) {
                swal.showInputError('Escriba su contraseña.');
                return false;
            }
            swal.close();
            enviar(contrasena, function (problemaNuevo) {
                setTimeout(function () { pedirContrasena(texto, conMotivo, problemaNuevo); }, 150);
            });
        });
    }

    function enviar(contrasena, otraVez) {
        cargando(true);
        $('#rv-confirmar').prop('disabled', true);
        var movimientos = $.map(lista, function (m) {
            return {id: m.id, cantidad: m.cantidad, destino: m.destino, motivo: m.motivo || ''};
        });
        $.ajax({url: URL, type: 'POST', dataType: 'json',
            data: {accion: 'confirmar', token: TOKEN, movimientos: JSON.stringify(movimientos), contrasena: contrasena}})
            .done(function (d) {
                lista = [];
                guardar();
                pintarLista();
                $('#rv-estado').html('<div class="sialss-rv__estado">' + esc(d.mensaje) + '</div>');
                cargarLotes();
                setTimeout(function () { swal('Redistribución guardada', d.mensaje, 'success'); }, 100);
            })
            .fail(function (xhr) {
                var r = xhr.responseJSON || {};
                if (!r.error && xhr.responseText) { try { r = JSON.parse(xhr.responseText); } catch (e) { r = {}; } }
                if (r.pideContrasena && otraVez) {
                    $('#rv-confirmar').prop('disabled', false);
                    otraVez(r.error);
                    return;
                }
                if (/escriba el motivo/.test((r.errores || []).join(' '))) {
                    // Movimiento a merma sin motivo (por ejemplo, de una lista anterior): se quita y se agrega otra vez.
                    r.error = r.error + ' Quite el movimiento y agréguelo otra vez para escribir el motivo.';
                }
                mostrarErrores(r.error || 'No se pudo guardar. Intente de nuevo.', r.errores);
                $('#rv-confirmar').prop('disabled', false);
                var reducir = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
                $('html, body').animate({scrollTop: $('#rv-estado').offset().top - 80}, reducir ? 0 : 200);
            })
            .always(function () { cargando(false); });
    }

    /* ------------------------------------------------------------------ inicio */

    var claveInicial = $.trim(String(pagina.data('clave') || ''));
    if (claveInicial && $.inArray(claveInicial, claves) < 0) {
        claves.push(claveInicial);
        guardar();
    }
    modoPorUbicar = String(pagina.data('por-ubicar')) === 'true';
    pintarClaves();
    pintarLista();
    cargarLotes();
}(jQuery));
