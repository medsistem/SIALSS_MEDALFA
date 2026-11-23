/* Pantallas anteriores (body.sialss-clasica, lo pone jspf/menuPrincipal*.jspf):
   - ruta "Inicio › Módulo › Opción" arriba del contenido, tomada de la opción que sialss-menu.js marcó con aria-current;
   - en el inicio (jspf/inicioBienvenida.jspf): fecha y tarjetas de accesos rápidos con los módulos del menú del usuario.
   Sin dependencias. */
(function () {
  'use strict';
  var menu = document.getElementById('sialss-menu');
  if (!menu) { return; }

  function el(tag, texto, clase) {
    var n = document.createElement(tag);
    if (texto != null) { n.textContent = texto; }
    if (clase) { n.className = clase; }
    return n;
  }
  var MENORES = ['de', 'del', 'la', 'las', 'el', 'los', 'y', 'e', 'o', 'por', 'a', 'en', 'para', 'con'];
  var SIGLAS = ['PDF', 'OC', 'CB', 'ORI', 'HH', 'RFC'];
  /* "CARGA DE ARCHIVOS" -> "Carga de Archivos", "PDF" se queda igual. */
  function titulo(t) {
    return t.trim().split(/\s+/).map(function (p, i) {
      if (SIGLAS.indexOf(p.toUpperCase()) >= 0) { return p.toUpperCase(); }
      var q = p.toLowerCase();
      return i > 0 && MENORES.indexOf(q) >= 0 ? q : q.charAt(0).toUpperCase() + q.slice(1);
    }).join(' ');
  }
  function iniciales(nombre) {
    var p = nombre.split(/\s+/).filter(function (x) { return MENORES.indexOf(x.toLowerCase()) < 0; });
    if (p.length === 1 && SIGLAS.indexOf(p[0]) >= 0) { return p[0].slice(0, 3); }
    return p.map(function (x) { return x.charAt(0).toUpperCase(); }).join('').slice(0, 2);
  }
  function grupos() {
    return Array.prototype.filter.call(menu.querySelectorAll('li.dropdown'), function (li) {
      return li.querySelector(':scope > a.dropdown-toggle') && li.querySelector('.dropdown-menu a[href]');
    });
  }

  /* ---- Inicio ---- */
  var tablero = document.getElementById('sialss-inicio-modulos');
  if (tablero) {
    var fecha = document.getElementById('sialss-inicio-fecha');
    if (fecha) {
      var f = new Date().toLocaleDateString('es-MX', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' });
      fecha.textContent = f.charAt(0).toUpperCase() + f.slice(1);
    }
    var MAX = 5;
    grupos().forEach(function (li) {
      var nombre = titulo(li.querySelector(':scope > a.dropdown-toggle').textContent);
      var opciones = li.querySelectorAll('.dropdown-menu a[href]');
      var tarjeta = el('article', null, 'sialss-inicio-app__modulo');
      var cabeza = el('div', null, 'sialss-inicio-app__cabeza');
      var inicial = el('span', iniciales(nombre), 'sialss-inicio-app__inicial');
      inicial.setAttribute('aria-hidden', 'true');
      cabeza.appendChild(inicial);
      var h = el('h3', nombre);
      cabeza.appendChild(h);
      cabeza.appendChild(el('span', opciones.length + (opciones.length === 1 ? ' opción' : ' opciones'), 'sialss-inicio-app__cuenta'));
      tarjeta.appendChild(cabeza);
      var lista = el('ul');
      Array.prototype.slice.call(opciones, 0, MAX).forEach(function (a) {
        var item = el('li');
        var enlace = el('a', a.textContent.trim());
        enlace.href = a.getAttribute('href');
        if (a.getAttribute('target')) { enlace.target = a.getAttribute('target'); enlace.rel = 'noopener'; }
        item.appendChild(enlace);
        lista.appendChild(item);
      });
      tarjeta.appendChild(lista);
      if (opciones.length > MAX) {
        var mas = el('button', 'Ver ' + (opciones.length - MAX) + ' más en el menú', 'sialss-inicio-app__mas');
        mas.type = 'button';
        mas.addEventListener('click', function () {
          var t = li.querySelector(':scope > a.dropdown-toggle');
          if (!li.classList.contains('abierto') && t) { t.click(); }
          li.scrollIntoView({ block: 'nearest' });
          if (t) { t.focus(); }
        });
        tarjeta.appendChild(mas);
      }
      tablero.appendChild(tarjeta);
    });
    return; // en el inicio no va la ruta
  }

  /* ---- Botones solo con ícono: ancho justo (sin texto visible). ---- */
  Array.prototype.forEach.call(document.querySelectorAll('.btn'), function (b) {
    if (!b.textContent.replace(/ /g, ' ').trim() && (b.querySelector('.glyphicon') || b.classList.contains('glyphicon'))) {
      b.classList.add('sialss-btn-icono');
    }
  });

  /* ---- Celdas numéricas de las tablas (no la primera columna): a la derecha. También las que dibuja DataTables. ---- */
  var NUMERO = /^[-+$]?\s*\d{1,3}(,\d{3})*(\.\d+)?%?$|^[-+$]?\s*\d+(\.\d+)?%?$/;
  function numeros(raiz) {
    Array.prototype.forEach.call((raiz || document).querySelectorAll('.table tbody td:not(:first-child):not(.sialss-num)'), function (td) {
      if (!td.children.length && NUMERO.test(td.textContent.trim())) { td.classList.add('sialss-num'); }
    });
  }
  numeros();
  if (window.jQuery) { window.jQuery(document).on('draw.dt', function (e) { numeros(e.target); }); }

  /* ---- Título de la pantalla: primer h1-h4 del contenido que aparece antes de la primera tarjeta. ---- */
  if (!document.querySelector(':not(.panel) > .panel-heading')) {
    var primeraTarjeta = document.querySelector('.panel, .panel-body, .panel-footer, table');
    var candidatos = Array.prototype.filter.call(document.querySelectorAll('h1, h2, h3, h4'), function (h) {
      // Los h1-h4 dentro de columnas o renglones de formulario son etiquetas, no el título de la pantalla.
      return !menu.contains(h) && !h.closest('.sialss-barra, .modal, .sialss-pie, .panel, table, .row, [class*="col-"], .form-group') &&
        h.textContent.trim();
    });
    var t = candidatos[0];
    if (t && (!primeraTarjeta || (t.compareDocumentPosition(primeraTarjeta) & Node.DOCUMENT_POSITION_FOLLOWING))) {
      t.classList.add('sialss-titulo-pagina');
    }
  }

  /* ---- Títulos de pantalla TODO EN MAYÚSCULAS ("PRÓXIMOS A CADUCAR") -> "Próximos a caducar" (solo lo visible). ---- */
  Array.prototype.forEach.call(document.querySelectorAll(':not(.panel) > .panel-heading h3, :not(.panel) > .panel-heading h4, .sialss-titulo-pagina'), function (h) {
    if (h.children.length || h.closest('#sialss-menu, .modal')) { return; }
    var tx = h.textContent.trim();
    if (tx.length > 3 && /[A-ZÁÉÍÓÚÑ]/.test(tx) && tx === tx.toUpperCase()) {
      h.textContent = tx.split(/\s+/).map(function (p, i) {
        if (SIGLAS.indexOf(p) >= 0) { return p; }
        var q = p.toLowerCase();
        return i === 0 ? q.charAt(0).toUpperCase() + q.slice(1) : q;
      }).join(' ');
    }
  });

  /* ---- Ruta ---- */
  if (document.querySelector('.sialss-ruta')) { return; }
  var actual = menu.querySelector('.dropdown-menu a[aria-current="page"]');
  var ruta = el('nav', null, 'sialss-ruta');
  ruta.setAttribute('aria-label', 'Ubicación');
  function separador() {
    var s = el('span', '›', 'sialss-ruta__sep');
    s.setAttribute('aria-hidden', 'true');
    return s;
  }
  var inicio = el('a', 'Inicio');
  var marca = document.querySelector('.sialss-barra__marca');
  inicio.href = marca ? marca.getAttribute('href') : 'main_menu.jsp';
  ruta.appendChild(inicio);
  if (actual) {
    var grupo = actual.closest('li.dropdown');
    var cab = grupo ? grupo.querySelector(':scope > a.dropdown-toggle') : null;
    if (cab) {
      ruta.appendChild(separador());
      ruta.appendChild(el('span', titulo(cab.textContent)));
    }
    ruta.appendChild(separador());
    var aqui = el('span', actual.textContent.trim(), 'sialss-ruta__actual');
    aqui.setAttribute('aria-current', 'page');
    ruta.appendChild(aqui);
  }
  // Arriba del contenedor principal de la página (el menú puede quedar como hijo directo de <body>).
  var contenedor = Array.prototype.filter.call(document.querySelectorAll('.container, .container-fluid'), function (c) {
    return !menu.contains(c) && !c.closest('.sialss-barra, .modal, .sialss-pie');
  })[0];
  if (contenedor) {
    contenedor.insertBefore(ruta, contenedor.firstChild);
  } else {
    ruta.classList.add('sialss-ruta--suelta');
    menu.parentNode.insertBefore(ruta, menu.nextSibling);
  }
})();
