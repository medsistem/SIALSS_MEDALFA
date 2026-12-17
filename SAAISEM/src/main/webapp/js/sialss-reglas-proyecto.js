/* Reglas por proyecto (ReglasProyecto.jsp). Servlet /ReglasProyecto. Sin dependencias. */
(function () {
  'use strict';
  var guion = document.currentScript;
  var URL_REGLAS = guion.getAttribute('data-ctx') + '/ReglasProyecto';
  var TOKEN = guion.getAttribute('data-token');
  var cuerpo = document.getElementById('reg-proyectos');

  function estado(t, tipo) {
    var e = document.getElementById('reg-estado');
    e.textContent = t || '';
    e.className = 'sialss-mr__estado' + (tipo ? ' sialss-mr__estado--' + tipo : '');
  }

  function pedir(op) {
    return fetch(URL_REGLAS, Object.assign({ credentials: 'same-origin' }, op)).then(function (r) {
      return r.json().catch(function () { return {}; }).then(function (j) {
        if (!r.ok) { throw new Error(j.error || 'No se pudo completar (' + r.status + ').'); }
        return j;
      });
    });
  }

  function celda(tr, hijo) {
    var td = document.createElement('td');
    if (typeof hijo === 'string') { td.textContent = hijo; } else { td.appendChild(hijo); }
    tr.appendChild(td);
  }

  function campo(valor, etiqueta) {
    var i = document.createElement('input');
    i.type = 'number'; i.min = '1'; i.max = '60'; i.step = '1';
    i.className = 'form-control sialss-if__cant';
    i.value = valor;
    i.setAttribute('aria-label', etiqueta);
    return i;
  }

  function fila(p) {
    var tr = document.createElement('tr');
    var meses = campo(p.meses, 'Meses mínimos de ' + p.nombre);
    var canje = campo(p.mesesCanje, 'Meses con carta canje de ' + p.nombre);
    var b = document.createElement('button');
    b.type = 'button'; b.className = 'btn btn-success btn-sm'; b.textContent = 'Guardar';
    b.setAttribute('aria-label', 'Guardar ' + p.nombre);
    b.addEventListener('click', function () {
      // Un campo numérico con texto inválido llega vacío: sin esto se guardaría "sin regla".
      if (!meses.validity.valid || !canje.validity.valid) {
        estado('Los meses deben ser un número entero de 1 a 60.', 'error');
        return;
      }
      b.disabled = true;
      pedir({ method: 'POST', headers: { 'X-SIALSS-Token': TOKEN },
        body: new URLSearchParams({ proyecto: p.id, meses: meses.value, mesesCanje: canje.value }) })
        .then(function (j) { return cargar().then(function () { estado(j.mensaje, 'ok'); }); })
        .catch(function (e) { b.disabled = false; estado(e.message, 'error'); });
    });
    celda(tr, p.id); celda(tr, p.nombre); celda(tr, meses); celda(tr, canje);
    celda(tr, p.usuario ? p.usuario + ' · ' + p.fecha : '—'); celda(tr, b);
    return tr;
  }

  function cargar() {
    return pedir().then(function (j) {
      cuerpo.textContent = '';
      j.proyectos.forEach(function (p) { cuerpo.appendChild(fila(p)); });
    });
  }

  cargar().catch(function (e) { cuerpo.textContent = ''; estado(e.message, 'error'); });
})();
