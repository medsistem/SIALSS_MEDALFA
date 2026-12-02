/* Formularios responsivos de pantallas anteriores (.sialss-responsiva, estilos en css/sialss-app.css).
   En cada .row cuyas etiquetas son hijas directas (label.col-sm-1 + div.col-sm-N + botón), agrupa cada etiqueta con
   lo que la sigue hasta la siguiente etiqueta en un <div class="sialss-par">, para que al cambiar el ancho se acomoden
   juntos. Solo mueve nodos: no cambia id, name, value ni eventos, así que los scripts y el envío siguen igual. */
(function () {
  'use strict';
  /* Etiqueta: <label>, o un título h4/h5/h6 con columna (col-sm-2...) sin campos adentro, como "Seleccione Proyecto". */
  function esEtiqueta(h) {
    if (!h.textContent.trim()) { return false; }
    if (h.tagName === 'LABEL') { return !h.querySelector('input, select, textarea'); }
    return /^H[456]$/.test(h.tagName) && /\bcol-/.test(h.className) && !h.querySelector('input, select, textarea, button');
  }
  function agrupar(raiz) {
    raiz.querySelectorAll('.sialss-responsiva .row, .sialss-responsiva .form-horizontal .form-group').forEach(function (fila) {
      if (fila.dataset.sialssPar) { return; }
      var hijos = Array.prototype.slice.call(fila.children);
      if (!hijos.some(esEtiqueta)) { return; }
      fila.dataset.sialssPar = '1';
      var par = null;
      hijos.forEach(function (h) {
        if (esEtiqueta(h)) {
          par = document.createElement('div');
          par.className = 'sialss-par';
          fila.insertBefore(par, h);
        }
        if (par) {
          par.appendChild(h);
          if (/col-(sm|md|lg|xs)-(7|8|9|10|11|12)\b/.test(h.className)) { par.classList.add('sialss-par--ancho'); }
        }
      });
    });
  }
  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', function () { agrupar(document); });
  } else {
    agrupar(document);
  }
  window.sialssResponsiva = agrupar;
})();
