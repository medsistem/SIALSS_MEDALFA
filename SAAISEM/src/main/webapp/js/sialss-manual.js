/* Manual de usuario (ManualUsuario.jsp): buscador del índice y opción actual resaltada al desplazarse. Sin dependencias. */
(function () {
  'use strict';
  var indice = document.querySelector('.sialss-manual__indice');
  if (!indice) { return; }
  var buscar = document.getElementById('manual-buscar');
  var sin = document.getElementById('manual-sin');
  var normal = function (t) { return String(t || '').normalize('NFD').replace(/[̀-ͯ]/g, '').toLowerCase(); };

  /* Buscador: deja solo las opciones (y sus módulos) que coinciden; el módulo coincide completo si su nombre coincide. */
  buscar.addEventListener('input', function () {
    var q = normal(buscar.value.trim());
    var hay = 0;
    Array.prototype.forEach.call(indice.querySelectorAll('.sialss-manual__modulo'), function (m) {
      var det = m.querySelector('details');
      var nombre = normal(m.querySelector('.sialss-manual__modulo-liga').textContent);
      var visibles = 0;
      Array.prototype.forEach.call(m.querySelectorAll('details li'), function (li) {
        var ok = !q || nombre.indexOf(q) >= 0 || normal(li.textContent).indexOf(q) >= 0;
        li.hidden = !ok;
        if (ok) { visibles++; }
      });
      var ver = !q || nombre.indexOf(q) >= 0 || visibles > 0;
      m.hidden = !ver;
      if (det && q && ver) { det.open = true; }
      if (ver) { hay++; }
    });
    sin.hidden = hay > 0;
  });

  /* La liga del módulo dentro del <summary> navega sin plegar el módulo. */
  indice.addEventListener('click', function (ev) {
    var a = ev.target.closest('summary a');
    if (a) { a.closest('details').open = true; ev.preventDefault(); location.hash = a.getAttribute('href'); }
  });

  /* Resalta en el índice la opción que se está leyendo. */
  if ('IntersectionObserver' in window) {
    var ligas = {};
    Array.prototype.forEach.call(indice.querySelectorAll('a[href^="#m"]'), function (a) { ligas[a.getAttribute('href').slice(1)] = a; });
    var actual = null;
    var obs = new IntersectionObserver(function (entradas) {
      entradas.forEach(function (e) {
        if (!e.isIntersecting || !ligas[e.target.id]) { return; }
        if (actual) { actual.removeAttribute('aria-current'); }
        actual = ligas[e.target.id];
        actual.setAttribute('aria-current', 'location');
      });
    }, { rootMargin: '-80px 0px -70% 0px' });
    Array.prototype.forEach.call(document.querySelectorAll('.sialss-manual__contenido [id^="m"]'), function (h) { obs.observe(h); });
  }
})();
