/* Pestañas de captura (Entrada manual y automática).
   1. Si una validación pone el foco en un campo de otra pestaña (p. ej. "Falta Tarimas" mientras se ve Datos del
      insumo), abre esa pestaña para que el usuario vea el campo.
   2. Bloqueo hasta elegir clave: la lista de pestañas lleva data-requiere-clave="<id del campo de la clave>" y
      data-bloquear="#panel1,#panel2". Mientras ese campo no exista o esté vacío, esas pestañas quedan deshabilitadas,
      sus paneles ocultos y se muestra un aviso. Si el campo de la clave está dentro de una de las pestañas bloqueadas
      (Entrada manual por código de barras), no se bloquea, porque ahí es donde se elige. */
(function () {
  'use strict';
  var focoOriginal = HTMLElement.prototype.focus;
  HTMLElement.prototype.focus = function () {
    var panel = this.closest ? this.closest('.tab-pane') : null;
    if (panel && panel.id && !panel.classList.contains('active')) {
      var enlace = document.querySelector('a[data-toggle="tab"][href="#' + panel.id + '"]');
      if (enlace && window.jQuery && jQuery.fn.tab) {
        if (enlace.parentNode.classList.contains('disabled')) { return; }
        var campo = this, args = arguments;
        jQuery(enlace).one('shown.bs.tab', function () { focoOriginal.apply(campo, args); }).tab('show');
        return;
      }
    }
    return focoOriginal.apply(this, arguments);
  };

  function bloqueo(lista) {
    var idClave = lista.getAttribute('data-requiere-clave');
    var paneles = (lista.getAttribute('data-bloquear') || '').split(',').map(function (s) { return s.trim(); }).filter(Boolean);
    var enlaces = paneles.map(function (h) { return lista.querySelector('a[data-toggle="tab"][href="' + h + '"]'); }).filter(Boolean);
    var contenido = lista.parentNode.querySelector('.tab-content');
    if (!enlaces.length || !contenido) { return; }

    var aviso = document.createElement('div');
    aviso.className = 'sialss-pestanas__aviso';
    aviso.setAttribute('role', 'status');
    aviso.textContent = 'Seleccione una clave para capturar los datos del insumo y las cantidades.';
    contenido.parentNode.insertBefore(aviso, contenido);

    function clave() { return document.getElementById(idClave); }
    function bloqueada() {
      var c = clave();
      if (c && c.closest && paneles.some(function (h) { return c.closest(h); })) { return false; }
      var v = c ? String(c.value || '').trim() : '';
      return !v || v.toLowerCase() === 'null';
    }

    function aplicar() {
      var b = bloqueada();
      lista.classList.toggle('sialss-pestanas--bloqueadas', b);
      var activo = contenido.querySelector('.tab-pane.active');
      contenido.classList.toggle('sialss-pestanas__contenido--bloqueado',
        b && !!activo && paneles.some(function (h) { return activo.matches(h); }));
      aviso.hidden = !b;
      enlaces.forEach(function (a) {
        a.parentNode.classList.toggle('disabled', b);
        a.setAttribute('aria-disabled', b ? 'true' : 'false');
        a.title = b ? 'Seleccione primero una clave' : '';
        var panel = document.querySelector(a.getAttribute('href'));
        if (panel) { panel.classList.toggle('sialss-pestanas__panel--bloqueado', b); }
      });
    }

    enlaces.forEach(function (a) {
      a.addEventListener('click', function (e) {
        if (bloqueada()) { e.preventDefault(); e.stopImmediatePropagation(); }
      }, true);
    });
    if (window.jQuery) {
      jQuery(lista).on('show.bs.tab', function (e) {
        if (bloqueada() && enlaces.indexOf(e.target) >= 0) { e.preventDefault(); }
      }).on('shown.bs.tab', aplicar);
    }
    var c = clave();
    if (c) { ['input', 'change'].forEach(function (ev) { c.addEventListener(ev, aplicar); }); }
    aplicar();
  }

  function iniciar() {
    document.querySelectorAll('.nav-tabs[data-requiere-clave]').forEach(bloqueo);
  }
  if (document.readyState === 'loading') { document.addEventListener('DOMContentLoaded', iniciar); } else { iniciar(); }
})();
