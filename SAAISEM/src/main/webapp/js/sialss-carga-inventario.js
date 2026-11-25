/* Carga de inventario (CargaInventarioExcel.jsp). Sin dependencias. Servlet /CargaInventarioExcel. */
(function () {
  'use strict';
  var CTX = document.currentScript.getAttribute('data-ctx');
  var $ = function (id) { return document.getElementById(id); };
  var token = null;

  function estado(t, tipo) {
    var e = $('ci-estado');
    e.textContent = t || '';
    e.className = 'sialss-mr__estado' + (tipo ? ' sialss-mr__estado--' + tipo : '');
  }

  function enviar(datos) {
    return fetch(CTX + '/CargaInventarioExcel', {
      method: 'POST', body: datos, credentials: 'same-origin',
      headers: { 'Accept': 'application/json', 'X-Requested-With': 'XMLHttpRequest' }
    }).then(function (r) {
      return r.json().catch(function () { return {}; }).then(function (j) {
        if (!r.ok) { var e = new Error(j.error || 'No se pudo completar (' + r.status + ').'); e.datos = j; throw e; }
        return j;
      });
    });
  }

  function cuantos(n, uno, varios) { return n + ' ' + (n === 1 ? uno : varios); }

  /* Capa de bloqueo mientras se revisa o se guarda (tapa la pantalla). */
  function bloqueo(mostrar) {
    var e = $('ci-cargando');
    if (e) { e.hidden = !mostrar; }
  }

  /* Modal con el resultado de la carga. */
  function cerrarModal() {
    var m = $('ci-modal');
    if (m) { m.hidden = true; }
  }

  function modal(titulo, texto, tipo) {
    var m = $('ci-modal');
    if (!m) { return; }
    $('ci-modal-titulo').textContent = titulo;
    $('ci-modal-texto').textContent = texto;
    m.className = 'sialss-modal' + (tipo ? ' sialss-modal--' + tipo : '');
    m.hidden = false;
    var b = $('ci-modal-aceptar');
    if (b) { b.focus(); }
  }

  /* Fila de detalle: si el texto empieza con "Renglón N:", el renglón sale como etiqueta resaltada. */
  function fila(texto) {
    var li = document.createElement('li');
    var m = /^(Renglón\s+\S+):\s*([\s\S]+)$/.exec(texto);
    if (m) {
      var etq = document.createElement('span');
      etq.className = 'sialss-captura__renglon';
      etq.textContent = m[1];
      li.appendChild(etq);
      li.appendChild(document.createTextNode(m[2]));
    } else {
      li.textContent = texto;
    }
    return li;
  }

  function mostrarErrores(lista, total) {
    var ul = $('ci-errores');
    ul.textContent = '';
    lista.forEach(function (t) { ul.appendChild(fila(t)); });
    if (total > lista.length) {
      var li = document.createElement('li'); li.textContent = '… y ' + (total - lista.length) + ' errores más.'; ul.appendChild(li);
    }
    ul.hidden = !lista.length;
  }

  /* Lotes repetidos que no se suben: aviso aparte (no es error), con la lista plegada. */
  function mostrarOmitidos(lista, total) {
    var caja = $('ci-omitidos');
    caja.hidden = !total;
    if (!total) { return; }
    $('ci-omitidos-titulo').textContent = (total === 1 ? 'Se omite ' : 'Se omiten ') + cuantos(total, 'renglón repetido', 'renglones repetidos')
      + ' (lote con existencia en esa ubicación o repetido en el archivo). Ver la lista';
    var ul = $('ci-omitidos-lista');
    ul.textContent = '';
    (lista || []).forEach(function (t) { ul.appendChild(fila(t)); });
    if (total > (lista || []).length) {
      var li = document.createElement('li'); li.textContent = '… y ' + (total - lista.length) + ' más.'; ul.appendChild(li);
    }
    caja.open = false;
  }

  /* 50 renglones por página con desplazamiento (js/sialss-tabla-paginada.js). */
  function mostrarMuestra(filas, maximo) {
    SialssTablaPaginada.mostrar($('ci-muestra'), filas, 9, function (x) {
      return [x.renglon, x.clave, x.descripcion, x.lote, x.caducidad, x.cantidad, x.ubicacion, x.proyecto, x.tarima];
    }, maximo);
  }

  function reiniciar() {
    token = null;
    $('ci-confirmar').hidden = true;
    $('ci-cancelar').hidden = true;
    $('ci-contrasena').value = '';
  }

  /* Deja la pantalla como al entrar: sin archivo, sin mensajes, sin vista previa. */
  function limpiar() {
    reiniciar();
    $('ci-archivo').value = '';
    mostrarErrores([], 0);
    mostrarOmitidos([], 0);
    cerrarModal();
    $('ci-muestra').innerHTML = '<tr><td colspan="9" class="sialss-mr__vacio">Sube un archivo y pulsa "Revisar archivo".</td></tr>';
    estado('');
    $('ci-archivo').focus();
  }

  $('ci-revisar').addEventListener('click', function () {
    var archivo = $('ci-archivo').files[0];
    if (!archivo) { estado('Elige el archivo de Excel.', 'error'); return; }
    if (archivo.size === 0) { estado('El archivo ' + archivo.name + ' está vacío (0 bytes). Elige el Excel con tus datos.', 'error'); return; }
    reiniciar();
    mostrarErrores([], 0);
    mostrarOmitidos([], 0);
    var datos = new FormData();
    datos.append('accion', 'revisar');
    datos.append('archivo', archivo);
    var b = this;
    b.disabled = true;
    bloqueo(true);
    estado('Revisando el archivo…');
    enviar(datos).then(function (r) {
      mostrarErrores(r.errores, r.totalErrores);
      mostrarOmitidos(r.omitidos, r.totalOmitidos || 0);
      mostrarMuestra(r.muestra, r.muestraMaxima);
      var omit = r.totalOmitidos ? (r.totalOmitidos === 1 ? ' Se omite ' : ' Se omiten ') + cuantos(r.totalOmitidos, 'renglón repetido', 'renglones repetidos') + '.' : '';
      if (r.sinNuevos) {
        estado('No hay lotes nuevos: ' + (r.totalOmitidos === 1 ? 'el renglón ya tiene existencia o se repite.'
          : 'los ' + r.totalOmitidos + ' renglones ya tienen existencia o se repiten.') + ' No se guardó nada.', 'aviso');
      } else if (r.valida) {
        token = r.token;
        $('ci-resumen').textContent = cuantos(r.renglones, 'renglón nuevo', 'renglones nuevos') + ', ' + cuantos(r.piezas, 'pieza', 'piezas') + '.' + omit;
        $('ci-confirmar').hidden = false;
        $('ci-cancelar').hidden = false;
        estado('El archivo está correcto: ' + cuantos(r.renglones, 'renglón nuevo', 'renglones nuevos') + ' y ' + cuantos(r.piezas, 'pieza', 'piezas')
          + '.' + omit + ' Confirma con tu contraseña para guardar.', 'ok');
        $('ci-contrasena').focus();
      } else if (r.totalErrores) {
        estado('El archivo tiene ' + cuantos(r.totalErrores, 'error', 'errores') + '. Corrígelo y vuelve a subirlo; no se guardó nada.', 'error');
      } else {
        estado('El archivo no tiene renglones para cargar.', 'error');
      }
    }).catch(function (e) { estado(e.message, 'error'); }).then(function () { b.disabled = false; bloqueo(false); });
  });

  $('ci-confirmar').addEventListener('submit', function (ev) {
    ev.preventDefault();
    var pass = $('ci-contrasena').value;
    if (!pass) { estado('Escribe tu contraseña para confirmar.', 'error'); return; }
    var datos = new URLSearchParams();
    datos.set('accion', 'confirmar');
    datos.set('token', token || '');
    datos.set('contrasena', pass);
    $('ci-contrasena').value = '';
    var b = $('ci-aplicar');
    b.disabled = true;
    bloqueo(true);
    estado('Guardando la carga…');
    enviar(datos).then(function (r) {
      reiniciar();
      $('ci-archivo').value = '';
      estado('Carga guardada.', 'ok');
      modal('Carga guardada', 'Carga guardada con el documento ' + r.documento + ': ' + cuantos(r.piezas, 'pieza', 'piezas') + ', '
        + cuantos(r.lotesNuevos, 'renglón nuevo', 'renglones nuevos') + ' y ' + cuantos(r.lotesSumados, 'sumado', 'sumados')
        + ' a renglones que ya estaban en esa ubicación (usuario ' + r.usuario + ').'
        + (r.omitidos ? (r.omitidos === 1 ? ' No se cargó ' : ' No se cargaron ') + cuantos(r.omitidos, 'renglón repetido', 'renglones repetidos') + '.' : ''), 'ok');
    }).catch(function (e) {
      if (e.datos && e.datos.cancelada) { reiniciar(); }
      estado(e.message, 'error');
      if (!$('ci-confirmar').hidden) { $('ci-contrasena').focus(); }
    }).then(function () { b.disabled = false; bloqueo(false); });
  });

  $('ci-cancelar').addEventListener('click', function () {
    var datos = new URLSearchParams();
    datos.set('accion', 'cancelar');
    enviar(datos).catch(function () { /* nada que deshacer */ });
    reiniciar();
    estado('Carga cancelada; no se guardó nada.');
  });

  $('ci-limpiar').addEventListener('click', limpiar);

  /* Cerrar el modal: botón Aceptar, la "×", el fondo o la tecla Esc. */
  $('ci-modal-aceptar').addEventListener('click', cerrarModal);
  $('ci-modal-x').addEventListener('click', cerrarModal);
  $('ci-modal').addEventListener('click', function (ev) { if (ev.target === this) { cerrarModal(); } });
  document.addEventListener('keydown', function (ev) {
    if (ev.key === 'Escape' && !$('ci-modal').hidden) { cerrarModal(); }
  });
})();
