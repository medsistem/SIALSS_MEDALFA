/* Generar Concentrado (generarConcentrado.jsp): fechas de entrega con requerimientos procesados; por fecha, ver el
   concentrado por clave, imprimir (PDF), exportar (Excel) o enviar por correo. Servlet: data-url (/GenerarConcentrado).
   Autor: sistemas_cedis. Actualizado: 21/12/2026. Sin dependencias (usa SialssTablaPaginada). */
(function () {
  'use strict';
  var yo = document.currentScript;
  var URL = yo.getAttribute('data-url');
  var TOKEN = yo.getAttribute('data-token');
  var $ = function (id) { return document.getElementById(id); };
  var miles = function (n) { return Number(n).toLocaleString('es-MX'); };
  var fechaEnvio = null;
  var renglones = [];

  function dma(iso) {
    var p = (iso || '').split('-');
    return p.length === 3 ? p[2] + '/' + p[1] + '/' + p[0] : iso;
  }

  function sinAcentos(t) {
    return String(t || '').normalize('NFD').replace(/[\u0300-\u036f]/g, '').toUpperCase();
  }

  function estado(texto, tipo) {
    var e = $('gc-estado');
    e.textContent = texto || '';
    e.className = 'sialss-mr__estado' + (tipo ? ' sialss-mr__estado--' + tipo : '');
  }

  function pedir(params, op) {
    return fetch(URL + (params ? '?' + params : ''), op || { credentials: 'same-origin' }).then(function (r) {
      return r.json().catch(function () { return {}; }).then(function (d) {
        if (!r.ok) { throw new Error(d.error || ('Error ' + r.status)); }
        return d;
      });
    });
  }

  function enlace(texto, href, etiqueta, nueva) {
    var a = document.createElement('a');
    a.className = 'sialss-boton sialss-pf__accion';
    a.href = href;
    a.textContent = texto;
    a.setAttribute('aria-label', etiqueta);
    if (nueva) { a.target = '_blank'; a.rel = 'noopener'; }
    return a;
  }

  function boton(texto, etiqueta, accion) {
    var b = document.createElement('button');
    b.type = 'button';
    b.className = 'sialss-boton sialss-pf__accion';
    b.textContent = texto;
    b.setAttribute('aria-label', etiqueta);
    b.addEventListener('click', accion);
    return b;
  }

  function pintarDetalle() {
    var q = sinAcentos($('gc-buscar').value.trim());
    var filas = !q ? renglones : renglones.filter(function (r) {
      return sinAcentos(r.clave + ' ' + r.descripcion).indexOf(q) >= 0;
    });
    var tbody = $('gc-renglones');
    if (!filas.length) {
      tbody.innerHTML = '<tr><td colspan="7" class="sialss-mr__vacio">Ninguna clave coincide con la búsqueda.</td></tr>';
      return;
    }
    SialssTablaPaginada.mostrar(tbody, filas, 7, function (r) {
      var falta = Math.max(0, r.requerido - r.existencia);
      return [r.clave, r.descripcion, r.presentacion, miles(r.unidades), miles(r.requerido), miles(r.existencia), miles(falta)];
    }, 0, function (tr, r) {
      for (var i = 3; i < 7; i++) { tr.children[i].className = 'sialss-pf__num'; }
      if (r.requerido > r.existencia) { tr.children[6].classList.add('sialss-pf__falta'); }
    });
  }

  function ver(f) {
    estado('Consultando el concentrado del ' + dma(f.fecha) + '…');
    pedir('accion=detalle&fecha=' + encodeURIComponent(f.fecha)).then(function (d) {
      renglones = d.renglones;
      $('gc-titulo-detalle').textContent = 'Concentrado · entrega ' + dma(f.fecha) + ' · ruta ' + f.ruta
        + ' (' + miles(renglones.length) + ' claves)';
      $('gc-buscar').value = '';
      $('gc-detalle').hidden = false;
      pintarDetalle();
      estado('');
      $('gc-detalle').scrollIntoView({ behavior: 'smooth', block: 'start' });
    }).catch(function (e) { estado(e.message, 'error'); });
  }

  function abrirEnvio(f) {
    fechaEnvio = f.fecha;
    $('gc-envio-titulo').textContent = 'Enviar concentrado · entrega ' + dma(f.fecha);
    $('gc-envio').hidden = false;
    $('gc-correos').focus();
  }

  function cargar() {
    estado('Consultando…');
    pedir('accion=fechas').then(function (d) {
      var tbody = $('gc-fechas');
      $('gc-total').textContent = '(' + miles(d.fechas.length) + ')';
      if (!d.fechas.length) {
        tbody.innerHTML = '<tr><td colspan="9" class="sialss-mr__vacio">No hay requerimientos procesados pendientes de remisionar. Procéselos en Procesar Farmacia.</td></tr>';
        estado('');
        return;
      }
      SialssTablaPaginada.mostrar(tbody, d.fechas, 9, function (f) {
        return [f.ruta, dma(f.fecha), miles(f.unidades), miles(f.claves), miles(f.piezas), '', '', '', ''];
      }, 0, function (tr, f) {
        var c = tr.children, q = 'fecha=' + encodeURIComponent(f.fecha), txt = ' del ' + dma(f.fecha);
        for (var i = 2; i < 5; i++) { c[i].className = 'sialss-pf__num'; }
        c[5].appendChild(boton('Ver', 'Ver el concentrado' + txt, function () { ver(f); }));
        c[6].appendChild(enlace('PDF', URL + '?accion=pdf&' + q, 'Imprimir el concentrado' + txt, true));
        c[7].appendChild(enlace('Excel', URL + '?accion=excel&' + q, 'Exportar el concentrado' + txt + ' a Excel'));
        c[8].appendChild(boton('Correo', 'Enviar por correo el concentrado' + txt, function () { abrirEnvio(f); }));
      });
      estado('');
    }).catch(function (e) { estado(e.message, 'error'); });
  }

  function enviar(ev) {
    ev.preventDefault();
    var correos = $('gc-correos').value.trim();
    if (!correos) { estado('Escriba al menos un correo.', 'error'); $('gc-correos').focus(); return; }
    $('gc-enviar').disabled = true;
    estado('Enviando…');
    pedir('', {
      method: 'POST', credentials: 'same-origin',
      headers: { 'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8', 'X-SIALSS-Token': TOKEN },
      body: 'accion=enviar&fecha=' + encodeURIComponent(fechaEnvio) + '&correos=' + encodeURIComponent(correos)
    }).then(function (d) {
      estado(d.mensaje, 'ok');
      $('gc-envio').hidden = true;
    }).catch(function (e) { estado(e.message, 'error'); })
      .then(function () { $('gc-enviar').disabled = false; });
  }

  document.addEventListener('DOMContentLoaded', function () {
    $('gc-actualizar').addEventListener('click', cargar);
    $('gc-buscar').addEventListener('input', pintarDetalle);
    $('gc-forma-envio').addEventListener('submit', enviar);
    $('gc-cancelar-envio').addEventListener('click', function () { $('gc-envio').hidden = true; });
    cargar();
  });
})();
