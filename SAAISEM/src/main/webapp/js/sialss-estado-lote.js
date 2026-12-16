/* Estado de lote (EstadoLote.jsp): busca lotes y cambia su estado (servlet /EstadoLote). Entre estados surtibles se guarda
   al elegirlo; para bloquear o liberar un lote abre un renglón que pide el motivo. */
(function () {
  'use strict';
  var script = document.currentScript;
  var ctx = script.getAttribute('data-ctx') || '';
  var token = script.getAttribute('data-token') || '';
  var catalogo = { medicamento: [], equipo: [], surtibles: [], loteCompleto: [] };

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

  function surtible(id) { return catalogo.surtibles.map(String).indexOf(String(id)) >= 0; }

  var cancelarMotivo = null;
  function cerrarMotivo() {
    var abierto = $('el-motivo-fila');
    if (abierto) { abierto.parentNode.removeChild(abierto); }
    if (cancelarMotivo) { var f = cancelarMotivo; cancelarMotivo = null; f(); }
  }

  /* Renglón bajo el lote con el motivo y "todas las ubicaciones" (marcada en cuarentena y retiro, y al liberarlos). */
  function pedirMotivo(sel, l, guardar, cancelar) {
    var fila = document.createElement('tr');
    fila.id = 'el-motivo-fila';
    var td = document.createElement('td');
    td.colSpan = 10;
    var form = document.createElement('form');
    form.className = 'sialss-filtros';
    var campo = document.createElement('div');
    campo.className = 'sialss-filtros__campo';
    var et = document.createElement('label');
    et.htmlFor = 'el-motivo';
    et.textContent = 'Motivo para cambiar a ' + sel.options[sel.selectedIndex].textContent;
    var motivo = document.createElement('input');
    motivo.type = 'text';
    motivo.id = 'el-motivo';
    motivo.className = 'form-control';
    motivo.maxLength = 250;
    motivo.required = true;
    motivo.autocomplete = 'off';
    campo.appendChild(et);
    campo.appendChild(motivo);
    var campoTodas = document.createElement('div');
    campoTodas.className = 'sialss-filtros__campo';
    var etTodas = document.createElement('label');
    var todas = document.createElement('input');
    todas.type = 'checkbox';
    todas.id = 'el-todas';
    var completo = catalogo.loteCompleto.map(String);
    todas.checked = completo.indexOf(String(sel.value)) >= 0 || completo.indexOf(String(l.estatus)) >= 0;
    etTodas.appendChild(todas);
    etTodas.appendChild(document.createTextNode(' Aplicar a todas las ubicaciones de este lote'));
    campoTodas.appendChild(etTodas);
    var botones = document.createElement('div');
    botones.className = 'sialss-filtros__campo';
    var ok = document.createElement('button');
    ok.type = 'submit';
    ok.className = 'btn btn-success';
    ok.textContent = 'Guardar estado';
    var no = document.createElement('button');
    no.type = 'button';
    no.className = 'btn btn-default';
    no.textContent = 'Cancelar';
    botones.appendChild(ok);
    botones.appendChild(document.createTextNode(' '));
    botones.appendChild(no);
    form.appendChild(campo);
    form.appendChild(campoTodas);
    form.appendChild(botones);
    td.appendChild(form);
    fila.appendChild(td);
    var tr = sel.closest('tr');
    tr.parentNode.insertBefore(fila, tr.nextSibling);
    cancelarMotivo = cancelar;
    no.addEventListener('click', cerrarMotivo);
    form.addEventListener('submit', function (ev) {
      ev.preventDefault();
      var texto = motivo.value.trim();
      if (!texto) { estado('Escriba el motivo del cambio de estado.', 'error'); motivo.focus(); return; }
      var conTodas = todas.checked;
      cancelarMotivo = null;
      cerrarMotivo();
      guardar(texto, conTodas);
    });
    motivo.focus();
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
    function guardar(motivo, todas) {
      sel.disabled = true;
      return pedir({ accion: 'cambiar', id: l.id, estatus: sel.value, motivo: motivo, todas: todas ? '1' : '', token: token }, 'POST').then(function (r) {
        previo = sel.value;
        l.estatus = r.estatus;
        var texto = 'Lote ' + l.lote + ' (folio ' + l.folio + ', ' + l.ubicacion + '): ' + r.estatusNombre + '.';
        if (todas) { return buscar(texto + ' Ubicaciones cambiadas: ' + r.renglones + '.'); }
        estado(texto, 'ok');
      }).catch(function (e) {
        sel.value = previo;
        estado(e.message, 'error');
      }).then(function () { sel.disabled = false; });
    }
    sel.addEventListener('change', function () {
      cerrarMotivo();
      if (!sel.value || sel.value === previo) { return; }
      if (surtible(l.estatus) && surtible(sel.value)) { guardar('', false); return; }
      pedirMotivo(sel, l, guardar, function () { sel.value = previo; sel.focus(); });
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

  var ultimo = '';
  /* Repite la última búsqueda; con aviso, lo deja en lugar del número de lotes. */
  function buscar(aviso) {
    return pedir({ accion: 'buscar', texto: ultimo }).then(function (r) {
      cancelarMotivo = null;
      pintar(r.lotes);
      if (aviso) { estado(aviso, 'ok'); }
    }).catch(function (e) { vacio(''); estado(e.message, 'error'); });
  }

  $('el-buscar').addEventListener('submit', function (ev) {
    ev.preventDefault();
    ultimo = $('el-texto').value.trim();
    if (ultimo.length < 2) { estado('Escriba al menos 2 caracteres.', 'error'); return; }
    estado('Buscando…', '');
    buscar('');
  });

  pedir({ accion: 'catalogo' }).then(function (c) { catalogo = c; })
    .catch(function (e) { estado(e.message, 'error'); });
})();
