/*
 * Document   : inventarioRevision.js
 * Created on : 08/12/2026
 * Author     : sistemas_cedis
 * Updated on : 08/12/2026
 *
 * Revisión y Ajuste de Inventario (InventarioRevision.jsp): indicadores, ubicaciones (reconteo), comparativo por
 * lote, Excel, acta y ajuste con motivo y contraseña (permiso INV_AUTORIZA_AJUSTE).
 */
(function () {
  'use strict';
  var I = window.SialssInv;
  var $ = I.$;
  var esc = I.esc;
  var datos = null;

  function id() { return $('if-inventario').value; }

  function cargarLista() {
    return I.llenarInventarios($('if-inventario'), $('if-todos').checked ? '' : 'ABIERTO',
      $('if-todos').checked ? 'Elija un inventario' : 'Elija un inventario abierto');
  }

  function kpi(titulo, valor, nota, tipo) {
    return '<div class="sialss-if__kpi' + (tipo ? ' sialss-if__kpi--' + tipo : '') + '"><span>' + esc(titulo) + '</span><strong>'
      + esc(valor) + '</strong>' + (nota ? '<small>' + esc(nota) + '</small>' : '') + '</div>';
  }

  function cargar() {
    datos = null;
    if (!id()) {
      $('if-contenido').hidden = true;
      return Promise.resolve();
    }
    I.cargando(true);
    return I.pedir({ accion: 'detalle', id: id() }).then(function (d) {
      datos = d;
      var r = d.resumen;
      var inv = d.inventario;
      $('if-contenido').hidden = false;
      $('if-kpis').innerHTML = kpi('Estado', inv.estatus === 'ABIERTO' ? 'Abierto' : (inv.estatus === 'AJUSTADO' ? 'Ajustado' : 'Cancelado'),
        inv.documento ? 'Documento ' + inv.documento : (inv.filtro || ''))
        + kpi('Ubicaciones contadas', r.contadas + ' de ' + r.ubicaciones, r.segundoConteo ? r.segundoConteo + ' en segundo conteo' : '',
          r.contadas < r.ubicaciones ? 'aviso' : '')
        + kpi('Con movimientos', String(r.movidas), 'después de congelar', r.movidas ? 'error' : '')
        + kpi('Exactitud', r.exactitud + ' %', r.conDiferencia + ' de ' + r.contados + ' lotes con diferencia', r.exactitud < 95 ? 'aviso' : 'ok')
        + kpi('Sobrante', '+' + I.miles(r.sobrante) + ' pzas', I.dinero(r.importeSobrante))
        + kpi('Faltante', '-' + I.miles(r.faltante) + ' pzas', I.dinero(r.importeFaltante), r.faltante ? 'error' : '');
      $('if-excel').href = I.ctx + '/InventarioFisico?accion=excel&id=' + encodeURIComponent(id());
      $('if-acta').href = I.ctx + '/InventarioActa.jsp?id=' + encodeURIComponent(id());
      var puede = r.puedeAjustar && d.autorizaAjustes;
      $('if-ajustar').disabled = !puede;
      $('if-ajustar').hidden = inv.estatus !== 'ABIERTO';
      $('if-reconteo').hidden = inv.estatus !== 'ABIERTO';
      $('if-porque').textContent = inv.estatus !== 'ABIERTO' ? '' : (!r.puedeAjustar ? r.porQueNo
        : (!d.autorizaAjustes ? 'Todo listo. Para ajustar se necesita el permiso INV_AUTORIZA_AJUSTE.' : 'Todo contado y sin movimientos: ya se puede ajustar.'));
      pintarUbicaciones();
      pintarRenglones();
      I.estado('if-estado', '');
    }).catch(function (e) {
      $('if-contenido').hidden = true;
      I.estado('if-estado', e.message, 'error');
    }).then(function () { I.cargando(false); });
  }

  function pintarUbicaciones() {
    var solo = $('if-solo-ubi').checked;
    var lista = datos.ubicaciones.filter(function (u) { return !solo || u.estatus !== 'CONTADA' || u.movida; });
    var tb = $('if-ubicaciones');
    if (!lista.length) {
      I.vacio(tb, 7, solo ? 'Todas las ubicaciones están contadas y sin movimientos.' : 'El inventario no tiene ubicaciones.');
      return;
    }
    tb.innerHTML = lista.map(function (u) {
      var est = u.estatus === 'CONTADA' ? I.marca('Contada', 'si') : (u.ronda === 2 ? I.marca('Segundo conteo', 'bloq') : I.marca('Pendiente', 'no'));
      var mov = u.movida ? I.marca((u.lotesMovidos ? u.lotesMovidos + (u.lotesMovidos === 1 ? ' lote cambió' : ' lotes cambiaron') : '') + (u.lotesMovidos && u.lotesNuevos ? ' · ' : '')
        + (u.lotesNuevos ? u.lotesNuevos + (u.lotesNuevos === 1 ? ' lote nuevo' : ' lotes nuevos') : ''), 'bloq') : '';
      return '<tr' + (u.movida ? ' class="sialss-if__fila-error"' : '') + '><td><input type="checkbox" data-ubi="' + esc(u.ubicacion)
        + '" aria-label="Reconteo de ' + esc(u.descripcion) + '"' + (u.movida ? ' checked' : '') + '></td><td>' + esc(u.descripcion)
        + '</td><td>' + est + '</td><td>' + esc(u.contador || 'Cualquiera') + '</td><td>' + esc(u.primerConteo)
        + (u.fecha ? '<span class="sialss-if__nota">' + esc(u.fecha) + '</span>' : '') + '</td><td class="sialss-if__num">' + u.lotes
        + '</td><td>' + mov + '</td></tr>';
    }).join('');
  }

  function num(v) { return v === null || v === undefined ? '' : I.miles(v); }

  function pintarRenglones() {
    var solo = $('if-solo-dif').checked;
    var q = $('if-buscar').value.trim().toLowerCase();
    var lista = datos.renglones.filter(function (x) {
      if (solo && !(x.diferencia || x.movido)) { return false; }
      return !q || (x.ubicacion + ' ' + x.desUbicacion + ' ' + x.clave + ' ' + x.lote + ' ' + x.folio + ' ' + x.descripcion).toLowerCase().indexOf(q) >= 0;
    });
    var tb = $('if-renglones');
    $('if-cuenta-renglones').textContent = lista.length + ' de ' + datos.renglones.length + ' lotes';
    if (!lista.length) {
      I.vacio(tb, 12, solo ? 'No hay lotes con diferencia.' : 'No hay lotes que coincidan.');
      return;
    }
    tb.innerHTML = lista.slice(0, 3000).map(function (x) {
      var dif = x.diferencia;
      var nota = [];
      if (x.encontrado) { nota.push('Sin registro en la ubicación'); }
      if (x.movido) { nota.push('Existencia actual ' + x.actual + ' (cambió)'); }
      if (x.ajuste !== undefined && x.ajuste !== null && x.ajuste !== 0) { nota.push('Ajustado ' + (x.ajuste > 0 ? '+' : '') + x.ajuste); }
      return '<tr' + (x.movido ? ' class="sialss-if__fila-error"' : '') + '><td>' + esc(x.desUbicacion) + '</td><td>' + esc(x.clave)
        + '<span class="sialss-if__nota">' + esc(x.descripcion) + '</span></td><td>' + esc(x.lote) + '</td><td>' + esc(x.caducidad)
        + '</td><td>' + x.folio + '</td><td class="sialss-if__num">' + num(x.sistema) + '</td><td class="sialss-if__num">' + num(x.conteo1)
        + (x.contador1 ? '<span class="sialss-if__nota">' + esc(x.contador1) + '</span>' : '') + '</td><td class="sialss-if__num">' + num(x.conteo2)
        + (x.contador2 ? '<span class="sialss-if__nota">' + esc(x.contador2) + '</span>' : '') + '</td><td class="sialss-if__num">' + num(x.final)
        + '</td><td class="sialss-if__num ' + (dif > 0 ? 'sialss-if__mas' : (dif < 0 ? 'sialss-if__menos' : '')) + '">'
        + (dif === null || dif === undefined ? '' : (dif > 0 ? '+' : '') + I.miles(dif)) + '</td><td class="sialss-if__num">'
        + (dif ? I.dinero(x.importe) : '') + '</td><td>' + esc(nota.join(' · ')) + '</td></tr>';
    }).join('');
  }

  function reconteo() {
    var ubis = Array.prototype.map.call(document.querySelectorAll('#if-ubicaciones input[data-ubi]:checked'), function (x) {
      return x.getAttribute('data-ubi');
    });
    if (!ubis.length) {
      I.estado('if-estado', 'Marque las ubicaciones que se van a volver a contar.', 'aviso');
      return;
    }
    if (!window.confirm('¿Volver a contar ' + ubis.length + ' ubicaciones? Se borran sus conteos y se congela la existencia de este momento.')) {
      return;
    }
    I.cargando(true);
    I.pedir({ accion: 'reconteo', id: id(), ubicaciones: JSON.stringify(ubis) }, 'POST').then(function (r) {
      return cargar().then(function () { I.estado('if-estado', r.mensaje, 'ok'); });
    }).catch(function (e) {
      I.estado('if-estado', e.message, 'error');
    }).then(function () { I.cargando(false); });
  }

  function abrirAjuste() {
    var r = datos.resumen;
    $('if-ajuste-resumen').textContent = 'Inventario ' + id() + ': entrada de ' + I.miles(r.sobrante) + ' piezas (' + I.dinero(r.importeSobrante)
      + ') y salida de ' + I.miles(r.faltante) + ' piezas (' + I.dinero(r.importeFaltante) + '). ' + r.conDiferencia
      + ' lotes con diferencia. El inventario queda cerrado.';
    $('if-ajuste-error').textContent = '';
    $('if-contrasena').value = '';
    I.abrirModal('if-modal-ajuste');
  }

  function ajustar(ev) {
    ev.preventDefault();
    I.cargando(true);
    I.pedir({ accion: 'ajustar', id: id(), motivo: $('if-motivo').value, contrasena: $('if-contrasena').value }, 'POST').then(function (r) {
      I.cerrarModal('if-modal-ajuste');
      $('if-motivo').value = '';
      $('if-todos').checked = true;
      return cargarLista().then(function () {
        return cargar();
      }).then(function () {
        I.estado('if-estado', r.mensaje, 'ok');
      });
    }).catch(function (e) {
      $('if-ajuste-error').textContent = e.message;
      $('if-contrasena').value = '';
      if (e.datos && e.datos.caducada) {
        setTimeout(function () { window.location.reload(); }, 2500);
      }
    }).then(function () { I.cargando(false); });
  }

  $('if-inventario').addEventListener('change', cargar);
  $('if-todos').addEventListener('change', function () { cargarLista().then(cargar); });
  $('if-solo-ubi').addEventListener('change', function () { if (datos) { pintarUbicaciones(); } });
  $('if-solo-dif').addEventListener('change', function () { if (datos) { pintarRenglones(); } });
  $('if-buscar').addEventListener('input', function () { if (datos) { pintarRenglones(); } });
  $('if-marcar-todas').addEventListener('change', function () {
    var v = this.checked;
    document.querySelectorAll('#if-ubicaciones input[data-ubi]').forEach(function (x) { x.checked = v; });
  });
  $('if-reconteo').addEventListener('click', reconteo);
  $('if-ajustar').addEventListener('click', abrirAjuste);
  $('if-form-ajuste').addEventListener('submit', ajustar);
  I.prepararModal('if-modal-ajuste');

  var inicial = $('if-pagina').getAttribute('data-inventario');
  if (inicial) { $('if-todos').checked = true; }
  cargarLista().then(function () {
    if (inicial) {
      $('if-inventario').value = inicial;
      cargar();
    }
  }).catch(function (e) { I.estado('if-estado', e.message, 'error'); });
})();
