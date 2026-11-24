/* Dashboard de entradas y de salidas del almacén (jspf/tableroAlmacen.jspf). Datos: /TableroAlmacen (JSON).
   Gráficas en SVG propio (sin librerías): columnas por día o mes y barras horizontales con su valor escrito.
   Una sola serie por gráfica, un solo color (--s-turquesa-osc); el texto va en los colores de texto. */
(function () {
  'use strict';
  var raiz = document.getElementById('tb');
  if (!raiz) { return; }
  var CTX = raiz.getAttribute('data-ctx') || '';
  var TIPO = raiz.getAttribute('data-tipo');
  var ENTRADAS = TIPO === 'entradas';
  var $ = function (id) { return document.getElementById(id); };
  var SVG = 'http://www.w3.org/2000/svg';
  var ultimo = null;

  var nf = new Intl.NumberFormat('es-MX');
  var mf = new Intl.NumberFormat('es-MX', { style: 'currency', currency: 'MXN', maximumFractionDigits: 0 });
  var MESES = ['ene', 'feb', 'mar', 'abr', 'may', 'jun', 'jul', 'ago', 'sep', 'oct', 'nov', 'dic'];
  function compacto(n) {
    var a = Math.abs(n);
    if (a >= 1e6) { return (n / 1e6).toLocaleString('es-MX', { maximumFractionDigits: 1 }) + ' M'; }
    if (a >= 1e4) { return (n / 1e3).toLocaleString('es-MX', { maximumFractionDigits: 0 }) + ' mil'; }
    return nf.format(n);
  }
  function fechaCorta(p) { // "2026-11-05" -> "5 nov"; "2026-11" -> "nov 2026"
    var x = p.split('-');
    return x.length === 3 ? parseInt(x[2], 10) + ' ' + MESES[parseInt(x[1], 10) - 1] : MESES[parseInt(x[1], 10) - 1] + ' ' + x[0];
  }
  function fechaLarga(p) {
    var x = p.split('-');
    return x.length === 3 ? parseInt(x[2], 10) + ' ' + MESES[parseInt(x[1], 10) - 1] + ' ' + x[0] : MESES[parseInt(x[1], 10) - 1] + ' ' + x[0];
  }
  function el(tag, texto, clase) {
    var n = document.createElement(tag);
    if (texto != null) { n.textContent = texto; }
    if (clase) { n.className = clase; }
    return n;
  }
  function s(tag, attrs) {
    var n = document.createElementNS(SVG, tag);
    Object.keys(attrs || {}).forEach(function (k) { n.setAttribute(k, attrs[k]); });
    return n;
  }
  function estado(t, tipo) {
    var e = $('tb-estado');
    e.textContent = t || '';
    e.className = 'sialss-mr__estado' + (tipo ? ' sialss-mr__estado--' + tipo : '');
  }
  function iso(d) { var x = new Date(d); x.setMinutes(x.getMinutes() - x.getTimezoneOffset()); return x.toISOString().slice(0, 10); }

  /* ---- Tooltip ---- */
  var tip = $('tb-tip');
  function mostrarTip(ev, lineas) {
    tip.innerHTML = '';
    lineas.forEach(function (l, i) { tip.appendChild(el(i === 0 ? 'strong' : 'span', l)); });
    tip.hidden = false;
    var r = raiz.getBoundingClientRect(), w = tip.offsetWidth, h = tip.offsetHeight;
    var x = ev.clientX - r.left + 12, y = ev.clientY - r.top - h - 10;
    if (x + w > r.width) { x = ev.clientX - r.left - w - 12; }
    if (y < 0) { y = ev.clientY - r.top + 16; }
    tip.style.left = Math.max(0, x) + 'px';
    tip.style.top = y + 'px';
  }
  function ocultarTip() { tip.hidden = true; }

  /* ---- Indicadores ---- */
  function cambio(actual, anterior) {
    if (!anterior) { return actual ? { texto: 'sin datos en el periodo anterior', clase: '' } : { texto: 'igual que el periodo anterior', clase: '' }; }
    var p = (actual - anterior) / anterior * 100;
    if (Math.abs(p) < 0.5) { return { texto: 'igual que el periodo anterior', clase: '' }; }
    return { texto: (p > 0 ? '▲ ' : '▼ ') + Math.abs(p).toLocaleString('es-MX', { maximumFractionDigits: p > -10 && p < 10 ? 1 : 0 }) + ' % vs. periodo anterior',
      clase: p > 0 ? 'sialss-tablero__cambio--sube' : 'sialss-tablero__cambio--baja' };
  }
  function kpis(d) {
    var c = $('tb-kpis'), r = d.resumen, a = d.anterior;
    c.innerHTML = '';
    var lista = [
      ['Piezas', r.piezas, a.piezas, nf.format(r.piezas)],
      ['Movimientos', r.movimientos, a.movimientos, nf.format(r.movimientos)],
      ['Claves distintas', r.claves, a.claves, nf.format(r.claves)]
    ];
    if (ENTRADAS) { lista.push(['Importe', r.importe, a.importe, mf.format(r.importe)]); }
    else { lista.push(['Documentos', r.documentos, a.documentos, nf.format(r.documentos)]); }
    lista.forEach(function (k) {
      var t = el('div', null, 'sialss-tablero__kpi');
      t.appendChild(el('span', k[0], 'sialss-tablero__kpi-nombre'));
      t.appendChild(el('span', k[3], 'sialss-tablero__kpi-valor'));
      var ch = cambio(k[1], k[2]);
      var x = el('span', ch.texto, 'sialss-tablero__cambio ' + ch.clase);
      x.title = 'Periodo anterior (' + fechaLarga(a.desde) + ' a ' + fechaLarga(a.hasta) + '): ' + (k[0] === 'Importe' ? mf.format(k[2]) : nf.format(k[2]));
      t.appendChild(x);
      c.appendChild(t);
    });
  }

  /* ---- Columnas por periodo (rellena los días o meses sin movimientos con 0) ---- */
  function periodos(d) {
    var r = [], x = new Date(d.desde + 'T00:00:00'), fin = new Date(d.hasta + 'T00:00:00');
    if (d.porMes) {
      x.setDate(1);
      while (x <= fin) { r.push(x.getFullYear() + '-' + String(x.getMonth() + 1).padStart(2, '0')); x.setMonth(x.getMonth() + 1); }
    } else {
      while (x <= fin) { r.push(iso(x)); x.setDate(x.getDate() + 1); }
    }
    return r;
  }
  function escala(max) { // tope "redondo" y 4 marcas
    if (max <= 0) { return { tope: 4, paso: 1 }; }
    var bruto = max / 4, pot = Math.pow(10, Math.floor(Math.log10(bruto))), n = bruto / pot;
    var paso = (n <= 1 ? 1 : n <= 2 ? 2 : n <= 2.5 ? 2.5 : n <= 5 ? 5 : 10) * pot;
    return { tope: paso * 4, paso: paso };
  }
  function serie(d) {
    var cont = $('tb-serie');
    cont.innerHTML = '';
    $('tb-serie-titulo').textContent = 'Piezas por ' + (d.porMes ? 'mes' : 'día');
    var porPeriodo = {};
    d.serie.forEach(function (x) { porPeriodo[x.periodo] = x; });
    var datos = periodos(d).map(function (p) { return porPeriodo[p] || { periodo: p, piezas: 0, movimientos: 0, importe: 0 }; });
    if (!d.serie.length) { cont.appendChild(el('p', 'Sin movimientos en el periodo.', 'sialss-tablero__vacio')); tablaSerie(datos); return; }
    var W = Math.max(cont.clientWidth, 300), H = 260, m = { t: 12, r: 8, b: 28, l: 56 };
    var iw = W - m.l - m.r, ih = H - m.t - m.b;
    var max = Math.max.apply(null, datos.map(function (x) { return x.piezas; }));
    var e = escala(max);
    var svg = s('svg', { viewBox: '0 0 ' + W + ' ' + H, width: '100%', height: H, role: 'img',
      'aria-label': 'Piezas por ' + (d.porMes ? 'mes' : 'día') + ', máximo ' + nf.format(max) });
    for (var v = 0; v <= e.tope + 1e-9; v += e.paso) {
      var y = m.t + ih - v / e.tope * ih;
      svg.appendChild(s('line', { x1: m.l, x2: W - m.r, y1: y, y2: y, class: v === 0 ? 'sialss-tablero__base' : 'sialss-tablero__rejilla-linea' }));
      var t = s('text', { x: m.l - 8, y: y + 4, 'text-anchor': 'end', class: 'sialss-tablero__eje' });
      t.textContent = compacto(v);
      svg.appendChild(t);
    }
    var banda = iw / datos.length, ancho = Math.max(2, Math.min(28, banda - 2));
    var cada = Math.ceil(datos.length / Math.max(1, Math.floor(iw / 64)));
    datos.forEach(function (x, i) {
      var cx = m.l + banda * i + banda / 2;
      var h = x.piezas / e.tope * ih;
      if (h > 0) {
        var r = Math.min(4, ancho / 2, h);
        var x0 = cx - ancho / 2, y0 = m.t + ih - h, yb = m.t + ih;
        // Solo el extremo de datos (arriba) va redondeado; la base queda recta sobre el eje.
        svg.appendChild(s('path', { class: 'sialss-tablero__barra', d: 'M' + x0 + ',' + yb + 'V' + (y0 + r) + 'Q' + x0 + ',' + y0 + ' ' + (x0 + r) + ',' + y0
          + 'H' + (x0 + ancho - r) + 'Q' + (x0 + ancho) + ',' + y0 + ' ' + (x0 + ancho) + ',' + (y0 + r) + 'V' + yb + 'Z' }));
      }
      if (i % cada === 0) {
        var t2 = s('text', { x: cx, y: H - 8, 'text-anchor': 'middle', class: 'sialss-tablero__eje' });
        t2.textContent = fechaCorta(x.periodo);
        svg.appendChild(t2);
      }
      // Zona de hover de toda la banda (más grande que la barra).
      var zona = s('rect', { x: m.l + banda * i, y: m.t, width: banda, height: ih, class: 'sialss-tablero__zona' });
      zona.addEventListener('mousemove', function (ev) {
        zona.classList.add('sialss-tablero__zona--activa');
        var l = [fechaLarga(x.periodo), nf.format(x.piezas) + ' piezas', nf.format(x.movimientos) + ' movimientos'];
        if (ENTRADAS && x.importe) { l.push(mf.format(x.importe)); }
        mostrarTip(ev, l);
      });
      zona.addEventListener('mouseleave', function () { zona.classList.remove('sialss-tablero__zona--activa'); ocultarTip(); });
      svg.appendChild(zona);
    });
    cont.appendChild(svg);
    tablaSerie(datos);
  }
  function tablaSerie(datos) {
    var t = el('table', null, 'sialss-mr__tabla');
    var cab = el('tr');
    ['Periodo', 'Piezas', 'Movimientos'].concat(ENTRADAS ? ['Importe'] : []).forEach(function (h, i) {
      var th = el('th', h, i ? 'sialss-num' : null); th.scope = 'col'; cab.appendChild(th);
    });
    var th = el('thead'); th.appendChild(cab); t.appendChild(th);
    var tb = el('tbody');
    datos.filter(function (x) { return x.movimientos; }).forEach(function (x) {
      var tr = el('tr');
      tr.appendChild(el('td', fechaLarga(x.periodo)));
      tr.appendChild(el('td', nf.format(x.piezas), 'sialss-num'));
      tr.appendChild(el('td', nf.format(x.movimientos), 'sialss-num'));
      if (ENTRADAS) { tr.appendChild(el('td', mf.format(x.importe), 'sialss-num')); }
      tb.appendChild(tr);
    });
    t.appendChild(tb);
    var c = $('tb-serie-tabla'); c.innerHTML = ''; c.appendChild(t);
  }

  /* ---- Barras horizontales (ranking) con el valor escrito ---- */
  function barras(id, lista, opciones) {
    var c = $(id);
    if (!c) { return; }
    c.innerHTML = '';
    if (!lista || !lista.length) { c.appendChild(el('p', 'Sin movimientos en el periodo.', 'sialss-tablero__vacio')); return; }
    var medida = opciones.medida || 'piezas';
    var max = Math.max.apply(null, lista.map(function (x) { return x[medida]; })) || 1;
    var ol = el('ol', null, 'sialss-tablero__barras');
    lista.forEach(function (x) {
      var li = el('li');
      var nombre = opciones.nombre ? opciones.nombre(x) : x.nombre;
      var cab = el('div', null, 'sialss-tablero__barras-cabeza');
      var n = el('span', nombre, 'sialss-tablero__barras-nombre');
      n.title = nombre;
      cab.appendChild(n);
      cab.appendChild(el('span', medida === 'movimientos' ? nf.format(x.movimientos) + ' mov.' : nf.format(x.piezas), 'sialss-tablero__barras-valor'));
      li.appendChild(cab);
      var pista = el('div', null, 'sialss-tablero__pista');
      var b = el('div', null, 'sialss-tablero__relleno');
      b.style.width = Math.max(0.5, x[medida] / max * 100) + '%';
      pista.appendChild(b);
      li.appendChild(pista);
      li.addEventListener('mousemove', function (ev) {
        var l = [nombre, nf.format(x.piezas) + ' piezas', nf.format(x.movimientos) + ' movimientos'];
        if (ENTRADAS && x.importe) { l.push(mf.format(x.importe)); }
        mostrarTip(ev, l);
      });
      li.addEventListener('mouseleave', ocultarTip);
      ol.appendChild(li);
    });
    c.appendChild(ol);
  }

  /* ---- Últimos movimientos ---- */
  function recientes(d) {
    var tb = $('tb-recientes');
    tb.innerHTML = '';
    var cols = ENTRADAS ? 10 : 9;
    if (!d.recientes.length) {
      var tr0 = el('tr'), td0 = el('td', 'Sin movimientos en el periodo.', 'sialss-mr__vacio');
      td0.colSpan = cols; tr0.appendChild(td0); tb.appendChild(tr0);
      return;
    }
    d.recientes.forEach(function (x) {
      var tr = el('tr');
      tr.appendChild(el('td', x.fecha.split('-').reverse().join('/') + (x.hora ? ' ' + x.hora : '')));
      var con = el('td', x.concepto + ' ' + x.nombreConcepto);
      tr.appendChild(con);
      tr.appendChild(el('td', x.clave));
      tr.appendChild(el('td', x.descripcion));
      tr.appendChild(el('td', x.lote));
      tr.appendChild(el('td', nf.format(x.piezas), 'sialss-num'));
      if (ENTRADAS) { tr.appendChild(el('td', mf.format(x.importe), 'sialss-num')); }
      tr.appendChild(el('td', x.documento));
      tr.appendChild(el('td', x.ubicacion));
      tr.appendChild(el('td', x.usuario));
      tb.appendChild(tr);
    });
  }
  function descargar() {
    if (!ultimo) { return; }
    var cab = ['Fecha', 'Hora', 'Concepto', 'Descripción del concepto', 'Clave', 'Descripción', 'Lote', 'Piezas']
      .concat(ENTRADAS ? ['Importe'] : []).concat(['Documento', 'Ubicación', 'Usuario']);
    var q = function (v) { v = v == null ? '' : String(v); return /[",\n]/.test(v) ? '"' + v.replace(/"/g, '""') + '"' : v; };
    var filas = ultimo.recientes.map(function (x) {
      return [x.fecha, x.hora, x.concepto, x.nombreConcepto, x.clave, x.descripcion, x.lote, x.piezas]
        .concat(ENTRADAS ? [x.importe] : []).concat([x.documento, x.ubicacion, x.usuario]).map(q).join(',');
    });
    var blob = new Blob(['﻿' + [cab.join(',')].concat(filas).join('\r\n')], { type: 'text/csv;charset=utf-8' });
    var a = document.createElement('a');
    a.href = URL.createObjectURL(blob);
    a.download = 'dashboard-' + TIPO + '-' + ultimo.desde + '-a-' + ultimo.hasta + '.csv';
    document.body.appendChild(a); a.click(); a.remove();
    setTimeout(function () { URL.revokeObjectURL(a.href); }, 1000);
  }

  /* ---- Carga ---- */
  function pedir(params) {
    return fetch(CTX + '/TableroAlmacen?' + new URLSearchParams(params), { credentials: 'same-origin', headers: { Accept: 'application/json' } })
      .then(function (r) {
        return r.json().catch(function () { return {}; }).then(function (j) {
          if (!r.ok) { throw new Error(j.error || 'No se pudo consultar (HTTP ' + r.status + ').'); }
          return j;
        });
      });
  }
  function cargar() {
    var desde = $('tb-desde').value, hasta = $('tb-hasta').value;
    if (!desde || !hasta) { estado('Indique las dos fechas.', 'error'); return; }
    if (desde > hasta) { estado('La fecha inicial no puede ser posterior a la final.', 'error'); return; }
    estado('Consultando…');
    $('tb-actualizar').disabled = true;
    raiz.setAttribute('aria-busy', 'true');
    pedir({ tipo: TIPO, desde: desde, hasta: hasta, proyecto: $('tb-proyecto').value }).then(function (d) {
      ultimo = d;
      kpis(d);
      serie(d);
      barras('tb-conceptos', d.conceptos, { nombre: function (x) { return x.id + ' · ' + x.nombre; } });
      barras('tb-claves', d.claves, { nombre: function (x) { return x.id + (x.nombre ? ' · ' + x.nombre : ''); } });
      barras('tb-proyectos', d.proyectos, {});
      barras('tb-proveedores', d.proveedores, {});
      barras('tb-usuarios', d.usuarios, { medida: 'movimientos' });
      recientes(d);
      $('tb-descargar').disabled = !d.recientes.length;
      estado('Del ' + fechaLarga(d.desde) + ' al ' + fechaLarga(d.hasta) + '. Comparado con el periodo anterior del mismo largo ('
        + fechaLarga(d.anterior.desde) + ' a ' + fechaLarga(d.anterior.hasta) + ').');
      guardarFiltros();
    }).catch(function (e) { estado(e.message, 'error'); })
      .then(function () { $('tb-actualizar').disabled = false; raiz.removeAttribute('aria-busy'); });
  }
  function rango(dias) {
    var h = new Date(), d = new Date();
    if (dias === 'anio') { d = new Date(h.getFullYear(), 0, 1); } else { d.setDate(h.getDate() - (parseInt(dias, 10) - 1)); }
    $('tb-desde').value = iso(d);
    $('tb-hasta').value = iso(h);
    Array.prototype.forEach.call(document.querySelectorAll('[data-dias]'), function (b) {
      b.setAttribute('aria-pressed', String(b.getAttribute('data-dias') === String(dias)));
    });
  }
  var CLAVE = 'sialss.tablero.filtros';
  function guardarFiltros() {
    try { localStorage.setItem(CLAVE, JSON.stringify({ desde: $('tb-desde').value, hasta: $('tb-hasta').value, proyecto: $('tb-proyecto').value })); } catch (e) { /* sin almacenamiento */ }
  }
  function leerFiltros() {
    try { return JSON.parse(localStorage.getItem(CLAVE) || 'null'); } catch (e) { return null; }
  }

  Array.prototype.forEach.call(document.querySelectorAll('[data-dias]'), function (b) {
    b.addEventListener('click', function () { rango(b.getAttribute('data-dias')); cargar(); });
  });
  ['tb-desde', 'tb-hasta'].forEach(function (id) {
    $(id).addEventListener('change', function () {
      Array.prototype.forEach.call(document.querySelectorAll('[data-dias]'), function (b) { b.setAttribute('aria-pressed', 'false'); });
    });
  });
  $('tb-proyecto').addEventListener('change', cargar);
  $('tb-filtros').addEventListener('submit', function (ev) { ev.preventDefault(); cargar(); });
  $('tb-descargar').addEventListener('click', descargar);
  var redibujo;
  window.addEventListener('resize', function () { clearTimeout(redibujo); redibujo = setTimeout(function () { if (ultimo) { serie(ultimo); } }, 150); });

  var previos = leerFiltros();
  if (previos && previos.desde && previos.hasta) { $('tb-desde').value = previos.desde; $('tb-hasta').value = previos.hasta; } else { rango(30); }
  pedir({ accion: 'proyectos' }).then(function (r) {
    var sel = $('tb-proyecto');
    r.proyectos.forEach(function (p) { var o = document.createElement('option'); o.value = p.id; o.textContent = p.nombre; sel.appendChild(o); });
    if (previos && previos.proyecto) { sel.value = previos.proyecto; }
  }).catch(function () { /* sin lista de proyectos el tablero funciona con "Todos" */ }).then(cargar);
})();
