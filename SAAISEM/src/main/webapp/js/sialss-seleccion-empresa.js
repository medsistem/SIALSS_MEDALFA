/* Selección de empresa por proyecto (SeleccionEmpresa.jsp). Servlet /SeleccionEmpresa. Sin dependencias. */
(function () {
  'use strict';
  var guion = document.currentScript;
  var CTX = guion.getAttribute('data-ctx');
  var URL_EMP = CTX + '/SeleccionEmpresa';
  var TOKEN = guion.getAttribute('data-token');
  var LOGO_BASE = CTX + '/imagenes/mdf/LogoMedalfa.png';
  var $ = function (id) { return document.getElementById(id); };
  var empresas = [];
  var proyectos = [];
  var columna = false;

  /* Vuelve a pintar empresas y proyectos con el estado actual (p. ej. tras cambiar el logo de una empresa). */
  function render() {
    pintarEmpresas();
    pintarProyectos(proyectos, columna);
  }

  function estado(t, tipo) {
    var e = $('emp-estado');
    e.textContent = t || '';
    e.className = 'sialss-mr__estado' + (tipo ? ' sialss-mr__estado--' + tipo : '');
  }

  function el(tag, texto, clase) {
    var n = document.createElement(tag);
    if (texto != null) { n.textContent = texto; }
    if (clase) { n.className = clase; }
    return n;
  }

  /* Ruta de la imagen para el navegador: los espacios de las carpetas van como %20. */
  function urlLogo(logo) { return CTX + '/' + String(logo || '').replace(/^\/+/, '').split('/').map(encodeURIComponent).join('/'); }

  function imagen(emp) {
    var img = el('img', null, 'sialss-emp__logo');
    img.alt = emp ? 'Logo de ' + emp.nombre : 'Logo de Medalfa';
    img.loading = 'lazy';
    img.src = emp && emp.logoExiste ? urlLogo(emp.logo) : LOGO_BASE;
    return img;
  }

  function pedir(op) {
    op = op || {};
    op.credentials = 'same-origin';
    op.headers = Object.assign({ 'Accept': 'application/json', 'X-Requested-With': 'XMLHttpRequest' }, op.headers || {});
    return fetch(URL_EMP, op).then(function (r) {
      return r.json().catch(function () { return {}; }).then(function (j) {
        if (!r.ok) { throw new Error(j.error || 'No se pudo completar (' + r.status + ').'); }
        return j;
      });
    });
  }

  /* Celda "Logo en remisiones y marbetes": el que de verdad saldrá (si el de la empresa no sirve, el de Medalfa con aviso). */
  function pintarLogo(td, emp) {
    td.textContent = '';
    td.appendChild(imagen(emp));
    if (emp && !emp.logoExiste) { td.appendChild(el('span', 'Logo de la empresa no válido: sale el de Medalfa.', 'sialss-emp__falta')); }
  }

  function porId(id) { return empresas.filter(function (e) { return e.id === id; })[0] || null; }

  function pintarEmpresas() {
    var c = $('emp-empresas');
    c.textContent = '';
    empresas.forEach(function (e) {
      var t = el('article', null, 'sialss-emp__tarjeta' + (e.activa ? '' : ' sialss-emp__tarjeta--inactiva'));
      t.appendChild(imagen(e));
      var d = el('div');
      d.appendChild(el('h3', e.nombre));
      d.appendChild(el('p', e.clave + (e.rfc ? ' · RFC ' + e.rfc : ''), 'sialss-emp__dato'));
      if (!e.activa) { d.appendChild(el('p', 'Inactiva', 'sialss-emp__marca')); }
      if (!e.logoExiste) { d.appendChild(el('p', (e.logoMotivo || 'Logo no disponible.') + ' En remisiones y marbetes saldrá el logo de Medalfa.', 'sialss-emp__falta')); }
      d.appendChild(selectorLogoEmpresa(e));
      d.appendChild(selectorGobierno(e));
      t.appendChild(d);
      c.appendChild(t);
    });
  }

  /* Logo de la empresa: imágenes válidas de imagenes/ (menos las de gobierno). Se guarda en tb_empresa.F_logo_empresa. */
  var logosEmpresa = [];

  /* Nombre legible de una ruta de logo para el <option>: "Cedis / uno.png" (sin la carpeta imagenes). */
  function nombreLogo(ruta) {
    var p = String(ruta).replace(/^\/+/, '').split('/');
    if (p[0] === 'imagenes') { p.shift(); }
    return p.join(' / ');
  }

  function selectorLogoEmpresa(e) {
    var caja = el('div', null, 'sialss-emp__logo-sel');
    var id = 'emp-logo-' + e.id;
    var lab = el('label', 'Logo de la empresa');
    lab.htmlFor = id;
    var sel = el('select', null, 'form-control');
    sel.id = id;
    var ninguno = el('option', 'Sin logo (logo de Medalfa)');
    ninguno.value = '';
    sel.appendChild(ninguno);
    // Si la empresa ya tiene un logo que no está en la lista (archivo no válido o fuera de carpeta), mostrarlo marcado.
    if (e.logo && logosEmpresa.indexOf(e.logo) < 0) {
      var oAct = el('option', nombreLogo(e.logo) + ' (actual, no válido)');
      oAct.value = e.logo;
      sel.appendChild(oAct);
    }
    logosEmpresa.forEach(function (g) {
      var o = el('option', nombreLogo(g));
      o.value = g;
      sel.appendChild(o);
    });
    sel.value = e.logo || '';
    sel.addEventListener('change', function () {
      var anterior = e.logo;
      sel.disabled = true;
      estado('Guardando…');
      pedir({
        method: 'POST',
        headers: { 'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8', 'X-SIALSS-Token': TOKEN },
        body: new URLSearchParams({ accion: 'logoEmpresa', empresa: e.id, logo: sel.value }).toString()
      }).then(function (r) {
        e.logo = sel.value;
        e.logoExiste = sel.value !== '';            // la lista solo trae imágenes legibles
        e.logoMotivo = sel.value === '' ? 'Sin logo.' : '';
        render();
        estado(r.mensaje + ' (' + e.nombre + ')', 'ok');
      }).catch(function (err) {
        sel.value = anterior || '';
        estado(err.message, 'error');
      }).then(function () { sel.disabled = false; });
    });
    caja.appendChild(lab);
    caja.appendChild(sel);
    return caja;
  }

  /* Logo del gobierno del estado de la empresa: imágenes de imagenes/Gobierno_* (se guarda al cambiar). */
  var gobiernos = [];
  var columnaGobierno = false;

  function nombreGobierno(ruta) {
    var p = String(ruta).split('/');
    return p[p.length - 2].replace(/^Gobierno_?/, '').replace(/_/g, ' ') + ' · ' + p[p.length - 1];
  }

  function selectorGobierno(e) {
    var caja = el('div', null, 'sialss-emp__gobierno');
    var id = 'emp-gob-' + e.id;
    var lab = el('label', 'Logo de gobierno');
    lab.htmlFor = id;
    var sel = el('select', null, 'form-control');
    sel.id = id;
    sel.disabled = !columnaGobierno;
    var ninguno = el('option', 'Sin logo de gobierno');
    ninguno.value = '';
    sel.appendChild(ninguno);
    gobiernos.forEach(function (g) {
      var o = el('option', nombreGobierno(g));
      o.value = g;
      if (g === e.logoGobierno) { o.selected = true; }
      sel.appendChild(o);
    });
    var vista = el('div', null, 'sialss-emp__gobierno-vista');
    function pintar() {
      vista.textContent = '';
      if (e.logoGobierno) {
        var img = el('img', null, 'sialss-emp__logo');
        img.alt = 'Logo de gobierno de ' + e.nombre;
        img.src = urlLogo(e.logoGobierno);
        vista.appendChild(img);
      }
    }
    pintar();
    sel.addEventListener('change', function () {
      var anterior = e.logoGobierno;
      sel.disabled = true;
      estado('Guardando…');
      pedir({
        method: 'POST',
        headers: { 'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8', 'X-SIALSS-Token': TOKEN },
        body: new URLSearchParams({ accion: 'gobierno', empresa: e.id, logo: sel.value }).toString()
      }).then(function (r) {
        e.logoGobierno = sel.value;
        pintar();
        estado(r.mensaje + ' (' + e.nombre + ')', 'ok');
      }).catch(function (err) {
        sel.value = anterior || '';
        estado(err.message, 'error');
      }).then(function () { sel.disabled = false; });
    });
    caja.appendChild(lab);
    caja.appendChild(sel);
    caja.appendChild(vista);
    return caja;
  }

  function pintarProyectos(proyectos, columna) {
    var tb = $('emp-proyectos');
    tb.textContent = '';
    proyectos.forEach(function (p) {
      var tr = el('tr');
      tr.appendChild(el('td', p.id));
      tr.appendChild(el('td', p.nombre));
      tr.appendChild(el('td', p.nomenclatura));
      var td = el('td');
      var sel = el('select', null, 'form-control sialss-emp__select');
      sel.setAttribute('aria-label', 'Empresa del proyecto ' + p.nombre);
      sel.disabled = !columna;
      var ninguna = el('option', 'Sin empresa (logo de Medalfa)');
      ninguna.value = '';
      sel.appendChild(ninguna);
      empresas.forEach(function (e) {
        var o = el('option', e.nombre + (e.activa ? '' : ' (inactiva)'));
        o.value = e.id;
        o.disabled = !e.activa && e.id !== p.empresa;
        if (e.id === p.empresa) { o.selected = true; }
        sel.appendChild(o);
      });
      var tdLogo = el('td', null, 'sialss-emp__celda-logo');
      pintarLogo(tdLogo, porId(p.empresa));
      sel.addEventListener('change', function () { guardar(p, sel, tdLogo); });
      td.appendChild(sel);
      tr.appendChild(td);
      tr.appendChild(tdLogo);
      tb.appendChild(tr);
    });
  }

  function guardar(p, sel, tdLogo) {
    var anterior = p.empresa;
    var nueva = sel.value === '' ? null : Number(sel.value);
    sel.disabled = true;
    estado('Guardando…');
    pedir({
      method: 'POST',
      headers: { 'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8', 'X-SIALSS-Token': TOKEN },
      body: new URLSearchParams({ accion: 'asignar', proyecto: p.id, empresa: sel.value }).toString()
    }).then(function (r) {
      p.empresa = nueva;
      pintarLogo(tdLogo, porId(nueva));
      estado(r.mensaje, 'ok');
    }).catch(function (e) {
      sel.value = anterior == null ? '' : String(anterior);
      estado(e.message, 'error');
    }).then(function () { sel.disabled = false; });
  }

  pedir().then(function (r) {
    empresas = r.empresas || [];
    gobiernos = r.gobiernos || [];
    logosEmpresa = r.logosEmpresa || [];
    columnaGobierno = !!r.columnaGobierno;
    proyectos = r.proyectos || [];
    columna = r.columna;
    render();
    if (!r.columna) {
      estado('Falta aplicar el script 10_empresa_por_proyecto.sql en la base: todavía no se puede guardar la empresa de los proyectos.', 'aviso');
    } else if (!r.columnaGobierno) {
      estado('Falta aplicar el script 12_logo_gobierno_empresa.sql en la base: todavía no se puede guardar el logo de gobierno.', 'aviso');
    }
  }).catch(function (e) { estado(e.message, 'error'); });
})();
