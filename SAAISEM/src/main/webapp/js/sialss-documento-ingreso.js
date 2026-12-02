/* PDF de la remisión o factura en la Entrada automática (hh/compraAuto3.jsp). Usa el servlet de las cartas del
   proveedor (/CartasProveedor, tipos REMISION y FACTURA). Lista las remisiones capturadas de la OC con su documento y
   habilita "Ingresar OC" (#btnIngresarOC) solo cuando todas tienen su PDF. El servidor lo vuelve a revisar al ingresar. */
(function () {
  'use strict';
  var script = document.currentScript;
  var ctx = script.getAttribute('data-ctx') || '';
  var token = script.getAttribute('data-token') || '';
  var caja = document.getElementById('docIngreso');
  if (!caja) { return; }
  var orden = caja.getAttribute('data-orden') || '';
  function $(id) { return document.getElementById(id); }
  var remisiones = [];

  function estado(texto, tipo) {
    var e = $('doc-estado');
    e.textContent = texto || '';
    e.className = 'sialss-docing__estado' + (tipo ? ' sialss-docing__estado--' + tipo : '');
  }

  function botonIngresar(faltan) {
    var b = $('btnIngresarOC');
    if (!b) { return; }
    var bloqueado = faltan.length > 0 || !remisiones.length;
    b.disabled = bloqueado;
    b.setAttribute('aria-disabled', bloqueado ? 'true' : 'false');
    b.title = bloqueado ? (remisiones.length ? 'Falta el PDF de la remisión o factura de: ' + faltan.join(', ') : 'No hay remisiones capturadas.') : '';
  }

  function pintar() {
    var lista = $('doc-lista'), sel = $('doc-remision');
    var previo = sel.value;
    lista.textContent = '';
    sel.textContent = '';
    var faltan = [];
    remisiones.forEach(function (r) {
      var tiene = r.idDocumento != null;
      var li = document.createElement('li');
      li.className = 'sialss-docing__item sialss-docing__item--' + (tiene ? 'ok' : 'falta');
      var ic = document.createElement('span');
      ic.className = 'glyphicon glyphicon-' + (tiene ? 'ok-sign' : 'exclamation-sign');
      ic.setAttribute('aria-hidden', 'true');
      li.appendChild(ic);
      var t = document.createElement('span');
      t.textContent = 'Remisión ' + r.remision + ': ' + (tiene
        ? (r.tipo === 'FACTURA' ? 'factura' : 'remisión') + ' cargada' + (r.folio ? ' (folio ' + r.folio + ')' : '')
        : 'falta el PDF');
      li.appendChild(t);
      if (tiene) {
        var a = document.createElement('a');
        a.href = ctx + '/CartasProveedor?accion=descargar&id=' + r.idDocumento;
        a.target = '_blank'; a.rel = 'noopener'; a.textContent = 'Ver PDF';
        if (r.archivo) { a.title = r.archivo; }
        li.appendChild(a);
      } else { faltan.push(r.remision); }
      lista.appendChild(li);
      var o = document.createElement('option');
      o.value = r.remision; o.textContent = r.remision + (tiene ? ' (ya tiene PDF)' : '');
      sel.appendChild(o);
    });
    if (!remisiones.length) {
      var li0 = document.createElement('li');
      li0.className = 'sialss-docing__item';
      li0.textContent = 'Aún no hay remisiones capturadas en esta orden.';
      lista.appendChild(li0);
      var o0 = document.createElement('option');
      o0.value = ''; o0.textContent = '— Sin remisiones capturadas —';
      sel.appendChild(o0);
    }
    sel.disabled = !remisiones.length;
    var existe = remisiones.some(function (r) { return r.remision === previo; });
    sel.value = existe ? previo : (faltan[0] || (remisiones[0] && remisiones[0].remision) || '');
    $('doc-cargar').disabled = !remisiones.length;
    botonIngresar(faltan);
  }

  function cargarLista() {
    var q = new URLSearchParams({ accion: 'documentos', orden: orden });
    return fetch(ctx + '/CartasProveedor?' + q.toString(), { credentials: 'same-origin' })
      .then(function (r) { return r.json().then(function (j) { if (!r.ok) { throw new Error(j.error || 'Error ' + r.status); } return j; }); })
      .then(function (j) { remisiones = j.remisiones || []; pintar(); })
      .catch(function (e) {
        remisiones = []; pintar();
        var li = $('doc-lista').firstChild;
        if (li) { li.textContent = 'No se pudieron consultar las remisiones de la orden.'; }
        // "Acción no válida" = el servidor tiene la versión anterior del servlet (falta compilar y desplegar).
        estado('No se pudieron consultar las remisiones: ' + e.message
          + (/no válida/i.test(e.message) ? ' El servidor tiene una versión anterior; recompile y despliegue la aplicación.' : ''), 'error');
        botonIngresar(['?']);
      });
  }

  $('doc-cargar').addEventListener('click', function () {
    var b = this;
    var rem = $('doc-remision').value;
    var r = remisiones.filter(function (x) { return x.remision === rem; })[0];
    var archivo = $('doc-archivo');
    if (!r) { estado('Elija la remisión.', 'error'); return; }
    if (!archivo.files.length) { estado('Elija el PDF escaneado.', 'error'); archivo.focus(); return; }
    var f = archivo.files[0];
    if (f.size > 10 * 1024 * 1024) { estado('El PDF pesa más de 10 MB.', 'error'); return; }
    var fd = new FormData();
    var tipo = $('doc-tipo').value;
    fd.append('accion', 'guardar'); fd.append('tipo', tipo); fd.append('token', token);
    fd.append('orden', orden); fd.append('remision', r.remision); fd.append('proveedor', r.proveedor);
    fd.append('folio', $('doc-folio').value); fd.append('archivo', f, f.name);
    b.disabled = true;
    estado('Cargando…');
    fetch(ctx + '/CartasProveedor', { method: 'POST', credentials: 'same-origin', body: fd })
      .then(function (res) { return res.json().catch(function () { return {}; }).then(function (j) { if (!res.ok) { throw new Error(j.error || 'Error ' + res.status); } return j; }); })
      .then(function (j) {
        estado(tipo === 'FACTURA' ? 'PDF de la factura cargado para la remisión ' + r.remision + '.'
          : 'PDF de la remisión ' + r.remision + ' cargado.', 'ok');
        archivo.value = ''; $('doc-folio').value = '';
        $('doc-remision').value = '';  // tras cargar, se pasa a la siguiente remisión sin PDF
        return cargarLista();
      })
      .catch(function (e) { estado(e.message, 'error'); })
      .then(function () { b.disabled = !remisiones.length; });
  });

  botonIngresar(['?']);
  cargarLista();
})();
