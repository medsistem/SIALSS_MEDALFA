/*
  Prueba de validación de campos de Entrada de Equipos (EntradaEquipos.jsp + js/sialss-entrada-equipos.js), en el navegador.

  Uso: abrir Entrada de Equipos en el ambiente de prueba, pegar este archivo en la consola (F12) y ver la tabla.
  También lo corre la automatización (javascript_tool / Playwright): la última expresión regresa el resumen.
  No guarda nada: solo escribe en los campos, simula escribir (input) y salir del campo (blur), revisa el valor que
  queda, aria-invalid y el mensaje debajo del campo, y al final deja los campos vacíos.
  La validación del servidor está en src/test/java/.../EntradaEquiposServletTest.java (mvn test).
*/
(function () {
  'use strict';
  var $ = function (id) { return document.getElementById(id); };
  if (!$('eq-forma')) { throw new Error('Abra Entrada de Equipos antes de correr esta prueba.'); }

  function hoyMas(dias) {
    var d = new Date();
    d.setDate(d.getDate() + dias);
    d.setMinutes(d.getMinutes() - d.getTimezoneOffset());
    return d.toISOString().slice(0, 10);
  }
  function escribir(id, valor) {
    var c = $(id);
    c.dispatchEvent(new Event('focus'));
    c.value = valor;
    c.dispatchEvent(new Event('input', { bubbles: true }));
    c.dispatchEvent(new Event('blur'));
    return c;
  }
  function error(id) {
    var p = $(id + '-error');
    return p && !p.hidden ? p.textContent : '';
  }

  /* [campo, escrito, valor esperado después de salir del campo, ¿válido?, parte del mensaje de error] */
  var CASOS = [
    ['eq-costo', 'abc', '', true, ''],
    ['eq-costo', '15250.5', '15,250.50', true, ''],
    ['eq-costo', '12.345', '12.34', true, ''],
    ['eq-costo', '1.2.3', '1.23', true, ''],
    ['eq-costo', '$1,000', '1,000.00', true, ''],
    ['eq-costo', '0', '0.00', true, ''],
    ['eq-costo', '999999999999.99', '999,999,999,999.99', true, ''],
    ['eq-costo', '1000000000000', '1000000000000', false, 'demasiado grande'],
    ['eq-serie', 'ab c-1/x.y_z', 'ABC-1/X.Y_Z', true, ''],
    ['eq-serie', 'ñu#12', 'U12', true, ''],
    ['eq-serie', '--/', '--/', false, 'al menos una letra o número'],
    ['eq-cb', 'ab-12 34', 'AB1234', true, ''],
    ['eq-cb', 'ab1', 'AB1', false, 'al menos 4 caracteres'],
    ['eq-tarima', 't 1-a/b', 'T1-AB', true, ''],
    ['eq-oc', 'oc  12<>', 'OC 12', true, ''],
    ['eq-remision', '  rem-01/a  ', 'REM-01/A', true, ''],
    ['eq-categoria', 'Anestesia <b>  general', 'Anestesia b general', true, ''],
    ['eq-tarimas-c', '12a3', '123', true, ''],
    ['eq-piezas-xc', '-5.5', '55', true, ''],
    ['eq-resto', '1,000', '1000', true, '']
  ];
  var resultados = [];
  function registrar(campo, escrito, esperado, valido, msj) {
    var c = $(campo), obtenido = c.value, invalido = c.getAttribute('aria-invalid') === 'true', e = error(campo);
    var ok = obtenido === esperado && invalido === !valido && (valido ? !e : e.indexOf(msj) >= 0);
    resultados.push({ campo: campo, escrito: escrito, esperado: esperado + (valido ? '' : ' (inválido)'),
      obtenido: obtenido + (invalido ? ' (inválido: ' + e + ')' : ''), resultado: ok ? 'OK' : 'FALLA' });
  }
  CASOS.forEach(function (k) {
    escribir(k[0], k[1]);
    registrar(k[0], k[1], k[2], k[3], k[4]);
  });

  // Fechas: compra no futura; garantía no antes de la compra.
  escribir('eq-garantia', '');
  escribir('eq-compra', hoyMas(1));
  registrar('eq-compra', hoyMas(1), hoyMas(1), false, 'no puede ser futura');
  escribir('eq-compra', '2026-01-10');
  escribir('eq-garantia', '2026-01-09');
  registrar('eq-garantia', '2026-01-09 con compra 2026-01-10', '2026-01-09', false, 'antes de la fecha de compra');
  escribir('eq-garantia', '2028-01-10');
  registrar('eq-garantia', '2028-01-10', '2028-01-10', true, '');
  resultados.push({ campo: 'eq-garantia', escrito: '(min)', esperado: '2026-01-10', obtenido: $('eq-garantia').min,
    resultado: $('eq-garantia').min === '2026-01-10' ? 'OK' : 'FALLA' });

  // Guardar con un campo inválido: el formulario no se envía y avisa.
  var envios = 0, fetchOriginal = window.fetch;
  window.fetch = function (url) { if (String(url).indexOf('/EntradaEquipos') >= 0 && arguments[1] && arguments[1].method === 'POST') { envios++; return new Promise(function () {}); } return fetchOriginal.apply(this, arguments); };
  try {
    escribir('eq-cb', 'ab1');
    $('eq-forma').dispatchEvent(new Event('submit', { cancelable: true, bubbles: true }));
    var estado = ($('eq-estado') || document.querySelector('[role=status]') || {}).textContent || '';
    resultados.push({ campo: '(guardar)', escrito: 'CB inválido', esperado: 'no envía y avisa', obtenido: envios + ' envíos; ' + estado.trim(),
      resultado: envios === 0 && /Falta|Revise/.test(estado) ? 'OK' : 'FALLA' });
  } finally {
    window.fetch = fetchOriginal;
  }

  // Limpiar lo que escribió la prueba.
  CASOS.map(function (k) { return k[0]; }).concat(['eq-compra', 'eq-garantia']).forEach(function (id) { escribir(id, ''); });

  var fallas = resultados.filter(function (r) { return r.resultado !== 'OK'; }).length;
  if (window.console && console.table) { console.table(resultados); }
  return { total: resultados.length, ok: resultados.length - fallas, fallas: fallas, detalle: resultados };
})();
