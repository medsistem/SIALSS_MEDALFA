/* Catálogo de marcas (marcas.jsp). Servlet /Marcas. Usa js/sialss-tabla-paginada.js (50 por página). Sin dependencias. */
(function () {
  'use strict';
  var guion = document.currentScript;
  var URL_MARCAS = guion.getAttribute('data-ctx') + '/Marcas';
  var TOKEN = guion.getAttribute('data-token');
  var $ = function (id) { return document.getElementById(id); };
  var marcas = [];
  var nueva = null;

  function estado(t, tipo) {
    var e = $('mc-estado');
    e.textContent = t || '';
    e.className = 'sialss-mr__estado' + (tipo ? ' sialss-mr__estado--' + tipo : '');
  }

  /* Sin acentos, signos ni espacios, en mayúsculas: igual que la comparación del servidor. */
  function normal(t) {
    return String(t || '').normalize('NFD').replace(/[̀-ͯ]/g, '').toUpperCase().replace(/[^A-Z0-9]/g, '');
  }

  function pedir(op) {
    op = op || {};
    op.credentials = 'same-origin';
    op.headers = Object.assign({ 'Accept': 'application/json', 'X-Requested-With': 'XMLHttpRequest' }, op.headers || {});
    return fetch(URL_MARCAS, op).then(function (r) {
      return r.json().catch(function () { return {}; }).then(function (j) {
        if (!r.ok) { var e = new Error(j.error || 'No se pudo completar (' + r.status + ').'); e.datos = j; throw e; }
        return j;
      });
    });
  }

  function pintar() {
    var q = normal($('mc-buscar').value);
    var filas = marcas.filter(function (m) { return !q || normal(m.nombre).indexOf(q) >= 0 || String(m.clave).indexOf(q) === 0; });
    var total = marcas.length;
    $('mc-total').textContent = q ? '(' + filas.length.toLocaleString('es-MX') + ' de ' + total.toLocaleString('es-MX') + ')'
      : '(' + total.toLocaleString('es-MX') + ')';
    SialssTablaPaginada.mostrar($('mc-marcas'), filas, 2, function (m) { return [m.clave, m.nombre]; });
    if (!filas.length && q) {
      $('mc-marcas').querySelector('td').textContent = 'Ninguna marca coincide con "' + $('mc-buscar').value + '".';
    }
    if (nueva !== null) {
      Array.prototype.forEach.call($('mc-marcas').querySelectorAll('tr'), function (tr) {
        if (tr.firstChild && tr.firstChild.textContent === String(nueva)) { tr.className = 'sialss-mr--cambio'; }
      });
    }
  }

  function cargar() {
    return pedir().then(function (r) { marcas = r.marcas || []; pintar(); })
      .catch(function (e) { estado(e.message, 'error'); });
  }

  $('mc-buscar').addEventListener('input', pintar);

  /* Salir: si la abrió otra pantalla (ventana aparte), la cierra; si no, regresa al menú. */
  var salir = $('mc-salir');
  if (salir && window.opener && !window.opener.closed) {
    $('mc-salir-texto').textContent = 'Cerrar ventana';
    salir.addEventListener('click', function (ev) { ev.preventDefault(); window.close(); });
  }

  var forma = $('mc-forma');
  if (forma) {
    var campo = $('mc-nombre');
    var aviso = $('mc-aviso');
    /* Aviso mientras escribe si ya hay una marca igual (el servidor revisa también las parecidas). */
    campo.addEventListener('input', function () {
      var n = normal(campo.value);
      var igual = n && marcas.filter(function (m) { return normal(m.nombre) === n; })[0];
      aviso.hidden = !igual;
      aviso.textContent = igual ? 'Ya existe la marca ' + igual.nombre + ' (clave ' + igual.clave + ').' : '';
      if (campo.value) { $('mc-buscar').value = campo.value; pintar(); }
    });

    forma.addEventListener('submit', function (ev) {
      ev.preventDefault();
      var nombre = campo.value.trim();
      if (!nombre) { estado('Escriba el nombre de la marca.', 'error'); campo.focus(); return; }
      var b = $('mc-guardar');
      b.disabled = true;
      estado('Guardando…');
      pedir({
        method: 'POST',
        headers: { 'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8', 'X-SIALSS-Token': TOKEN },
        body: new URLSearchParams({ accion: 'alta', nombre: nombre }).toString()
      }).then(function (r) {
        marcas = r.marcas || marcas;
        nueva = r.marca ? r.marca.clave : null;
        forma.reset();
        aviso.hidden = true;
        $('mc-buscar').value = r.marca ? r.marca.nombre : '';
        pintar();
        estado(r.mensaje, 'ok');
        campo.focus();
      }).catch(function (e) {
        estado(e.message, 'error');
        if (e.datos && e.datos.existente) { $('mc-buscar').value = e.datos.existente; pintar(); }
        campo.focus();
      }).then(function () { b.disabled = false; });
    });
  }

  cargar();
})();
