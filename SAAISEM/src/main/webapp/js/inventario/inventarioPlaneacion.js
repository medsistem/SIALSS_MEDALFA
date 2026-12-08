/*
 * Document   : inventarioPlaneacion.js
 * Created on : 08/12/2026
 * Author     : sistemas_cedis
 * Updated on : 08/12/2026
 *
 * Planeación de Inventarios (InventarioPlaneacion.jsp): vista previa y alta del inventario, inventarios abiertos
 * (asignar contador, cancelar) y clasificación ABC.
 */
(function () {
  'use strict';
  var I = window.SialssInv;
  var $ = I.$;
  var esc = I.esc;
  var actual = null;

  var AYUDA = {
    UBICACION: ['Prefijos de ubicación', 'Separe con comas o en renglones. Ejemplo: MDE-3, PS7-L3. Se cuentan también las ubicaciones vacías de esa zona.'],
    CLAVE: ['Claves', 'Separe con comas o en renglones. Se cuentan completas las ubicaciones donde hay existencia de esas claves.']
  };

  function criterio() { return $('if-criterio').value; }

  function mostrarCampos() {
    var c = criterio();
    $('if-campo-filtro').hidden = !(c === 'UBICACION' || c === 'CLAVE');
    $('if-campo-abc').hidden = c !== 'ABC';
    $('if-campo-azar').hidden = c !== 'AZAR';
    if (AYUDA[c]) {
      $('if-filtro-etiqueta').textContent = AYUDA[c][0];
      $('if-filtro-ayuda').textContent = AYUDA[c][1];
    }
    $('if-previa-caja').hidden = true;
  }

  function datosPlan(accion) {
    var c = criterio();
    var filtro = '';
    if (c === 'UBICACION' || c === 'CLAVE') {
      filtro = $('if-filtro').value;
    } else if (c === 'ABC') {
      filtro = Array.prototype.map.call(document.querySelectorAll('input[name=if-clase]:checked'), function (x) { return x.value; }).join(',');
    }
    return {
      accion: accion, criterio: c, filtro: filtro, proyecto: $('if-proyecto').value,
      descripcion: $('if-descripcion').value, fecha: $('if-fecha').value, tolerancia: $('if-tolerancia').value || '0',
      azar: $('if-azar').value || '0', soloVencidas: $('if-vencidas').checked ? '1' : '0'
    };
  }

  function previa() {
    I.estado('if-estado-plan', 'Revisando el criterio…');
    I.cargando(true);
    I.pedir(datosPlan('previsualizar'), 'POST').then(function (r) {
      var caja = $('if-previa-caja');
      caja.hidden = false;
      var html = '<p><strong>' + I.miles(r.ubicaciones) + '</strong> ubicaciones, <strong>' + I.miles(r.lotes)
        + '</strong> lotes y <strong>' + I.miles(r.piezas) + '</strong> piezas con existencia.</p>';
      if (r.enOtroInventario > 0) {
        html += '<p class="sialss-if__aviso">' + I.miles(r.enOtroInventario) + ' ubicaciones se omiten porque ya están en otro inventario abierto.</p>';
      }
      if (r.ubicaciones > r.maximo) {
        html += '<p class="sialss-if__aviso">Pasa del máximo de ' + I.miles(r.maximo) + ' ubicaciones por inventario: divídalo por zonas.</p>';
      }
      if (r.muestra.length) {
        html += '<p class="sialss-if__muestra">' + r.muestra.map(esc).join(' · ') + (r.ubicaciones > r.muestra.length ? ' …' : '') + '</p>';
      }
      caja.innerHTML = html;
      I.estado('if-estado-plan', r.ubicaciones ? 'Vista previa lista. Si está bien, presione Crear inventario.' : 'El criterio no da ninguna ubicación.',
        r.ubicaciones ? 'ok' : 'aviso');
    }).catch(function (e) {
      I.estado('if-estado-plan', e.message, 'error');
    }).then(function () { I.cargando(false); });
  }

  function crear(ev) {
    ev.preventDefault();
    if (!window.confirm('¿Crear el inventario y congelar la existencia de sus ubicaciones?')) { return; }
    I.cargando(true);
    I.pedir(datosPlan('crear'), 'POST').then(function (r) {
      I.estado('if-estado-plan', r.mensaje, 'ok');
      $('if-previa-caja').hidden = true;
      $('if-descripcion').value = '';
      cargarAbiertos();
    }).catch(function (e) {
      I.estado('if-estado-plan', e.message, 'error');
    }).then(function () { I.cargando(false); });
  }

  function cargarAbiertos() {
    var tb = $('if-abiertos');
    I.pedir({ accion: 'inventarios', estatus: 'ABIERTO' }).then(function (lista) {
      if (!lista.length) {
        I.vacio(tb, 9, 'No hay inventarios abiertos.');
        return;
      }
      tb.innerHTML = lista.map(function (i) {
        var avance = i.contadas + ' de ' + i.ubicaciones + ' ubicaciones contadas'
          + (i.segundoConteo ? '<span class="sialss-if__nota">' + i.segundoConteo + ' en segundo conteo</span>' : '');
        return '<tr><td>' + i.id + '</td><td>' + (i.tipo === 'TOTAL' ? 'Total' : 'Cíclico') + '</td><td>' + esc(i.descripcion)
          + (i.proyecto ? '<span class="sialss-if__nota">' + esc(i.proyecto) + '</span>' : '') + '</td><td>' + esc(i.filtro)
          + '</td><td>' + esc(i.programado) + '</td><td>' + avance + '</td><td class="sialss-if__num">' + i.tolerancia
          + '</td><td>' + esc(i.usuario) + '<span class="sialss-if__nota">' + esc(i.alta) + '</span></td>'
          + '<td class="sialss-if__acciones"><button type="button" class="sialss-boton" data-asignar="' + i.id + '" data-desc="' + esc(i.descripcion)
          + '">Asignar contador</button> <button type="button" class="sialss-boton sialss-boton--peligro" data-cancelar="' + i.id
          + '" data-desc="' + esc(i.descripcion) + '">Cancelar</button></td></tr>';
      }).join('');
      I.estado('if-estado-lista', '');
    }).catch(function (e) {
      I.vacio(tb, 9, e.message);
    });
  }

  function verAbc() {
    I.cargando(true);
    I.pedir({ accion: 'abc', proyecto: $('if-proyecto').value }).then(function (lista) {
      $('if-abc-caja').hidden = false;
      var cuenta = { A: 0, B: 0, C: 0 };
      var vencidas = 0;
      lista.forEach(function (x) { cuenta[x.clase]++; if (x.vencido) { vencidas++; } });
      $('if-abc-resumen').textContent = lista.length ? ('A: ' + cuenta.A + ' · B: ' + cuenta.B + ' · C: ' + cuenta.C
        + ' claves · ' + vencidas + ' ya toca contar') : '';
      if (!lista.length) {
        I.vacio($('if-abc'), 7, 'No hay claves con existencia.');
        return;
      }
      $('if-abc').innerHTML = lista.map(function (x) {
        return '<tr><td>' + I.marca(x.clase, x.clase === 'A' ? 'bloq' : (x.clase === 'B' ? 'si' : 'no')) + '</td><td>' + esc(x.clave)
          + '</td><td>' + esc(x.descripcion) + '</td><td class="sialss-if__num">' + I.miles(x.salidas) + '</td><td class="sialss-if__num">'
          + I.miles(x.existencia) + '</td><td>' + (x.ultimoConteo ? esc(x.ultimoConteo) : 'Nunca') + '</td><td>'
          + (x.vencido ? I.marca('Ya', 'bloq') : esc(x.vence)) + '</td></tr>';
      }).join('');
    }).catch(function (e) {
      $('if-abc-resumen').textContent = e.message;
    }).then(function () { I.cargando(false); });
  }

  function asignar(ev) {
    ev.preventDefault();
    I.cargando(true);
    I.pedir({ accion: 'asignar', id: actual, contador: $('if-contador').value, prefijo: $('if-prefijo').value }, 'POST').then(function (r) {
      I.cerrarModal('if-modal-asignar');
      I.estado('if-estado-lista', 'Inventario ' + actual + ': ' + r.mensaje, 'ok');
      cargarAbiertos();
    }).catch(function (e) {
      window.alert(e.message);
    }).then(function () { I.cargando(false); });
  }

  function cancelar(ev) {
    ev.preventDefault();
    I.cargando(true);
    I.pedir({ accion: 'cancelar', id: actual, motivo: $('if-motivo-cancelar').value }, 'POST').then(function (r) {
      I.cerrarModal('if-modal-cancelar');
      I.estado('if-estado-lista', 'Inventario ' + actual + ': ' + r.mensaje, 'ok');
      cargarAbiertos();
    }).catch(function (e) {
      window.alert(e.message);
    }).then(function () { I.cargando(false); });
  }

  $('if-criterio').addEventListener('change', mostrarCampos);
  $('if-previa').addEventListener('click', previa);
  $('if-plan').addEventListener('submit', crear);
  $('if-ver-abc').addEventListener('click', verAbc);
  $('if-form-asignar').addEventListener('submit', asignar);
  $('if-form-cancelar').addEventListener('submit', cancelar);
  I.prepararModal('if-modal-asignar');
  I.prepararModal('if-modal-cancelar');
  $('if-abiertos').addEventListener('click', function (ev) {
    var b = ev.target.closest('button');
    if (!b) { return; }
    if (b.hasAttribute('data-asignar')) {
      actual = b.getAttribute('data-asignar');
      $('if-asignar-inv').textContent = 'Inventario ' + actual + ': ' + b.getAttribute('data-desc');
      I.abrirModal('if-modal-asignar');
    } else if (b.hasAttribute('data-cancelar')) {
      actual = b.getAttribute('data-cancelar');
      $('if-cancelar-inv').textContent = 'Inventario ' + actual + ': ' + b.getAttribute('data-desc');
      $('if-motivo-cancelar').value = '';
      I.abrirModal('if-modal-cancelar');
    }
  });

  $('if-fecha').value = I.hoy();
  $('if-fecha').min = I.hoy();
  mostrarCampos();
  I.pedir({ accion: 'proyectos' }).then(function (l) {
    l.forEach(function (p) {
      var o = document.createElement('option');
      o.value = p.id;
      o.textContent = p.nombre;
      $('if-proyecto').appendChild(o);
    });
  }).catch(function () { /* sin proyectos: queda "Todos" */ });
  I.pedir({ accion: 'usuarios' }).then(function (l) {
    l.forEach(function (u) {
      var o = document.createElement('option');
      o.value = u.usuario;
      o.textContent = u.usuario + (u.nombre ? ' · ' + u.nombre : '');
      $('if-contador').appendChild(o);
    });
  }).catch(function () { /* sin usuarios: solo "Cualquier contador" */ });
  cargarAbiertos();
})();
