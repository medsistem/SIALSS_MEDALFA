/* Catálogo de ubicaciones (catalogoUbicaciones.jsp, servlet /CatalogoUbicaciones): lista con buscador y filtro de
   estatus (50 por página con js/sialss-tabla-paginada.js), alta y modificación. La clave no cambia al modificar.
   Sin dependencias. Autor: sistemas_cedis, 21/12/2026. */
(function () {
  'use strict';
  var guion = document.currentScript;
  var URL = guion.getAttribute('data-url');
  var TOKEN = guion.getAttribute('data-token');
  var $ = function (id) { return document.getElementById(id); };
  /* Renglón del servidor: [clave, descripción, cb, tipo, bodega, estatus, clasificación, sección, posición, nivel, letra, temporal] */
  var C = { clave: 0, desc: 1, cb: 2, tipo: 3, bodega: 4, estatus: 5, clas: 6, seccion: 7, posicion: 8, nivel: 9, letra: 10, temporal: 11 };
  var ubicaciones = [];
  var cat = { tipos: {}, bodegas: {}, estatus: {}, clasificaciones: {} };
  var editando = null;
  var resaltada = null;

  function estado(t, tipo) {
    var e = $('ub-estado');
    e.textContent = t || '';
    e.className = 'sialss-mr__estado' + (tipo ? ' sialss-mr__estado--' + tipo : '');
  }

  function normal(t) {
    return String(t == null ? '' : t).normalize('NFD').replace(/[\u0300-\u036f]/g, '').toUpperCase();
  }

  function nombre(mapa, id) { return mapa[id] != null ? mapa[id] : (id ? String(id) : ''); }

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

  function opciones(select, mapa, vacio) {
    select.textContent = '';
    if (vacio) {
      var v = document.createElement('option');
      v.value = ''; v.textContent = vacio;
      select.appendChild(v);
    }
    Object.keys(mapa).sort(function (a, b) { return a - b; }).forEach(function (k) {
      var o = document.createElement('option');
      o.value = k;
      o.textContent = k + ' - ' + mapa[k];
      select.appendChild(o);
    });
  }

  function pintar() {
    var q = normal($('ub-buscar').value.trim());
    var est = $('ub-filtro-estatus').value;
    var filas = ubicaciones.filter(function (u) {
      if (est !== '' && String(u[C.estatus]) !== est) { return false; }
      return !q || normal(u[C.clave]).indexOf(q) >= 0 || normal(u[C.desc]).indexOf(q) >= 0
        || normal(u[C.seccion]).indexOf(q) >= 0 || String(u[C.cb]) === q;
    });
    var total = ubicaciones.length;
    $('ub-total').textContent = (q || est !== '') ? '(' + filas.length.toLocaleString('es-MX') + ' de ' + total.toLocaleString('es-MX') + ')'
      : '(' + total.toLocaleString('es-MX') + ')';
    SialssTablaPaginada.mostrar($('ub-registros'), filas, 12, function (u) {
      return [u[C.clave], u[C.desc], u[C.cb], nombre(cat.tipos, u[C.tipo]), nombre(cat.bodegas, u[C.bodega]),
        nombre(cat.estatus, u[C.estatus]), nombre(cat.clasificaciones, u[C.clas]), u[C.seccion], u[C.letra], u[C.nivel],
        u[C.temporal] ? 'Sí' : 'No', ''];
    }, 0, function (tr, u) {
      var b = document.createElement('button');
      b.type = 'button';
      b.className = 'sialss-boton sialss-ub__modificar';
      b.textContent = 'Modificar';
      b.setAttribute('aria-label', 'Modificar la ubicación ' + u[C.clave]);
      b.addEventListener('click', function () { editar(u); });
      tr.lastChild.appendChild(b);
      if (u[C.estatus] === 0) { tr.classList.add('sialss-ub--suspendida'); }
      if (resaltada !== null && normal(u[C.clave]) === normal(resaltada)) { tr.classList.add('sialss-mr--cambio'); }
    });
    if (!filas.length) {
      $('ub-registros').querySelector('td').textContent = 'Ninguna ubicación coincide con la búsqueda.';
    }
  }

  function cargar() {
    return pedir().then(function (r) {
      cat.tipos = r.tipos || {}; cat.bodegas = r.bodegas || {}; cat.estatus = r.estatus || {};
      cat.clasificaciones = r.clasificaciones || {};
      opciones($('ub-tipo'), cat.tipos, 'Elija el tipo');
      opciones($('ub-bodega'), cat.bodegas, 'Elija la bodega');
      opciones($('ub-estatus'), cat.estatus);
      opciones($('ub-clasificacion'), cat.clasificaciones);
      opciones($('ub-filtro-estatus'), cat.estatus, 'Todos los estatus');
      ubicaciones = r.ubicaciones || [];
      nueva();
      pintar();
    }).catch(function (e) { estado(e.message, 'error'); });
  }

  function existente(clave) {
    var n = normal(clave.trim());
    return n ? ubicaciones.filter(function (u) { return normal(u[C.clave]) === n; })[0] : null;
  }

  /* Modo alta: formulario vacío con estatus NORMAL y clasificación Recibo. */
  function nueva() {
    editando = null;
    $('ub-forma').reset();
    $('ub-clave').readOnly = false;
    $('ub-estatus').value = '1';
    $('ub-clasificacion').value = '1';
    if (Object.keys(cat.bodegas).length === 1) { $('ub-bodega').value = Object.keys(cat.bodegas)[0]; }
    $('ub-titulo-forma').textContent = 'Nueva ubicación';
    $('ub-modo').hidden = true;
    $('ub-guardar').textContent = 'Dar de alta';
    $('ub-aviso').hidden = true;
  }

  function editar(u) {
    editando = u[C.clave];
    $('ub-clave').value = u[C.clave];
    $('ub-clave').readOnly = true;
    $('ub-descripcion').value = u[C.desc];
    $('ub-tipo').value = u[C.tipo] ? String(u[C.tipo]) : '';
    $('ub-bodega').value = u[C.bodega] ? String(u[C.bodega]) : '';
    $('ub-estatus').value = String(u[C.estatus]);
    $('ub-clasificacion').value = u[C.clas] ? String(u[C.clas]) : '1';
    $('ub-seccion').value = u[C.seccion];
    $('ub-letra').value = u[C.letra];
    $('ub-nivel').value = u[C.nivel];
    $('ub-posicion').value = u[C.posicion];
    $('ub-temporal').checked = !!u[C.temporal];
    $('ub-titulo-forma').textContent = 'Modificar ' + u[C.clave];
    $('ub-modo').textContent = 'Código de barras ' + u[C.cb] + '. La clave no se cambia. «Limpiar» regresa a dar de alta.';
    $('ub-modo').hidden = false;
    $('ub-guardar').textContent = 'Guardar cambios';
    $('ub-aviso').hidden = true;
    estado('');
    $('ub-descripcion').focus();
    $('ub-forma').scrollIntoView({ block: 'nearest' });
  }

  $('ub-buscar').addEventListener('input', pintar);
  $('ub-filtro-estatus').addEventListener('change', pintar);
  $('ub-nueva').addEventListener('click', function () { nueva(); estado(''); $('ub-clave').focus(); });

  /* Aviso mientras escribe la clave si ya existe (el servidor vuelve a revisar al guardar). */
  $('ub-clave').addEventListener('input', function () {
    if (editando !== null) { return; }
    var v = $('ub-clave').value;
    var ya = existente(v);
    var aviso = $('ub-aviso');
    var malos = /[^A-Za-z0-9_.\-]/.test(v);
    aviso.hidden = !ya && !malos;
    aviso.textContent = ya ? 'Ya existe la ubicación ' + ya[C.clave] + ' (' + ya[C.desc] + '). Elíjala en la lista para modificarla.'
      : malos ? 'Solo letras, números, guion (-), guion bajo (_) o punto, sin espacios ni acentos.' : '';
    if (v) { $('ub-buscar').value = v; pintar(); }
  });

  var salir = $('ub-salir');
  if (salir && window.opener && !window.opener.closed) {
    $('ub-salir-texto').textContent = 'Cerrar ventana';
    salir.addEventListener('click', function (ev) { ev.preventDefault(); window.close(); });
  }

  $('ub-forma').addEventListener('submit', function (ev) {
    ev.preventDefault();
    var clave = $('ub-clave').value.trim();
    if (!clave) { estado('Escriba la clave de la ubicación.', 'error'); $('ub-clave').focus(); return; }
    if (!$('ub-tipo').value) { estado('Elija el tipo de ubicación.', 'error'); $('ub-tipo').focus(); return; }
    if (!$('ub-bodega').value) { estado('Elija la bodega.', 'error'); $('ub-bodega').focus(); return; }
    var datos = {
      accion: editando === null ? 'alta' : 'modificar', clave: clave, descripcion: $('ub-descripcion').value,
      tipo: $('ub-tipo').value, bodega: $('ub-bodega').value, estatus: $('ub-estatus').value,
      clasificacion: $('ub-clasificacion').value, seccion: $('ub-seccion').value, letra: $('ub-letra').value,
      nivel: $('ub-nivel').value, posicion: $('ub-posicion').value, temporal: $('ub-temporal').checked ? 'SI' : 'NO'
    };
    var b = $('ub-guardar');
    b.disabled = true;
    estado('Guardando…');
    pedir({
      method: 'POST',
      headers: { 'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8', 'X-SIALSS-Token': TOKEN },
      body: new URLSearchParams(datos).toString()
    }).then(function (r) {
      ubicaciones = r.ubicaciones || ubicaciones;
      resaltada = r.clave || clave;
      var u = existente(resaltada);
      $('ub-buscar').value = resaltada;
      $('ub-filtro-estatus').value = '';
      if (datos.accion === 'alta') { nueva(); } else if (u) { editar(u); }
      pintar();
      estado(r.mensaje, 'ok');
    }).catch(function (e) {
      estado(e.message, 'error');
      if (e.datos && e.datos.existente) { $('ub-buscar').value = e.datos.existente; pintar(); }
    }).then(function () { b.disabled = false; });
  });

  cargar();
})();
