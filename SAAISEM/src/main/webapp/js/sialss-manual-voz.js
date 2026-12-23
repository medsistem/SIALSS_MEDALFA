/* Manual de usuario (ManualUsuario.jsp): lectura en voz alta de la opción, el módulo o el manual completo.
   Author: sistemas_cedis · 22/12/2026. Sin dependencias: usa la voz del navegador (speechSynthesis).
   - "Leer en voz alta" apagado (por omisión): el manual queda solo para leer, sin botones de sonido.
   - Solo usa voces instaladas en el equipo (localService): el texto del manual no sale a internet.
   - Pausar cancela y continuar repite la frase actual: pause()/resume() no es confiable en todos los navegadores.
   - Si la pantalla se bloquea por inactividad, la lectura se pausa. */
(function () {
  'use strict';
  var interruptor = document.getElementById('manual-voz');
  var barra = document.getElementById('manual-voz-barra');
  var aviso = document.getElementById('manual-voz-aviso');
  var contenido = document.querySelector('.sialss-manual__contenido');
  if (!interruptor || !barra || !aviso || !contenido) { return; }

  var $ = function (id) { return document.getElementById(id); };
  var btnLeer = $('manual-voz-leer'), btnAnterior = $('manual-voz-anterior'), btnSiguiente = $('manual-voz-siguiente'),
      btnDetener = $('manual-voz-detener'), selVelocidad = $('manual-voz-velocidad'), selVoz = $('manual-voz-voz'),
      titulo = $('manual-voz-titulo');
  var voz = window.speechSynthesis;
  var LARGO = 200;          // Chrome corta las frases largas: se leen en trozos
  var CLAVE = 'sialss.manual.voz';

  var frases = [];          // [{texto, el, opcion}]
  var opciones = [];        // títulos de lo que se está leyendo, en orden
  var pos = 0;
  var estado = 'detenido';  // detenido | leyendo | pausado
  var turno = 0;            // invalida los eventos de una frase ya cancelada
  var enCurso = null;       // evita que el navegador descarte la frase antes de su evento "end"
  var marcado = null;
  var voces = [];

  var guardado = {};
  try { guardado = JSON.parse(localStorage.getItem(CLAVE)) || {}; } catch (e) { guardado = {}; }
  function guardar() {
    try {
      localStorage.setItem(CLAVE, JSON.stringify({ activa: interruptor.checked, velocidad: selVelocidad.value, voz: selVoz.value }));
    } catch (e) { /* sin almacenamiento */ }
  }

  /* ---------- Texto ---------- */
  function limpio(t) {
    return String(t || '').replace(/[›→]/g, ', ').replace(/[↑“”"«»]/g, ' ').replace(/\s+/g, ' ').replace(/ ,/g, ',').trim();
  }

  /* Parte en frases de hasta LARGO caracteres: por punto, si no por coma y si no por espacio. */
  function partir(t) {
    var salida = [];
    while (t.length > LARGO) {
      var tramo = t.slice(0, LARGO);
      var corte = Math.max(tramo.lastIndexOf('. '), tramo.lastIndexOf('; '), tramo.lastIndexOf(': '));
      if (corte < 40) { corte = tramo.lastIndexOf(', '); }
      if (corte < 40) { corte = tramo.lastIndexOf(' '); }
      if (corte < 1) { corte = LARGO - 1; }
      salida.push(t.slice(0, corte + 1).trim());
      t = t.slice(corte + 1).trim();
    }
    if (t) { salida.push(t); }
    return salida;
  }

  function agregar(lista, el, texto, opcion) {
    partir(limpio(texto)).forEach(function (f) {
      if (/[0-9A-Za-zÀ-ÿ]/.test(f)) { lista.push({ texto: f, el: el, opcion: opcion }); }
    });
  }

  /* Frases de un bloque en orden. En las tablas cada dato se lee con el nombre de su columna. */
  function leerBloque(lista, raiz, opcion) {
    Array.prototype.forEach.call(raiz.querySelectorAll('h3, h4, h5, h6, p, li, tbody tr'), function (el) {
      if (el.classList.contains('sialss-manual__ruta')) { return; }
      if (el.tagName !== 'TR') { agregar(lista, el, textoDe(el), opcion); return; }
      var columnas = el.closest('table').querySelectorAll('thead th');
      agregar(lista, el, Array.prototype.map.call(el.cells, function (c, i) {
        var dato = c.textContent.trim();
        return dato ? (columnas[i] ? columnas[i].textContent.trim() + ': ' : '') + dato.replace(/\.$/, '') + '.' : '';
      }).join(' '), opcion);
    });
  }

  /* Texto del elemento sin el botón "Escuchar" que se le agrega a los títulos. */
  function textoDe(el) {
    return Array.prototype.map.call(el.childNodes, function (n) {
      return n.nodeType === 1 && n.classList.contains('sialss-voz__escuchar') ? '' : n.textContent;
    }).join('');
  }

  function preparar(secciones) {
    frases = [];
    opciones = [];
    secciones.forEach(function (s) {
      if (s.classList.contains('sialss-manual__opcion')) { prepararOpcion(s); return; }
      var h2 = s.querySelector('h2');
      var num = h2.querySelector('.sialss-manual__num');
      var nombre = limpio(textoDe(h2).slice(num ? num.textContent.length : 0));
      opciones.push(nombre);
      agregar(frases, h2, 'Módulo: ' + nombre + '.', opciones.length - 1);
      Array.prototype.forEach.call(s.children, function (h) {
        if (h === h2) { return; }
        if (h.classList.contains('sialss-manual__opcion')) { prepararOpcion(h); return; }
        var caja = { querySelectorAll: function (q) { return h.matches(q) ? [h] : h.querySelectorAll(q); } };
        leerBloque(frases, caja, opciones.length - 1);
      });
    });
  }

  function prepararOpcion(art) {
    opciones.push(limpio(textoDe(art.querySelector('h3'))));
    leerBloque(frases, art, opciones.length - 1);
  }

  /* ---------- Lectura ---------- */
  function vozElegida() {
    return voces.filter(function (v) { return v.voiceURI === selVoz.value; })[0] || voces[0];
  }

  function marcar(el) {
    if (marcado === el) { return; }
    if (marcado) { marcado.classList.remove('sialss-voz__actual'); }
    marcado = el;
    if (!el) { return; }
    el.classList.add('sialss-voz__actual');
    var r = el.getBoundingClientRect();
    if (r.top < 90 || r.bottom > window.innerHeight - 170) {
      var suave = !window.matchMedia('(prefers-reduced-motion: reduce)').matches;
      el.scrollIntoView({ block: 'center', behavior: suave ? 'smooth' : 'auto' });
    }
  }

  function decir() {
    var mio = ++turno;
    voz.cancel();
    if (pos >= frases.length) { detener('Lectura terminada.'); return; }
    var f = frases[pos];
    var u = new SpeechSynthesisUtterance(f.texto);
    var v = vozElegida();
    u.voice = v;
    u.lang = v.lang;
    u.rate = parseFloat(selVelocidad.value) || 1;
    u.onend = function () { if (mio === turno && estado === 'leyendo') { pos++; decir(); } };
    u.onerror = function () {
      if (mio !== turno || estado !== 'leyendo') { return; }
      pausar();
      decirAviso('No se pudo reproducir la voz. Revisa el sonido del equipo y da clic en Continuar.');
    };
    enCurso = u;
    marcar(f.el);
    pintar();
    voz.speak(u);
  }

  function leer(secciones) {
    decirAviso('');
    preparar(secciones);
    pos = 0;
    if (!frases.length) { detener(); return; }
    estado = 'leyendo';
    decir();
  }

  function pausar() {
    if (estado !== 'leyendo') { return; }
    estado = 'pausado';
    turno++;
    voz.cancel();
    pintar();
  }

  function continuar() {
    decirAviso('');
    estado = 'leyendo';
    decir();
  }

  function detener(mensaje) {
    estado = 'detenido';
    turno++;
    enCurso = null;
    voz.cancel();
    marcar(null);
    frases = [];
    opciones = [];
    pos = 0;
    pintar(mensaje);
  }

  /* Va al inicio de otra opción; "Anterior" regresa primero al inicio de la actual si ya avanzó. */
  function saltar(paso) {
    if (!frases.length) { return; }
    var actual = frases[pos].opcion;
    var inicio = primera(actual);
    var destino = paso < 0 && pos > inicio + 1 ? inicio : primera(actual + paso);
    if (destino < 0) { return; }
    pos = destino;
    if (estado === 'leyendo') { decir(); } else { marcar(frases[pos].el); pintar(); }
  }

  function primera(opcion) {
    for (var i = 0; i < frases.length; i++) { if (frases[i].opcion === opcion) { return i; } }
    return -1;
  }

  function pintar(mensaje) {
    var activo = estado !== 'detenido';
    var texto = estado === 'leyendo' ? 'Pausar' : estado === 'pausado' ? 'Continuar' : 'Escuchar todo';
    if (btnLeer.textContent !== texto) { btnLeer.textContent = texto; }
    btnDetener.disabled = !activo;
    btnAnterior.disabled = !activo;
    btnSiguiente.disabled = !activo || frases[pos].opcion >= opciones.length - 1;
    var t = activo ? (estado === 'pausado' ? 'En pausa: ' : 'Leyendo: ') + opciones[frases[pos].opcion]
                   : mensaje || 'Elige «Escuchar» en un módulo u opción.';
    if (titulo.textContent !== t) { titulo.textContent = t; }
  }

  function decirAviso(t) { aviso.textContent = t; aviso.hidden = !t; }

  /* ---------- Voces ---------- */
  function cargarVoces() {
    var rango = function (v) { return /^es[-_]MX/i.test(v.lang) ? 0 : 1; };
    voces = voz.getVoices().filter(function (v) { return v.localService && /^es([-_]|$)/i.test(v.lang); })
      .sort(function (a, b) { return rango(a) - rango(b) || a.name.localeCompare(b.name); });
    var elegida = selVoz.value || guardado.voz;
    selVoz.textContent = '';
    voces.forEach(function (v) {
      var o = document.createElement('option');
      o.value = v.voiceURI;
      o.textContent = v.name.replace(/^Microsoft /, '').replace(/ - .*$/, '') + ' (' + v.lang.replace('_', '-') + ')';
      o.selected = v.voiceURI === elegida;
      selVoz.appendChild(o);
    });
    aplicar();
  }

  /* ---------- Encendido y apagado ---------- */
  function aplicar() {
    var activa = interruptor.checked && voces.length > 0;
    document.body.classList.toggle('sialss-voz', activa);
    barra.hidden = !activa;
    if (!activa && estado !== 'detenido') { detener(); }
    if (!interruptor.checked) { decirAviso(''); } else if (activa && estado === 'detenido') { decirAviso(''); }
  }

  function sinVoz() {
    if (interruptor.checked && !voces.length) {
      decirAviso('Este equipo no tiene una voz en español instalada. Pide a sistemas que la agregue en Configuración de Windows › Hora e idioma › Voz.');
    }
  }

  function boton(texto, etiqueta, seccion) {
    var b = document.createElement('button');
    b.type = 'button';
    b.className = 'sialss-boton-texto sialss-voz__escuchar';
    b.textContent = texto;
    b.setAttribute('aria-label', etiqueta);
    b.addEventListener('click', function () { leer([seccion]); });
    return b;
  }

  if (!voz || !window.SpeechSynthesisUtterance) {
    interruptor.disabled = true;
    decirAviso('Este navegador no permite leer en voz alta. Usa Microsoft Edge o Google Chrome.');
    return;
  }

  var secciones = Array.prototype.slice.call(contenido.querySelectorAll('.sialss-manual__capitulo'));
  secciones.forEach(function (s) {
    var h2 = s.querySelector('h2');
    var num = h2.querySelector('.sialss-manual__num');
    var nombre = h2.textContent.slice(num ? num.textContent.length : 0);
    h2.appendChild(boton('Escuchar módulo', 'Escuchar el módulo ' + nombre, s));
    Array.prototype.forEach.call(s.querySelectorAll('.sialss-manual__opcion'), function (a) {
      var h3 = a.querySelector('h3');
      h3.appendChild(boton('Escuchar', 'Escuchar ' + h3.textContent, a));
    });
  });

  interruptor.checked = guardado.activa === true;
  if (guardado.velocidad) { selVelocidad.value = guardado.velocidad; }
  if (!selVelocidad.value) { selVelocidad.value = '1'; }
  cargarVoces();
  if (voz.addEventListener) { voz.addEventListener('voiceschanged', cargarVoces); }
  pintar();
  setTimeout(sinVoz, 2000);   // las voces pueden tardar en cargar

  interruptor.addEventListener('change', function () { guardar(); aplicar(); sinVoz(); });
  btnLeer.addEventListener('click', function () {
    if (estado === 'leyendo') { pausar(); } else if (estado === 'pausado') { continuar(); } else { leer(secciones); }
  });
  btnDetener.addEventListener('click', function () { detener(); btnLeer.focus(); });
  btnAnterior.addEventListener('click', function () { saltar(-1); });
  btnSiguiente.addEventListener('click', function () { saltar(1); });
  [selVelocidad, selVoz].forEach(function (s) {
    s.addEventListener('change', function () { guardar(); if (estado === 'leyendo') { decir(); } });
  });

  new MutationObserver(function () {
    if (document.body.classList.contains('sialss-bloqueada')) { pausar(); }
  }).observe(document.body, { attributes: true, attributeFilter: ['class'] });
  window.addEventListener('pagehide', function () { if (estado !== 'detenido') { detener(); } });
})();
