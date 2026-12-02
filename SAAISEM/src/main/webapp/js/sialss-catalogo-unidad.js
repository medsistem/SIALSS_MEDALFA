/* Catálogo por unidad (CatalogoUnidad.jsp): asigna claves de tb_medica a una unidad (servlet /CatalogoUnidad). */
(function () {
  'use strict';
  var script = document.currentScript;
  var ctx = script.getAttribute('data-ctx') || '';
  var token = script.getAttribute('data-token') || '';
  var pagina = 1, total = 0, porPagina = 100;

  function $(id) { return document.getElementById(id); }

  function estado(texto, tipo) {
    var e = $('cu-estado');
    e.textContent = texto || '';
    e.className = 'sialss-mr__estado' + (tipo ? ' sialss-mr__estado--' + tipo : '');
  }

  function pedir(params, metodo) {
    if (metodo === 'POST') { params.token = token; }
    var cuerpo = new URLSearchParams(params);
    var url = ctx + '/CatalogoUnidad' + (metodo === 'POST' ? '' : '?' + cuerpo.toString());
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
    var tb = $('cu-claves');
    tb.textContent = '';
    var tr = document.createElement('tr');
    var td = celda(texto);
    td.colSpan = 8;
    td.className = 'sialss-mr__vacio';
    tr.appendChild(td);
    tb.appendChild(tr);
  }

  function unidad() { return $('cu-unidad').value; }

  function habilitar() {
    var hay = !!unidad();
    ['cu-buscar-btn', 'cu-asignar-filtro', 'cu-origen'].forEach(function (id) { $(id).disabled = !hay; });
    $('cu-copiar').disabled = !hay || !$('cu-origen').value;
    var sel = seleccionadas().length > 0;
    $('cu-asignar').disabled = !hay || !sel;
    $('cu-quitar').disabled = !hay || !sel;
  }

  function seleccionadas() {
    return Array.prototype.map.call(document.querySelectorAll('#cu-claves input[type=checkbox]:checked'),
      function (c) { return c.value; });
  }

  function marca(si) {
    var s = document.createElement('span');
    s.className = 'sialss-mr__marca sialss-mr__marca--' + (si ? 'si' : 'no');
    s.textContent = si ? 'Asignada' : 'No';
    return s;
  }

  function filtros() {
    return { texto: $('cu-texto').value.trim(), grupo: $('cu-grupo').value };
  }

  function cargarUnidades(elegida) {
    return pedir({ accion: 'unidades' }).then(function (j) {
      var sel = $('cu-unidad'), ori = $('cu-origen');
      var actual = elegida || sel.value, actualOri = ori.value;
      sel.textContent = ''; ori.textContent = '';
      var o0 = document.createElement('option'); o0.value = ''; o0.textContent = 'Seleccione la unidad'; sel.appendChild(o0);
      var p0 = document.createElement('option'); p0.value = ''; p0.textContent = 'Otra unidad…'; ori.appendChild(p0);
      j.unidades.forEach(function (u) {
        var texto = u.clave + ' · ' + u.nombre + (u.activa ? '' : ' (suspendida)') + ' — ' + u.asignadas + ' claves';
        var o = document.createElement('option'); o.value = u.clave; o.textContent = texto; sel.appendChild(o);
        if (u.asignadas > 0) {
          var p = document.createElement('option'); p.value = u.clave; p.textContent = texto; ori.appendChild(p);
        }
      });
      sel.value = actual; ori.value = actualOri;
      habilitar();
    }).catch(function (e) { estado(e.message, 'error'); });
  }

  function buscar(nuevaPagina) {
    if (!unidad()) { vacio('Elija una unidad para ver su catálogo.'); return; }
    pagina = nuevaPagina || 1;
    var f = filtros();
    estado('Buscando…');
    pedir({ accion: 'claves', unidad: unidad(), texto: f.texto, grupo: f.grupo, ver: $('cu-ver').value, pagina: pagina })
      .then(function (j) {
        total = j.total; porPagina = j.porPagina;
        $('cu-asignadas').textContent = j.asignadas;
        pintar(j.claves);
        var paginas = Math.max(1, Math.ceil(total / porPagina));
        $('cu-pagina').textContent = 'Página ' + pagina + ' de ' + paginas;
        $('cu-anterior').disabled = pagina <= 1;
        $('cu-siguiente').disabled = pagina >= paginas;
        $('cu-resumen').textContent = total + ' claves encontradas';
        estado('');
      }).catch(function (e) { estado(e.message, 'error'); });
  }

  function pintar(claves) {
    var tb = $('cu-claves');
    $('cu-todas').checked = false;
    if (!claves.length) { vacio('No hay claves con esos filtros.'); habilitar(); return; }
    tb.textContent = '';
    claves.forEach(function (c) {
      var tr = document.createElement('tr');
      var td0 = document.createElement('td');
      var chk = document.createElement('input');
      chk.type = 'checkbox'; chk.value = c.clave;
      chk.setAttribute('aria-label', 'Seleccionar ' + c.clave);
      chk.addEventListener('change', habilitar);
      td0.appendChild(chk); tr.appendChild(td0);
      tr.appendChild(celda(c.clave));
      tr.appendChild(celda(c.claveSS));
      tr.appendChild(celda(c.descripcion + (c.activa ? '' : ' (suspendida)')));
      tr.appendChild(celda(c.presentacion));
      tr.appendChild(celda(c.tipo));
      var tdM = document.createElement('td'); tdM.appendChild(marca(c.asignada)); tr.appendChild(tdM);
      var tdC = document.createElement('td');
      if (c.asignada) {
        var n = document.createElement('input');
        n.type = 'number'; n.min = '0'; n.step = '1'; n.className = 'form-control input-sm'; n.value = c.cantMax;
        n.setAttribute('aria-label', 'Cantidad máxima de ' + c.clave + ' (0 = sin límite)');
        n.addEventListener('change', function () { guardarCantidad(c.clave, n, tr); });
        tdC.appendChild(n);
      } else {
        tdC.textContent = '—';
      }
      tr.appendChild(tdC);
      tb.appendChild(tr);
    });
    habilitar();
  }

  function guardarCantidad(clave, input, tr) {
    pedir({ accion: 'cantidad', unidad: unidad(), clave: clave, cantMax: input.value }, 'POST')
      .then(function () { tr.classList.add('sialss-mr--cambio'); estado('Cantidad máxima de ' + clave + ' guardada.', 'ok'); })
      .catch(function (e) { estado(e.message, 'error'); });
  }

  function cambio(params, mensaje) {
    params.unidad = unidad();
    return pedir(params, 'POST').then(function (j) {
      estado(mensaje.replace('{n}', j.cambios), 'ok');
      $('cu-asignadas').textContent = j.asignadas;
      return cargarUnidades().then(function () { buscar(pagina); });
    }).catch(function (e) { estado(e.message, 'error'); });
  }

  $('cu-unidad').addEventListener('change', function () { buscar(1); habilitar(); });
  $('cu-origen').addEventListener('change', habilitar);
  $('cu-buscar').addEventListener('submit', function (ev) { ev.preventDefault(); buscar(1); });
  $('cu-ver').addEventListener('change', function () { buscar(1); });
  $('cu-grupo').addEventListener('change', function () { buscar(1); });
  $('cu-anterior').addEventListener('click', function () { buscar(pagina - 1); });
  $('cu-siguiente').addEventListener('click', function () { buscar(pagina + 1); });
  $('cu-todas').addEventListener('change', function () {
    var v = this.checked;
    document.querySelectorAll('#cu-claves input[type=checkbox]').forEach(function (c) { c.checked = v; });
    habilitar();
  });
  $('cu-asignar').addEventListener('click', function () {
    cambio({ accion: 'asignar', claves: seleccionadas().join(',') }, 'Se asignaron {n} claves a la unidad.');
  });
  $('cu-quitar').addEventListener('click', function () {
    var n = seleccionadas().length;
    if (!window.confirm('¿Quitar ' + n + ' claves del catálogo de la unidad?')) { return; }
    cambio({ accion: 'quitar', claves: seleccionadas().join(',') }, 'Se quitaron {n} claves de la unidad.');
  });
  $('cu-asignar-filtro').addEventListener('click', function () {
    var f = filtros();
    var desc = (f.texto ? '"' + f.texto + '" en ' : '') + $('cu-grupo').options[$('cu-grupo').selectedIndex].text.toLowerCase();
    if (!window.confirm('¿Asignar a la unidad todas las claves de ' + desc + ' (' + total + ' encontradas)?')) { return; }
    cambio({ accion: 'asignarFiltro', texto: f.texto, grupo: f.grupo }, 'Se asignaron {n} claves nuevas a la unidad.');
  });
  $('cu-copiar').addEventListener('click', function () {
    var o = $('cu-origen');
    if (!window.confirm('¿Agregar a la unidad las claves de ' + o.options[o.selectedIndex].text + '? Las que ya tiene no cambian.')) { return; }
    cambio({ accion: 'copiar', origen: o.value }, 'Se copiaron {n} claves a la unidad.');
  });

  cargarUnidades();
})();
