/*
 * Document   : inventarioConteo.js
 * Created on : 08/12/2026
 * Author     : sistemas_cedis
 * Updated on : 08/12/2026
 *
 * Captura de Conteo (InventarioConteo.jsp), a ciegas: inventario → ubicación → lote → piezas → Terminar ubicación.
 * Lo capturado de cada ubicación se guarda en sessionStorage hasta terminarla (si se recarga la página no se pierde).
 */
(function () {
  'use strict';
  var I = window.SialssInv;
  var $ = I.$;
  var esc = I.esc;
  var inventario = '';
  var ubicacion = null;
  var elegido = null;
  var opciones = [];
  var contado = [];

  function llave() { return 'sialss.inventario.conteo.' + inventario + '.' + (ubicacion ? ubicacion.ubicacion : ''); }

  function guardar() {
    try { sessionStorage.setItem(llave(), JSON.stringify(contado)); } catch (e) { /* sin almacenamiento */ }
  }

  function leer() {
    try {
      var v = JSON.parse(sessionStorage.getItem(llave()) || '[]');
      return Array.isArray(v) ? v : [];
    } catch (e) { return []; }
  }

  function cargarInventarios() {
    I.pedir({ accion: 'porContar' }).then(function (lista) {
      var s = $('if-inventario');
      s.innerHTML = '<option value="">' + (lista.length ? 'Elija un inventario' : 'No tiene ubicaciones por contar') + '</option>';
      lista.forEach(function (i) {
        var o = document.createElement('option');
        o.value = i.id;
        o.textContent = '#' + i.id + ' · ' + i.descripcion + ' (' + i.pendientes + ' por contar)';
        s.appendChild(o);
      });
      if (inventario) { s.value = inventario; }
    }).catch(function (e) { I.estado('if-estado', e.message, 'error'); });
  }

  function cargarPendientes() {
    if (!inventario) {
      $('if-pendientes-caja').hidden = true;
      $('if-captura').hidden = true;
      return;
    }
    I.pedir({ accion: 'pendientes', id: inventario }).then(function (lista) {
      $('if-pendientes-caja').hidden = false;
      $('if-captura').hidden = false;
      $('if-num-pendientes').textContent = '(' + lista.length + ')';
      var ul = $('if-pendientes');
      if (!lista.length) {
        ul.innerHTML = '<li class="sialss-rv__vacio">Ya no tiene ubicaciones por contar en este inventario.</li>';
        return;
      }
      ul.innerHTML = lista.map(function (u) {
        return '<li><button type="button" class="sialss-if__ubi' + (u.ronda === 2 ? ' sialss-if__ubi--segundo' : '') + '" data-ubi="'
          + esc(u.ubicacion) + '" title="' + esc(u.descripcion) + '">' + esc(u.descripcion)
          + (u.ronda === 2 ? ' · 2.º conteo' : '') + '</button></li>';
      }).join('');
    }).catch(function (e) { I.estado('if-estado', e.message, 'error'); });
  }

  function abrirUbicacion(texto) {
    if (!texto) { return; }
    I.pedir({ accion: 'ubicacion', id: inventario, texto: texto }).then(function (u) {
      ubicacion = u;
      contado = leer();
      $('if-en-ubicacion').hidden = false;
      $('if-actual').innerHTML = 'Ubicación <strong>' + esc(u.descripcion) + '</strong>'
        + (u.ronda === 2 ? ' ' + I.marca('Segundo conteo', 'bloq') : '');
      $('if-ubicacion').value = '';
      limpiarLote();
      pintar();
      I.estado('if-estado', 'Escanee los lotes de ' + u.descripcion + '.', 'ok');
      $('if-lote').focus();
    }).catch(function (e) {
      I.estado('if-estado', e.message, 'error');
      $('if-ubicacion').select();
    });
  }

  function limpiarLote() {
    elegido = null;
    opciones = [];
    $('if-opciones').innerHTML = '';
    $('if-form-cantidad').hidden = true;
    $('if-lote').value = '';
    $('if-cantidad').value = '';
  }

  function buscarLote(texto) {
    if (!texto) { return; }
    I.pedir({ accion: 'lote', texto: texto }).then(function (lista) {
      opciones = lista;
      if (!lista.length) {
        $('if-opciones').innerHTML = '<li class="sialss-rv__vacio">No se encontró ningún lote con "' + esc(texto) + '".</li>';
        $('if-lote').select();
        return;
      }
      if (lista.length === 1) {
        elegir(0);
        return;
      }
      $('if-opciones').innerHTML = lista.map(function (l, i) {
        return '<li><button type="button" class="sialss-if__opcion" data-i="' + i + '"><strong>' + esc(l.clave) + '</strong> · lote '
          + esc(l.lote) + ' · cad. ' + esc(l.caducidad) + ' · folio ' + l.folio + '<span class="sialss-if__nota">' + esc(l.descripcion)
          + ' · ' + esc(l.proyecto) + '</span></button></li>';
      }).join('');
    }).catch(function (e) { I.estado('if-estado', e.message, 'error'); });
  }

  function elegir(i) {
    elegido = opciones[i];
    $('if-opciones').innerHTML = '';
    $('if-form-cantidad').hidden = false;
    $('if-elegido').innerHTML = '<strong>' + esc(elegido.clave) + '</strong> · lote ' + esc(elegido.lote) + ' · cad. '
      + esc(elegido.caducidad) + ' · folio ' + elegido.folio + '<span class="sialss-if__nota">' + esc(elegido.descripcion) + '</span>';
    $('if-cantidad').value = '';
    $('if-cantidad').focus();
  }

  function agregar(ev) {
    ev.preventDefault();
    var n = Number($('if-cantidad').value);
    if (!elegido) { return; }
    if ($('if-cantidad').value === '' || !Number.isInteger(n) || n < 0 || n > 9999999) {
      I.estado('if-estado', 'Escriba las piezas contadas (número entero, 0 o más).', 'error');
      $('if-cantidad').focus();
      return;
    }
    var ya = contado.filter(function (x) { return x.folio === elegido.folio; })[0];
    if (ya) {
      ya.cantidad += n;
      I.estado('if-estado', 'Se sumaron ' + n + ' piezas al folio ' + elegido.folio + ' (total ' + ya.cantidad + ').', 'ok');
    } else {
      contado.push({ folio: elegido.folio, clave: elegido.clave, lote: elegido.lote, caducidad: elegido.caducidad, cantidad: n });
      I.estado('if-estado', 'Agregado: ' + elegido.clave + ' lote ' + elegido.lote + ', ' + n + ' piezas.', 'ok');
    }
    guardar();
    pintar();
    limpiarLote();
    $('if-lote').focus();
  }

  function pintar() {
    var tb = $('if-contado');
    if (!contado.length) {
      I.vacio(tb, 6, 'Todavía no hay lotes contados. Si la ubicación está vacía, presione Terminar ubicación.');
    } else {
      tb.innerHTML = contado.map(function (x, i) {
        return '<tr><td>' + esc(x.clave) + '</td><td>' + esc(x.lote) + '</td><td>' + esc(x.caducidad) + '</td><td>' + x.folio
          + '</td><td><input class="form-control input-sm sialss-if__cant" type="number" min="0" max="9999999" value="' + x.cantidad
          + '" data-i="' + i + '" aria-label="Piezas del folio ' + x.folio + '"></td><td><button type="button" class="sialss-boton sialss-boton--peligro" data-quitar="'
          + i + '" aria-label="Quitar el folio ' + x.folio + '">×</button></td></tr>';
      }).join('');
    }
    var piezas = contado.reduce(function (s, x) { return s + x.cantidad; }, 0);
    $('if-total').textContent = contado.length + (contado.length === 1 ? ' lote · ' : ' lotes · ') + I.miles(piezas) + ' piezas';
  }

  function terminar() {
    var texto = contado.length ? '¿Terminar la ubicación ' + ubicacion.descripcion + ' con ' + contado.length + ' lotes contados? '
      + 'Lo que no se contó quedará en cero.' : '¿Terminar la ubicación ' + ubicacion.descripcion + ' como VACÍA (sin piezas)?';
    if (!window.confirm(texto)) { return; }
    I.cargando(true);
    I.pedir({
      accion: 'contar', id: inventario, ubicacion: ubicacion.ubicacion,
      conteos: JSON.stringify(contado.map(function (x) { return { folio: x.folio, cantidad: x.cantidad }; }))
    }, 'POST').then(function (r) {
      try { sessionStorage.removeItem(llave()); } catch (e) { /* nada */ }
      I.estado('if-estado', r.mensaje, /segundo conteo, que/.test(r.mensaje) ? 'aviso' : 'ok');
      salir();
      cargarPendientes();
      cargarInventarios();
    }).catch(function (e) {
      I.estado('if-estado', e.message, 'error');
    }).then(function () { I.cargando(false); });
  }

  function salir() {
    ubicacion = null;
    contado = [];
    $('if-en-ubicacion').hidden = true;
    limpiarLote();
    $('if-ubicacion').focus();
  }

  $('if-inventario').addEventListener('change', function () {
    inventario = this.value;
    salir();
    I.estado('if-estado', '');
    cargarPendientes();
  });
  $('if-form-ubicacion').addEventListener('submit', function (ev) {
    ev.preventDefault();
    abrirUbicacion($('if-ubicacion').value.trim());
  });
  $('if-pendientes').addEventListener('click', function (ev) {
    var b = ev.target.closest('[data-ubi]');
    if (b) { abrirUbicacion(b.getAttribute('data-ubi')); }
  });
  $('if-form-lote').addEventListener('submit', function (ev) {
    ev.preventDefault();
    buscarLote($('if-lote').value.trim());
  });
  $('if-opciones').addEventListener('click', function (ev) {
    var b = ev.target.closest('[data-i]');
    if (b) { elegir(Number(b.getAttribute('data-i'))); }
  });
  $('if-form-cantidad').addEventListener('submit', agregar);
  $('if-contado').addEventListener('change', function (ev) {
    var i = ev.target.getAttribute('data-i');
    if (i === null) { return; }
    var n = Number(ev.target.value);
    if (!Number.isInteger(n) || n < 0 || n > 9999999) {
      ev.target.value = contado[i].cantidad;
      return;
    }
    contado[i].cantidad = n;
    guardar();
    pintar();
  });
  $('if-contado').addEventListener('click', function (ev) {
    var b = ev.target.closest('[data-quitar]');
    if (!b) { return; }
    contado.splice(Number(b.getAttribute('data-quitar')), 1);
    guardar();
    pintar();
  });
  $('if-terminar').addEventListener('click', terminar);
  $('if-salir-ubicacion').addEventListener('click', function () {
    salir();
    I.estado('if-estado', 'Lo capturado se conserva en este equipo hasta que termine la ubicación.');
  });
  cargarInventarios();
})();
