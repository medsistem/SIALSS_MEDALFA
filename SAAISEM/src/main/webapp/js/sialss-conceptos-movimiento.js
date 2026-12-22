/* Conceptos de movimiento al inventario (ConMov.jsp): pestañas Entradas (1 a 49), Salidas (50 a 100) y Movimientos
   (1000 en adelante), buscador y alta. Usa js/sialss-tabla-paginada.js (50 por página). Sin dependencias.
   Autor: sistemas_cedis, 22/12/2026. */
(function () {
  'use strict';
  var guion = document.currentScript;
  var URL = guion.getAttribute('data-url');
  var TOKEN = guion.getAttribute('data-token');
  var $ = function (id) { return document.getElementById(id); };
  var RANGOS = {
    entradas: { titulo: 'Entradas', desde: 1, hasta: 49, rango: '1 a 49' },
    salidas: { titulo: 'Salidas', desde: 50, hasta: 100, rango: '50 a 100' },
    movimientos: { titulo: 'Movimientos', desde: 1000, hasta: null, rango: '1000 en adelante' },
    otros: { titulo: 'Fuera de rango', desde: null, hasta: null, rango: '101 a 999 u otras' }
  };
  var conceptos = [];
  var actual = 'entradas';
  var nueva = null;

  function estado(t, tipo) {
    var e = $('cm-estado');
    e.textContent = t || '';
    e.className = 'sialss-mr__estado' + (tipo ? ' sialss-mr__estado--' + tipo : '');
  }

  /* Sin acentos, signos ni espacios, en mayúsculas: igual que la comparación del servidor. */
  function normal(t) {
    return String(t || '').normalize('NFD').replace(/[\u0300-\u036f]/g, '').toUpperCase().replace(/[^A-Z0-9Ñ]/g, '');
  }

  function tipoDe(c) { return c.tipo || 'otros'; }

  function pedir(op) {
    op = op || {};
    op.credentials = 'same-origin';
    op.headers = Object.assign({ 'Accept': 'application/json', 'X-Requested-With': 'XMLHttpRequest' }, op.headers || {});
    return fetch(URL, op).then(function (r) {
      return r.json().catch(function () { return {}; }).then(function (j) {
        if (!r.ok) { var e = new Error(j.error || 'No se pudo completar (' + r.status + ').'); e.datos = j; throw e; }
        return j;
      });
    });
  }

  var pestanas = Array.prototype.slice.call(document.querySelectorAll('.sialss-pestanas [role="tab"]'));

  function contadores() {
    var n = { entradas: 0, salidas: 0, movimientos: 0, otros: 0 };
    conceptos.forEach(function (c) { n[tipoDe(c)]++; });
    pestanas.forEach(function (p) {
      var t = p.getAttribute('data-tipo');
      p.querySelector('.sialss-cat__total').textContent = '(' + n[t].toLocaleString('es-MX') + ')';
      if (t === 'otros') { p.hidden = n.otros === 0; }
    });
  }

  function pintar() {
    var q = normal($('cm-buscar').value);
    var delTipo = conceptos.filter(function (c) { return tipoDe(c) === actual; });
    var filas = delTipo.filter(function (c) {
      return !q || normal(c.descripcion).indexOf(q) >= 0 || String(c.clave).indexOf(q) === 0;
    });
    $('cm-titulo-lista').firstChild.textContent = RANGOS[actual].titulo + ' ';
    $('cm-rango').textContent = '(claves ' + RANGOS[actual].rango + (q ? '; ' + filas.length + ' de ' + delTipo.length : '') + ')';
    SialssTablaPaginada.mostrar($('cm-registros'), filas, 2, function (c) { return [c.clave, c.descripcion]; });
    if (!filas.length) {
      $('cm-registros').querySelector('td').textContent = q
        ? 'Ningún concepto de ' + RANGOS[actual].titulo.toLowerCase() + ' coincide con "' + $('cm-buscar').value + '".'
        : 'No hay conceptos de ' + RANGOS[actual].titulo.toLowerCase() + '.';
    }
    if (nueva !== null) {
      Array.prototype.forEach.call($('cm-registros').querySelectorAll('tr'), function (tr) {
        if (tr.firstChild && tr.firstChild.textContent === String(nueva)) { tr.className = 'sialss-mr--cambio'; }
      });
    }
  }

  /* Primera clave libre del rango del tipo (o vacío si el rango está lleno). */
  function claveLibre(tipo) {
    var r = RANGOS[tipo];
    if (!r || r.desde === null) { return ''; }
    var usadas = {};
    conceptos.forEach(function (c) { usadas[c.clave] = true; });
    for (var k = r.desde; r.hasta === null || k <= r.hasta; k++) {
      if (!usadas[k]) { return String(k); }
    }
    return '';
  }

  function proponerClave() {
    $('cm-clave').value = claveLibre($('cm-tipo').value);
  }

  function elegir(tipo, foco) {
    actual = tipo;
    pestanas.forEach(function (p) {
      var si = p.getAttribute('data-tipo') === tipo;
      p.setAttribute('aria-selected', si ? 'true' : 'false');
      p.tabIndex = si ? 0 : -1;
      if (si) {
        $('cm-panel').setAttribute('aria-labelledby', p.id);
        if (foco) { p.focus(); }
      }
    });
    if (RANGOS[tipo].desde !== null && $('cm-tipo').value !== tipo) {
      $('cm-tipo').value = tipo;
      proponerClave();
    }
    pintar();
  }

  pestanas.forEach(function (p, i) {
    p.addEventListener('click', function () { elegir(p.getAttribute('data-tipo')); });
    p.addEventListener('keydown', function (ev) {
      var visibles = pestanas.filter(function (x) { return !x.hidden; });
      var j = visibles.indexOf(p);
      if (ev.key === 'ArrowRight' || ev.key === 'ArrowLeft') {
        ev.preventDefault();
        var sig = visibles[(j + (ev.key === 'ArrowRight' ? 1 : visibles.length - 1)) % visibles.length];
        elegir(sig.getAttribute('data-tipo'), true);
      }
    });
  });

  function cargar() {
    return pedir().then(function (r) {
      conceptos = r.conceptos || [];
      contadores();
      proponerClave();
      pintar();
    }).catch(function (e) { estado(e.message, 'error'); });
  }

  $('cm-buscar').addEventListener('input', pintar);
  $('cm-tipo').addEventListener('change', function () { elegir($('cm-tipo').value); proponerClave(); });

  /* Salir: si la abrió otra pantalla (ventana aparte), la cierra; si no, regresa al menú. */
  var salir = $('cm-salir');
  if (salir && window.opener && !window.opener.closed) {
    $('cm-salir-texto').textContent = 'Cerrar ventana';
    salir.addEventListener('click', function (ev) { ev.preventDefault(); window.close(); });
  }

  var forma = $('cm-forma');
  var campo = $('cm-descripcion');
  var aviso = $('cm-aviso');

  /* Avisos mientras escribe (el servidor vuelve a revisar al guardar). */
  function revisarAviso() {
    var textos = [];
    var n = normal(campo.value);
    var igual = n && conceptos.filter(function (c) { return normal(c.descripcion) === n; })[0];
    if (igual) { textos.push('Ya existe ' + igual.descripcion + ' (clave ' + igual.clave + ').'); }
    var k = parseInt($('cm-clave').value, 10);
    var ocupada = !isNaN(k) && conceptos.filter(function (c) { return c.clave === k; })[0];
    if (ocupada) { textos.push('La clave ' + k + ' ya es de ' + ocupada.descripcion + '.'); }
    var r = RANGOS[$('cm-tipo').value];
    if (!isNaN(k) && (k < r.desde || (r.hasta !== null && k > r.hasta))) {
      textos.push('La clave ' + k + ' no está en el rango de ' + r.titulo.toLowerCase() + ' (' + r.rango + ').');
    }
    aviso.hidden = !textos.length;
    aviso.textContent = textos.join(' ');
  }
  campo.addEventListener('input', function () {
    revisarAviso();
    if (campo.value) { $('cm-buscar').value = campo.value; pintar(); }
  });
  $('cm-clave').addEventListener('input', revisarAviso);

  forma.addEventListener('submit', function (ev) {
    ev.preventDefault();
    var descripcion = campo.value.trim();
    var clave = $('cm-clave').value.trim();
    var tipo = $('cm-tipo').value;
    if (!clave) { estado('Escriba la clave.', 'error'); $('cm-clave').focus(); return; }
    if (!descripcion) { estado('Escriba la descripción.', 'error'); campo.focus(); return; }
    var b = $('cm-guardar');
    b.disabled = true;
    estado('Guardando…');
    pedir({
      method: 'POST',
      headers: { 'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8', 'X-SIALSS-Token': TOKEN },
      body: new URLSearchParams({ accion: 'alta', tipo: tipo, clave: clave, descripcion: descripcion }).toString()
    }).then(function (r) {
      conceptos = r.conceptos || conceptos;
      nueva = r.concepto ? r.concepto.clave : null;
      campo.value = '';
      aviso.hidden = true;
      $('cm-buscar').value = '';
      contadores();
      elegir(r.concepto ? tipoDe(r.concepto) : tipo);
      proponerClave();
      estado(r.mensaje, 'ok');
      campo.focus();
    }).catch(function (e) {
      estado(e.message, 'error');
      campo.focus();
    }).then(function () { b.disabled = false; });
  });

  cargar();
})();
