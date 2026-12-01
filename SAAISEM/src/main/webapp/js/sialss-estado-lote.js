/* Estado de lote (EstadoLote.jsp): busca lotes y cambia su estado al elegirlo (servlet /EstadoLote). */
(function () {
  'use strict';
  var script = document.currentScript;
  var ctx = script.getAttribute('data-ctx') || '';
  var token = script.getAttribute('data-token') || '';
  var catalogo = { medicamento: [], equipo: [] };

  function $(id) { return document.getElementById(id); }

  function estado(texto, tipo) {
    var e = $('el-estado');
    e.textContent = texto || '';
    e.className = 'sialss-mr__estado' + (tipo ? ' sialss-mr__estado--' + tipo : '');
  }

  function pedir(params, metodo) {
    var cuerpo = new URLSearchParams(params);
    var url = ctx + '/EstadoLote' + (metodo === 'POST' ? '' : '?' + cuerpo.toString());
    return fetch(url, {
      method: metodo || 'GET',
      credentials: 'same-origin',
      headers: metodo === 'POST' ? { 'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8' } : {},
      body: metodo === 'POST' ? cuerpo.toString() : undefined
    }).then(function (r) {
      return r.json().catch(function () { return {}; }).then(function (j) {
        if (!r.ok) { throw new Error(j.error || 'Error ' + r.status); }
        return j;
      });
    });
  }

  function celda(texto) {
    var td = document.createElement('td');
    td.textContent = texto == null ? '' : texto;
    return td;
  }

  function vacio(texto) {
    var tb = $('el-lotes');
    tb.textContent = '';
    var tr = document.createElement('tr');
    var td = celda(texto);
    td.colSpan = 10;
    td.className = 'sialss-mr__vacio';
    tr.appendChild(td);
    tb.appendChild(tr);
  }

  function selector(l) {
    var sel = document.createElement('select');
    sel.className = 'form-control input-sm';
    sel.setAttribute('aria-label', 'Estado del lote ' + l.lote + ' en ' + l.ubicacion);
    var lista = l.equipo ? catalogo.equipo : catalogo.medicamento;
    var esta = false;
    lista.forEach(function (x) {
      var o = document.createElement('option');
      o.value = x.id;
      o.textContent = x.nombre;
      if (String(x.id) === String(l.estatus)) { o.selected = true; esta = true; }
      sel.appendChild(o);
    });
    if (!esta) {
      var o = document.createElement('option');
      o.value = '';
      o.textContent = (l.estatusNombre || 'Sin estado') + ' (no aplica a este tipo)';
      o.selected = true;
      sel.insertBefore(o, sel.firstChild);
    }
    var previo = sel.value;
    sel.addEventListener('change', function () {
      if (!sel.value) { return; }
      sel.disabled = true;
      pedir({ accion: 'cambiar', id: l.id, estatus: sel.value, token: token }, 'POST').then(function (r) {
        previo = sel.value;
        l.estatus = r.estatus;
        estado('Lote ' + l.lote + ' (folio ' + l.folio + ', ' + l.ubicacion + '): ' + r.estatusNombre + '.', 'ok');
      }).catch(function (e) {
        sel.value = previo;
        estado(e.message, 'error');
      }).then(function () { sel.disabled = false; });
    });
    return sel;
  }

  function pintar(lotes) {
    if (!lotes.length) { vacio('No se encontraron lotes con ese dato.'); return; }
    var tb = $('el-lotes');
    tb.textContent = '';
    lotes.forEach(function (l) {
      var tr = document.createElement('tr');
      [l.clave, l.descripcion, l.lote, l.caducidad, l.folio, l.ubicacion, l.existencia, l.proyecto,
        l.equipo ? 'Equipo' : 'Medicamento'].forEach(function (v) { tr.appendChild(celda(v)); });
      var td = document.createElement('td');
      td.appendChild(selector(l));
      tr.appendChild(td);
      tb.appendChild(tr);
    });
    estado(lotes.length + (lotes.length === 200 ? ' lotes (se muestran los primeros 200; precise la búsqueda).' : ' lotes.'), '');
  }

  $('el-buscar').addEventListener('submit', function (ev) {
    ev.preventDefault();
    var texto = $('el-texto').value.trim();
    if (texto.length < 2) { estado('Escriba al menos 2 caracteres.', 'error'); return; }
    estado('Buscando…', '');
    pedir({ accion: 'buscar', texto: texto }).then(function (r) { pintar(r.lotes); })
      .catch(function (e) { vacio(''); estado(e.message, 'error'); });
  });

  pedir({ accion: 'catalogo' }).then(function (c) { catalogo = c; })
    .catch(function (e) { estado(e.message, 'error'); });
})();
