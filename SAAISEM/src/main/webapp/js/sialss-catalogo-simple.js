/* Catálogos de clave y descripción (jspf/catalogoSimple.jspf): Origen y Tipo de medicamento. Usa
   js/sialss-tabla-paginada.js (50 por página). Sin dependencias. Autor: sistemas_cedis, 21/12/2026. */
(function () {
  'use strict';
  var guion = document.currentScript;
  var URL = guion.getAttribute('data-url');
  var TOKEN = guion.getAttribute('data-token');
  var CON_TIPO = guion.getAttribute('data-tipo') === 'true';
  var COLUMNAS = CON_TIPO ? 3 : 2;
  var $ = function (id) { return document.getElementById(id); };
  var registros = [];
  var nueva = null;

  function estado(t, tipo) {
    var e = $('cs-estado');
    e.textContent = t || '';
    e.className = 'sialss-mr__estado' + (tipo ? ' sialss-mr__estado--' + tipo : '');
  }

  /* Sin acentos, signos ni espacios, en mayúsculas: igual que la comparación del servidor. */
  function normal(t) {
    return String(t || '').normalize('NFD').replace(/[\u0300-\u036f]/g, '').toUpperCase().replace(/[^A-Z0-9Ñ]/g, '');
  }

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

  function pintar() {
    var q = normal($('cs-buscar').value);
    var filas = registros.filter(function (r) {
      return !q || normal(r.nombre).indexOf(q) >= 0 || (CON_TIPO && normal(r.tipo).indexOf(q) >= 0) || String(r.clave).indexOf(q) === 0;
    });
    var total = registros.length;
    $('cs-total').textContent = q ? '(' + filas.length.toLocaleString('es-MX') + ' de ' + total.toLocaleString('es-MX') + ')'
      : '(' + total.toLocaleString('es-MX') + ')';
    SialssTablaPaginada.mostrar($('cs-registros'), filas, COLUMNAS, function (r) {
      return CON_TIPO ? [r.clave, r.nombre, r.tipo] : [r.clave, r.nombre];
    });
    if (!filas.length && q) {
      $('cs-registros').querySelector('td').textContent = 'Ningún registro coincide con "' + $('cs-buscar').value + '".';
    }
    if (nueva !== null) {
      Array.prototype.forEach.call($('cs-registros').querySelectorAll('tr'), function (tr) {
        if (tr.firstChild && tr.firstChild.textContent === String(nueva)) { tr.className = 'sialss-mr--cambio'; }
      });
    }
  }

  /* Sugerencias del segundo campo (tipo de origen) con los valores ya usados. */
  function sugerencias() {
    var lista = $('cs-tipos');
    if (!lista) { return; }
    var vistos = {};
    lista.textContent = '';
    registros.forEach(function (r) {
      if (r.tipo && !vistos[r.tipo]) {
        vistos[r.tipo] = true;
        var o = document.createElement('option');
        o.value = r.tipo;
        lista.appendChild(o);
      }
    });
  }

  function cargar() {
    return pedir().then(function (r) { registros = r.registros || []; sugerencias(); pintar(); })
      .catch(function (e) { estado(e.message, 'error'); });
  }

  $('cs-buscar').addEventListener('input', pintar);

  /* Salir: si la abrió otra pantalla (ventana aparte), la cierra; si no, regresa al menú. */
  var salir = $('cs-salir');
  if (salir && window.opener && !window.opener.closed) {
    $('cs-salir-texto').textContent = 'Cerrar ventana';
    salir.addEventListener('click', function (ev) { ev.preventDefault(); window.close(); });
  }

  var forma = $('cs-forma');
  var campo = $('cs-nombre');
  var aviso = $('cs-aviso');
  /* Aviso mientras escribe si ya hay uno igual (el servidor vuelve a revisar al guardar). */
  campo.addEventListener('input', function () {
    var n = normal(campo.value);
    var igual = n && registros.filter(function (r) { return normal(r.nombre) === n; })[0];
    aviso.hidden = !igual;
    aviso.textContent = igual ? 'Ya existe ' + igual.nombre + ' (clave ' + igual.clave + ').' : '';
    if (campo.value) { $('cs-buscar').value = campo.value; pintar(); }
  });

  forma.addEventListener('submit', function (ev) {
    ev.preventDefault();
    var nombre = campo.value.trim();
    var tipo = CON_TIPO ? $('cs-tipo').value.trim() : '';
    if (!nombre) { estado('Escriba la descripción.', 'error'); campo.focus(); return; }
    if (CON_TIPO && !tipo) { estado('Escriba el tipo.', 'error'); $('cs-tipo').focus(); return; }
    var b = $('cs-guardar');
    b.disabled = true;
    estado('Guardando…');
    var datos = { accion: 'alta', nombre: nombre };
    if (CON_TIPO) { datos.tipo = tipo; }
    pedir({
      method: 'POST',
      headers: { 'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8', 'X-SIALSS-Token': TOKEN },
      body: new URLSearchParams(datos).toString()
    }).then(function (r) {
      registros = r.registros || registros;
      nueva = r.registro ? r.registro.clave : null;
      forma.reset();
      aviso.hidden = true;
      $('cs-buscar').value = r.registro ? r.registro.nombre : '';
      sugerencias();
      pintar();
      estado(r.mensaje, 'ok');
      campo.focus();
    }).catch(function (e) {
      estado(e.message, 'error');
      if (e.datos && e.datos.existente) { $('cs-buscar').value = e.datos.existente; pintar(); }
      campo.focus();
    }).then(function () { b.disabled = false; });
  });

  cargar();
})();
