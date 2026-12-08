/*
 * Document   : inventarioFisico.js
 * Created on : 08/12/2026
 * Author     : sistemas_cedis
 * Updated on : 08/12/2026
 *
 * Funciones comunes de las pantallas del inventario físico y cíclico (Planeación, Captura de Conteo, Revisión y
 * Ajuste, Reporte de Exactitud). Servlet /InventarioFisico. Se usa como window.SialssInv.
 */
(function () {
  'use strict';
  var script = document.currentScript;
  var ctx = script.getAttribute('data-ctx') || '';
  var token = script.getAttribute('data-token') || '';

  function $(id) { return document.getElementById(id); }

  function esc(t) {
    return String(t === null || t === undefined ? '' : t)
      .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;').replace(/'/g, '&#39;');
  }

  function miles(n) {
    if (n === null || n === undefined || n === '') { return ''; }
    var s = String(n).split('.');
    s[0] = s[0].replace(/\B(?=(\d{3})+(?!\d))/g, ',');
    return s.join('.');
  }

  function dinero(n) {
    return '$' + miles((Number(n) || 0).toFixed(2));
  }

  function cargando(si) {
    var c = $('if-cargando');
    if (c) { c.hidden = !si; }
  }

  /* GET con parámetros o POST (lleva el token). Devuelve una promesa con el JSON; si falla, lanza Error con el texto
     del servidor y el JSON en error.datos. */
  function pedir(params, metodo) {
    var p = new URLSearchParams(params);
    if (metodo === 'POST') { p.set('token', token); }
    var url = ctx + '/InventarioFisico' + (metodo === 'POST' ? '' : '?' + p.toString());
    return fetch(url, {
      method: metodo || 'GET',
      credentials: 'same-origin',
      headers: metodo === 'POST' ? { 'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8' } : {},
      body: metodo === 'POST' ? p.toString() : undefined
    }).then(function (r) {
      return r.json().catch(function () { return {}; }).then(function (j) {
        if (!r.ok) {
          var e = new Error(j.error || ('Error ' + r.status));
          e.datos = j;
          throw e;
        }
        return j;
      });
    });
  }

  function estado(id, texto, tipo) {
    var e = $(id);
    if (!e) { return; }
    e.textContent = texto || '';
    e.className = 'sialss-mr__estado' + (tipo ? ' sialss-mr__estado--' + tipo : '');
  }

  function vacio(tbody, columnas, texto) {
    tbody.innerHTML = '<tr><td colspan="' + columnas + '" class="sialss-mr__vacio">' + esc(texto) + '</td></tr>';
  }

  function marca(texto, tipo) {
    return '<span class="sialss-mr__marca sialss-mr__marca--' + tipo + '">' + esc(texto) + '</span>';
  }

  function estatusInventario(e) {
    if (e === 'ABIERTO') { return marca('Abierto', 'si'); }
    if (e === 'AJUSTADO') { return marca('Ajustado', 'no'); }
    return marca(e === 'CANCELADO' ? 'Cancelado' : e, 'bloq');
  }

  /* Llena un select con los inventarios del estatus (vacío = todos). Devuelve la promesa con la lista. */
  function llenarInventarios(select, estatus, textoVacio) {
    return pedir({ accion: 'inventarios', estatus: estatus || '' }).then(function (lista) {
      var actual = select.value;
      select.innerHTML = '<option value="">' + esc(textoVacio || 'Elija un inventario') + '</option>';
      lista.forEach(function (i) {
        var o = document.createElement('option');
        o.value = i.id;
        o.textContent = '#' + i.id + ' · ' + i.descripcion + ' · ' + (i.tipo === 'TOTAL' ? 'Total' : 'Cíclico')
          + (estatus ? '' : ' · ' + i.estatus.toLowerCase());
        select.appendChild(o);
      });
      if (actual) { select.value = actual; }
      return lista;
    });
  }

  function hoy() {
    var d = new Date();
    return d.getFullYear() + '-' + ('0' + (d.getMonth() + 1)).slice(-2) + '-' + ('0' + d.getDate()).slice(-2);
  }

  function abrirModal(id) {
    var m = $(id);
    m.hidden = false;
    var f = m.querySelector('input, textarea, select');
    if (f) { setTimeout(function () { f.focus(); }, 30); }
  }

  function cerrarModal(id) {
    $(id).hidden = true;
  }

  /* Cierra el modal con Esc, la × o el fondo. */
  function prepararModal(id) {
    var m = $(id);
    m.addEventListener('click', function (ev) {
      if (ev.target === m || ev.target.hasAttribute('data-cerrar')) { cerrarModal(id); }
    });
    document.addEventListener('keydown', function (ev) {
      if (ev.key === 'Escape' && !m.hidden) { cerrarModal(id); }
    });
  }

  window.SialssInv = {
    ctx: ctx, $: $, esc: esc, miles: miles, dinero: dinero, cargando: cargando, pedir: pedir, estado: estado,
    vacio: vacio, marca: marca, estatusInventario: estatusInventario, llenarInventarios: llenarInventarios, hoy: hoy,
    abrirModal: abrirModal, cerrarModal: cerrarModal, prepararModal: prepararModal
  };
})();
