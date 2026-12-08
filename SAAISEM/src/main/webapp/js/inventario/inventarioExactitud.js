/*
 * Document   : inventarioExactitud.js
 * Created on : 08/12/2026
 * Author     : sistemas_cedis
 * Updated on : 08/12/2026
 *
 * Reporte de Exactitud (InventarioExactitud.jsp): por inventario y por contador entre dos fechas de alta.
 */
(function () {
  'use strict';
  var I = window.SialssInv;
  var $ = I.$;
  var esc = I.esc;

  function hace(meses) {
    var d = new Date();
    d.setMonth(d.getMonth() - meses);
    return d.getFullYear() + '-' + ('0' + (d.getMonth() + 1)).slice(-2) + '-' + ('0' + d.getDate()).slice(-2);
  }

  function pct(v) {
    return I.marca(v + ' %', v >= 98 ? 'si' : (v >= 95 ? 'no' : 'bloq'));
  }

  function consultar(ev) {
    if (ev) { ev.preventDefault(); }
    I.cargando(true);
    I.pedir({ accion: 'exactitud', desde: $('if-desde').value, hasta: $('if-hasta').value }).then(function (r) {
      var sob = 0;
      var fal = 0;
      var isob = 0;
      var ifal = 0;
      r.inventarios.forEach(function (i) { sob += i.sobrante; fal += i.faltante; isob += i.importeSobrante; ifal += i.importeFaltante; });
      $('if-kpis').innerHTML = '<div class="sialss-if__kpi"><span>Exactitud</span><strong>' + r.exactitud + ' %</strong><small>'
        + I.miles(r.renglones) + ' lotes contados</small></div><div class="sialss-if__kpi"><span>Inventarios</span><strong>' + r.inventarios.length
        + '</strong></div><div class="sialss-if__kpi"><span>Sobrante</span><strong>+' + I.miles(sob) + ' pzas</strong><small>' + I.dinero(isob)
        + '</small></div><div class="sialss-if__kpi sialss-if__kpi--error"><span>Faltante</span><strong>-' + I.miles(fal) + ' pzas</strong><small>'
        + I.dinero(ifal) + '</small></div>';
      var tb = $('if-inventarios');
      if (!r.inventarios.length) {
        I.vacio(tb, 12, 'No hay inventarios con conteos en esas fechas.');
      } else {
        tb.innerHTML = r.inventarios.map(function (i) {
          return '<tr><td>' + i.id + '</td><td>' + esc(i.descripcion) + '<span class="sialss-if__nota">' + (i.tipo === 'TOTAL' ? 'Total' : 'Cíclico')
            + '</span></td><td>' + esc(i.alta) + '</td><td>' + I.estatusInventario(i.estatus) + '</td><td class="sialss-if__num">'
            + I.miles(i.contados) + ' de ' + I.miles(i.renglones) + '</td><td class="sialss-if__num">' + pct(i.exactitud) + '</td><td class="sialss-if__num">'
            + I.miles(i.sistema) + '</td><td class="sialss-if__num">' + I.miles(i.contado) + '</td><td class="sialss-if__num sialss-if__mas">+'
            + I.miles(i.sobrante) + '<span class="sialss-if__nota">' + I.dinero(i.importeSobrante) + '</span></td><td class="sialss-if__num sialss-if__menos">-'
            + I.miles(i.faltante) + '<span class="sialss-if__nota">' + I.dinero(i.importeFaltante) + '</span></td><td>' + esc(i.documento)
            + '</td><td class="sialss-if__acciones"><a class="sialss-boton" href="' + I.ctx + '/InventarioActa.jsp?id=' + i.id
            + '" target="_blank" rel="noopener">Acta</a> <a class="sialss-boton" href="' + I.ctx + '/InventarioFisico?accion=excel&id=' + i.id
            + '">Excel</a></td></tr>';
        }).join('');
      }
      var tc = $('if-contadores');
      if (!r.contadores.length) {
        I.vacio(tc, 5, 'Sin conteos en esas fechas.');
      } else {
        tc.innerHTML = r.contadores.map(function (x) {
          return '<tr><td>' + esc(x.contador) + '</td><td class="sialss-if__num">' + x.inventarios + '</td><td class="sialss-if__num">'
            + I.miles(x.renglones) + '</td><td class="sialss-if__num">' + I.miles(x.acertados) + '</td><td class="sialss-if__num">'
            + pct(x.exactitud) + '</td></tr>';
        }).join('');
      }
      I.estado('if-estado', '');
    }).catch(function (e) {
      I.estado('if-estado', e.message, 'error');
    }).then(function () { I.cargando(false); });
  }

  $('if-desde').value = hace(3);
  $('if-hasta').value = I.hoy();
  $('if-filtros').addEventListener('submit', consultar);
  consultar();
})();
