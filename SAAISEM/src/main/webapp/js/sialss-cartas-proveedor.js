/* Cartas del proveedor de las entradas (jspf/cartasProveedor.jspf, servlet /CartasProveedor): guarda la carta de vicios
   ocultos o la carta canje con su PDF y lista las de la remisión. Toma OC, remisión, proveedor, clave y lote de los
   campos de la página (sus id vienen en data-* del contenedor). */
(function () {
  'use strict';
  var script = document.currentScript;
  var ctx = script.getAttribute('data-ctx') || '';
  var token = script.getAttribute('data-token') || '';
  var caja = document.getElementById('cartasProveedor');
  if (!caja) { return; }
  function $(id) { return id ? document.getElementById(id) : null; }
  function valor(clave) { var c = $(caja.getAttribute('data-' + clave)); return c ? String(c.value || '').trim() : ''; }

  function ingreso() {
    return { orden: valor('orden'), remision: valor('remision'), proveedor: valor('proveedor') };
  }

  function estado(texto, tipo) {
    var e = $('cartas-estado');
    e.textContent = texto || '';
    e.className = 'sialss-cartas__estado' + (tipo ? ' sialss-cartas__estado--' + tipo : '');
  }

  function celda(t) { var td = document.createElement('td'); td.textContent = t == null ? '' : t; return td; }

  function listar() {
    var d = ingreso();
    $('cartas-ingreso').textContent = d.orden && d.remision ? 'Orden ' + d.orden + ' · remisión ' + d.remision : '';
    var tb = $('cartas-lista');
    if (!d.orden || !d.remision || !d.proveedor) {
      tb.innerHTML = '<tr><td colspan="8" class="text-muted">Capture la orden de compra, la remisión y el proveedor para ver sus cartas.</td></tr>';
      return;
    }
    var q = new URLSearchParams({ accion: 'listar', orden: d.orden, remision: d.remision, proveedor: d.proveedor });
    fetch(ctx + '/CartasProveedor?' + q.toString(), { credentials: 'same-origin' })
      .then(function (r) { return r.json().then(function (j) { if (!r.ok) { throw new Error(j.error || 'Error ' + r.status); } return j; }); })
      .then(function (j) {
        tb.textContent = '';
        if (!j.cartas.length) {
          tb.innerHTML = '<tr><td colspan="8" class="text-muted">Esta remisión no tiene cartas registradas.</td></tr>';
          return;
        }
        j.cartas.forEach(function (c) {
          var tr = document.createElement('tr');
          tr.appendChild(celda({ CANJE: 'Carta canje', VICIOS_OCULTOS: 'Vicios ocultos', REMISION: 'Remisión (PDF)', FACTURA: 'Factura (PDF)' }[c.tipo] || c.tipo));
          tr.appendChild(celda(c.folio));
          tr.appendChild(celda(c.tipo === 'CANJE' ? c.clave + (c.lote ? ' / ' + c.lote : '') + (c.caducidad ? ' (cad. ' + c.caducidad + ')' : '') : ''));
          tr.appendChild(celda(c.tipo === 'CANJE' ? (c.plazoDias ? c.plazoDias + ' días hábiles' : '') + (c.sinCosto ? ' · sin costo' : '')
            : (c.vigencia ? 'hasta ' + c.vigencia : '')));
          tr.appendChild(celda(c.firmante));
          var tdA = document.createElement('td');
          if (c.conArchivo) {
            var a = document.createElement('a');
            a.href = ctx + '/CartasProveedor?accion=descargar&id=' + c.id;
            a.target = '_blank'; a.rel = 'noopener';
            a.textContent = 'Ver PDF';
            a.title = c.archivo;
            tdA.appendChild(a);
          } else { tdA.textContent = 'Sin archivo'; }
          tr.appendChild(tdA);
          tr.appendChild(celda(c.usuario + ' · ' + c.alta));
          var tdB = document.createElement('td');
          var b = document.createElement('button');
          b.type = 'button'; b.className = 'btn btn-default btn-sm'; b.textContent = 'Eliminar';
          b.addEventListener('click', function () { eliminar(c.id); });
          tdB.appendChild(b); tr.appendChild(tdB);
          tb.appendChild(tr);
        });
      })
      .catch(function (e) { estado(e.message, 'error'); });
  }

  function enviar(fd) {
    fd.append('token', token);
    return fetch(ctx + '/CartasProveedor', { method: 'POST', credentials: 'same-origin', body: fd })
      .then(function (r) { return r.json().catch(function () { return {}; }).then(function (j) { if (!r.ok) { throw new Error(j.error || 'Error ' + r.status); } return j; }); });
  }

  function guardar(tipo) {
    var d = ingreso();
    if (!d.orden || !d.remision || !d.proveedor) { estado('Primero capture la orden de compra, la remisión y el proveedor de la entrada.', 'error'); return; }
    var p = tipo === 'CANJE' ? 'ccc-' : 'cvo-';
    var fd = new FormData();
    fd.append('accion', 'guardar');
    fd.append('tipo', tipo);
    Object.keys(d).forEach(function (k) { fd.append(k, d[k]); });
    ['folio', 'emision', 'firmante', 'observaciones'].forEach(function (k) { fd.append(k, ($(p + k) || {}).value || ''); });
    if (tipo === 'CANJE') {
      fd.append('clave', $('ccc-clave').value); fd.append('lote', $('ccc-lote').value);
      fd.append('caducidad', $('ccc-caducidad').value); fd.append('plazoDias', $('ccc-plazo').value);
      fd.append('sinCosto', $('ccc-sincosto').checked ? '1' : '0');
    } else {
      fd.append('vigencia', $('cvo-vigencia').value);
    }
    var archivo = $(p + 'archivo');
    if (archivo.files.length) {
      var f = archivo.files[0];
      if (f.size > 10 * 1024 * 1024) { estado('El PDF pesa más de 10 MB.', 'error'); return; }
      fd.append('archivo', f, f.name);
    }
    estado('Guardando…');
    enviar(fd).then(function (j) {
      estado(j.mensaje, 'ok');
      caja.querySelectorAll('[id^="' + p + '"]').forEach(function (c) {
        if (c.type === 'checkbox') { c.checked = true; } else if (c.id !== 'ccc-clave' && c.id !== 'ccc-lote' && c.id !== 'ccc-caducidad') { c.value = ''; }
      });
      listar();
    }).catch(function (e) { estado(e.message, 'error'); });
  }

  function eliminar(id) {
    if (!window.confirm('¿Eliminar esta carta del registro? El PDF se conserva en el servidor.')) { return; }
    var fd = new FormData();
    fd.append('accion', 'eliminar'); fd.append('id', id);
    enviar(fd).then(function () { estado('Carta eliminada.', 'ok'); listar(); }).catch(function (e) { estado(e.message, 'error'); });
  }

  /* Clave, lote y caducidad de la carta canje: se toman del insumo que se está capturando (se pueden cambiar). */
  function llenarCanje() {
    var clave = valor('clave'), lote = valor('lote'), cad = valor('caducidad');
    if (clave && !$('ccc-clave').value) { $('ccc-clave').value = clave; }
    if (lote && !$('ccc-lote').value) { $('ccc-lote').value = lote; }
    if (/^\d{4}-\d{2}-\d{2}$/.test(cad) && !$('ccc-caducidad').value) { $('ccc-caducidad').value = cad; }
  }

  caja.querySelectorAll('[data-cartas-guardar]').forEach(function (b) {
    b.addEventListener('click', function () { guardar(b.getAttribute('data-cartas-guardar')); });
  });
  // Al abrir la pestaña (o si cambian OC, remisión o proveedor) se actualiza la lista y los datos del insumo.
  if (window.jQuery) { jQuery(document).on('shown.bs.tab', function () { listar(); llenarCanje(); }); }
  ['orden', 'remision', 'proveedor'].forEach(function (k) {
    var c = $(caja.getAttribute('data-' + k));
    if (c) { c.addEventListener('change', listar); }
  });
  listar();
  llenarCanje();
})();
