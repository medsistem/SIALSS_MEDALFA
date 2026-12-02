/* Entrada manual: valida OC, remisión y proveedor (servlet /ValidaRemision) al capturarlos y, si la remisión ya se
   ingresó o el proveedor no es el de la OC, pide el PIN de un autorizador. El guardado (Altas) también lo revisa. */
(function () {
  'use strict';
  var script = document.currentScript;
  var ctx = script.getAttribute('data-ctx') || '';
  var token = script.getAttribute('data-token') || '';
  function $(id) { return document.getElementById(id); }
  var caja = $('vr'), estado = $('vr-estado'), panelPin = $('vr-pin');
  if (!caja) { return; }
  var cargados = false, espera = null;

  /* La captura de insumos (búsqueda por CB / clave, pestañas y Capturar) solo se muestra cuando la remisión quedó
     validada: OC o remisión nueva, o autorizada con PIN. Se ocultan los bloques del formulario que siguen al
     encabezado donde está este aviso. */
  var forma = document.getElementById('formulario1');
  var encabezado = caja;
  while (encabezado && encabezado.parentElement !== forma) { encabezado = encabezado.parentElement; }
  var bloquesCaptura = [];
  if (encabezado) {
    for (var e = encabezado.nextElementSibling; e; e = e.nextElementSibling) {
      if (e.tagName !== 'SCRIPT' && e.tagName !== 'STYLE' && e.type !== 'hidden') { bloquesCaptura.push(e); }
    }
  }
  var aviso = document.createElement('p');
  aviso.className = 'sialss-vr__espera';
  aviso.textContent = 'Capture el folio de remisión, la orden de compra y el proveedor. Los datos del insumo aparecen cuando la remisión queda validada.';
  if (encabezado) { encabezado.insertAdjacentElement('afterend', aviso); }

  function captura(visible) {
    bloquesCaptura.forEach(function (b) { b.hidden = !visible; });
    aviso.hidden = visible;
  }
  captura(false);

  function datos() {
    return { orden: ($('orden') || {}).value || '', remision: ($('folio_remi') || {}).value || '',
      proveedor: ($('provee') || {}).value || '' };
  }

  function pedir(params, metodo) {
    if (metodo === 'POST') { params.token = token; }
    var cuerpo = new URLSearchParams(params);
    return fetch(ctx + '/ValidaRemision' + (metodo === 'POST' ? '' : '?' + cuerpo.toString()), {
      method: metodo || 'GET', credentials: 'same-origin',
      headers: metodo === 'POST' ? { 'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8' } : {},
      body: metodo === 'POST' ? cuerpo.toString() : undefined
    }).then(function (r) {
      return r.json().catch(function () { return {}; }).then(function (j) {
        if (!r.ok) { throw new Error(j.error || 'Error ' + r.status); }
        return j;
      });
    });
  }

  function mostrar(texto, tipo) {
    estado.textContent = texto || '';
    caja.className = 'sialss-vr' + (tipo ? ' sialss-vr--' + tipo : '');
  }

  function cargarAutorizadores() {
    if (cargados) { return; }
    pedir({ accion: 'autorizadores' }).then(function (j) {
      var sel = $('vr-autorizador');
      sel.textContent = '';
      var o0 = document.createElement('option'); o0.value = ''; o0.textContent = j.autorizadores.length ? 'Seleccione' : 'No hay autorizadores con PIN'; sel.appendChild(o0);
      j.autorizadores.forEach(function (a) {
        var o = document.createElement('option'); o.value = a.id; o.textContent = a.nombre; sel.appendChild(o);
      });
      cargados = true;
    }).catch(function (e) { mostrar(e.message, 'error'); });
  }

  function validar() {
    var d = datos();
    d.accion = 'validar';
    pedir(d).then(function (j) {
      if (!j.completo) { mostrar(j.mensaje, ''); panelPin.hidden = true; captura(false); return; }
      if (!j.requierePin) { mostrar(j.mensaje, 'ok'); panelPin.hidden = true; captura(true); return; }
      if (j.autorizada) { mostrar(j.mensaje.replace(' Se requiere el PIN de un autorizador.', '') + ' Autorizado con PIN.', 'ok'); panelPin.hidden = true; captura(true); return; }
      captura(false);
      mostrar(j.mensaje, 'aviso');
      panelPin.hidden = false;
      cargarAutorizadores();
    }).catch(function (e) { mostrar(e.message, 'error'); captura(false); });
  }

  function programar() { clearTimeout(espera); espera = setTimeout(validar, 400); }

  ['orden', 'folio_remi'].forEach(function (id) {
    var c = $(id);
    if (c) {
      c.addEventListener('change', programar); c.addEventListener('blur', programar);
      // Si cambian la OC o la remisión ya validadas, se vuelve a ocultar hasta revisar de nuevo.
      c.addEventListener('input', function () { captura(false); programar(); });
    }
  });
  var prov = $('list_provee');
  if (prov) { prov.addEventListener('change', function () { captura(false); setTimeout(programar, 50); }); }

  $('vr-autorizar').addEventListener('click', function () {
    var d = datos();
    d.accion = 'autorizar';
    d.autorizador = $('vr-autorizador').value;
    d.pin = $('vr-pin-campo').value;
    if (!d.autorizador || !d.pin) { mostrar('Elija quién autoriza y escriba su PIN.', 'error'); return; }
    pedir(d, 'POST').then(function (j) {
      $('vr-pin-campo').value = '';
      mostrar(j.mensaje, 'ok');
      panelPin.hidden = true;
      captura(true);
    }).catch(function (e) { $('vr-pin-campo').value = ''; mostrar(e.message, 'error'); });
  });
  $('vr-pin-campo').addEventListener('keydown', function (ev) {
    if (ev.key === 'Enter') { ev.preventDefault(); $('vr-autorizar').click(); }
  });

  if (datos().orden && datos().remision && datos().proveedor) { validar(); }
})();
