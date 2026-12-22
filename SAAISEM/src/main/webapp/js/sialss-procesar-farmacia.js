/* Procesar Farmacia (procesarFarmacia.jsp): lista de requerimientos por unidad, fecha de entrega y tipo de insumo,
   descarga del detalle y Procesar (CARGADO XLX / RECIBIDO → PROCESADO). Servlet: data-url (/ProcesarFarmacia).
   Autor: sistemas_cedis. Actualizado: 21/12/2026. Sin dependencias (usa SialssTablaPaginada). */
(function () {
  'use strict';
  var yo = document.currentScript;
  var URL = yo.getAttribute('data-url');
  var TOKEN = yo.getAttribute('data-token');
  var $ = function (id) { return document.getElementById(id); };
  var miles = function (n) { return Number(n).toLocaleString('es-MX'); };
  var cuantos = function (n, uno, varios) { return miles(n) + ' ' + (Number(n) === 1 ? uno : varios); };
  var COLUMNAS = 12;
  var pendiente = null;

  function dma(iso) {
    if (!iso) { return ''; }
    var p = iso.split('-');
    return p.length === 3 ? p[2] + '/' + p[1] + '/' + p[0] : iso;
  }

  function estado(texto, tipo) {
    var e = $('pf-estado');
    e.textContent = texto || '';
    e.className = 'sialss-mr__estado' + (tipo ? ' sialss-mr__estado--' + tipo : '');
  }

  function pedir(params, op) {
    var url = URL + (params ? '?' + params : '');
    return fetch(url, op || { credentials: 'same-origin' }).then(function (r) {
      return r.json().catch(function () { return {}; }).then(function (d) {
        if (!r.ok) { throw new Error(d.error || ('Error ' + r.status)); }
        return d;
      });
    });
  }

  function chip(texto, clase) {
    var s = document.createElement('span');
    s.className = 'sialss-pf__chip' + (clase ? ' sialss-pf__chip--' + clase : '');
    s.textContent = texto;
    return s;
  }

  function parametrosGrupo(g) {
    return 'unidad=' + encodeURIComponent(g.unidad) + '&entrega=' + encodeURIComponent(g.fechaEntrega)
      + '&estatus=' + g.estatus + '&tipoMed=' + g.tipoMed;
  }

  function pintar(grupos, tope, maximo) {
    $('pf-total').textContent = '(' + miles(grupos.length) + ')';
    var tbody = $('pf-registros');
    if (!grupos.length) {
      tbody.innerHTML = '<tr><td colspan="' + COLUMNAS + '" class="sialss-mr__vacio">No hay requerimientos con estos filtros.</td></tr>';
      var nav = tbody.closest('.sialss-mr__desplaza').nextElementSibling;
      if (nav && nav.classList.contains('sialss-paginas')) { nav.hidden = true; }
      return;
    }
    SialssTablaPaginada.mostrar(tbody, grupos, COLUMNAS, function (g) {
      return [g.unidad, g.nombre, g.tipoUnidad, '', dma(g.fechaCarga), miles(g.claves), miles(g.piezas),
        dma(g.fechaEntrega), '', g.tipoReqTexto, '', ''];
    }, 0, function (tr, g) {
      var c = tr.children;
      c[3].textContent = '';
      c[3].appendChild(chip(g.estatusTexto, g.procesable ? 'pendiente' : (g.estatus === 0 ? 'procesado' : '')));
      c[5].className = c[6].className = 'sialss-pf__num';
      c[8].textContent = '';
      c[8].appendChild(chip(g.tipoMedTexto, g.tipoMed === 4 ? 'controlado' : ''));
      var a = document.createElement('a');
      a.className = 'sialss-boton sialss-pf__accion';
      a.href = URL + '?accion=excel&' + parametrosGrupo(g);
      a.textContent = 'Excel';
      a.setAttribute('aria-label', 'Descargar el requerimiento de ' + g.unidad + ' con entrega ' + dma(g.fechaEntrega));
      c[10].textContent = '';
      c[10].appendChild(a);
      c[11].textContent = '';
      if (g.procesable) {
        var b = document.createElement('button');
        b.type = 'button';
        b.className = 'sialss-boton sialss-boton--primario sialss-pf__accion';
        b.textContent = 'Procesar';
        b.setAttribute('aria-label', 'Procesar el requerimiento de ' + g.unidad + ' con entrega ' + dma(g.fechaEntrega));
        b.addEventListener('click', function () { confirmar(g, tr); });
        c[11].appendChild(b);
      } else {
        c[11].textContent = '—';
      }
    });
  }

  function filtros() {
    var f = new URLSearchParams();
    f.set('accion', 'lista');
    ['estatus', 'unidad', 'entrega1', 'entrega2', 'carga1', 'carga2'].forEach(function (k) {
      var v = $('pf-' + k).value;
      if (v) { f.set(k, v); }
    });
    return f.toString();
  }

  /* aviso: mensaje que se deja en la línea de estado al terminar (p. ej. el resultado de Procesar). */
  function cargar(aviso) {
    var e1 = $('pf-entrega1').value, e2 = $('pf-entrega2').value, c1 = $('pf-carga1').value, c2 = $('pf-carga2').value;
    if (!!e1 !== !!e2 || !!c1 !== !!c2) {
      estado('Indique las dos fechas del rango (desde y hasta) o déjelas vacías.', 'error');
      return;
    }
    estado('Consultando…');
    $('pf-mostrar').disabled = true;
    pedir(filtros()).then(function (d) {
      pintar(d.grupos, d.tope, d.maximo);
      if (d.tope) {
        estado((aviso ? aviso + ' ' : '') + 'Se muestran los primeros ' + miles(d.maximo) + ' grupos: reduzca los filtros para ver el resto.', 'aviso');
      } else {
        estado(aviso || '', aviso ? 'ok' : '');
      }
    }).catch(function (e) {
      estado(e.message, 'error');
    }).then(function () { $('pf-mostrar').disabled = false; });
  }

  function confirmar(g, tr) {
    pendiente = { g: g, tr: tr };
    $('pf-modal-texto').textContent = 'Unidad ' + g.unidad + ' · ' + g.nombre + '. Entrega ' + dma(g.fechaEntrega)
      + ', insumo ' + g.tipoMedTexto + ', ' + cuantos(g.claves, 'clave', 'claves') + ' y ' + cuantos(g.piezas, 'pieza', 'piezas') + ' (' + g.estatusTexto + ').';
    $('pf-modal').hidden = false;
    $('pf-modal-si').focus();
  }

  function cerrar() {
    $('pf-modal').hidden = true;
    if (pendiente && pendiente.tr) {
      var b = pendiente.tr.querySelector('button');
      if (b) { b.focus(); }
    }
    pendiente = null;
  }

  function procesar() {
    if (!pendiente) { return; }
    var g = pendiente.g;
    $('pf-modal-si').disabled = true;
    pedir('', {
      method: 'POST', credentials: 'same-origin',
      headers: { 'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8', 'X-SIALSS-Token': TOKEN },
      body: 'accion=procesar&' + parametrosGrupo(g)
    }).then(function (d) {
      cerrar();
      cargar(d.mensaje);
    }).catch(function (e) {
      cerrar();
      estado(e.message, 'error');
    }).then(function () { $('pf-modal-si').disabled = false; });
  }

  document.addEventListener('DOMContentLoaded', function () {
    pedir('accion=unidades').then(function (d) {
      var sel = $('pf-unidad');
      d.unidades.forEach(function (u) {
        var o = document.createElement('option');
        o.value = u[0];
        o.textContent = u[0] + ' - ' + u[1];
        sel.appendChild(o);
      });
    }).catch(function (e) { estado(e.message, 'error'); });
    $('pf-filtros').addEventListener('submit', function (ev) { ev.preventDefault(); cargar(); });
    $('pf-limpiar').addEventListener('click', function () {
      $('pf-filtros').reset();
      cargar();
    });
    $('pf-modal-si').addEventListener('click', procesar);
    $('pf-modal-no').addEventListener('click', cerrar);
    $('pf-modal-x').addEventListener('click', cerrar);
    $('pf-modal').addEventListener('click', function (ev) { if (ev.target === $('pf-modal')) { cerrar(); } });
    document.addEventListener('keydown', function (ev) { if (ev.key === 'Escape' && !$('pf-modal').hidden) { cerrar(); } });
    cargar();
  });
})();
