/* Entrada de equipos (EntradaEquipos.jsp). Sin dependencias. Servlet /EntradaEquipos. */
(function () {
  'use strict';
  var CTX = document.currentScript.getAttribute('data-ctx');
  var $ = function (id) { return document.getElementById(id); };
  var OTRA = '__otra__';

  function estado(t, tipo) {
    var e = $('eq-estado');
    e.textContent = t || '';
    e.className = 'sialss-mr__estado' + (tipo ? ' sialss-mr__estado--' + tipo : '');
  }

  function respuesta(r) {
    return r.json().catch(function () { return {}; }).then(function (j) {
      if (!r.ok) { throw new Error(j.error || 'No se pudo completar (' + r.status + ').'); }
      return j;
    });
  }

  function pedir(params) {
    return fetch(CTX + '/EntradaEquipos?' + new URLSearchParams(params), {
      headers: { 'Accept': 'application/json', 'X-Requested-With': 'XMLHttpRequest' }, credentials: 'same-origin'
    }).then(respuesta);
  }

  function opciones(select, lista, vacio, conOtra) {
    select.innerHTML = '';
    var o = document.createElement('option');
    o.value = ''; o.textContent = vacio; select.appendChild(o);
    lista.forEach(function (x) {
      var op = document.createElement('option');
      op.value = x.id; op.textContent = x.nombre; select.appendChild(op);
    });
    if (conOtra) {
      var n = document.createElement('option');
      n.value = OTRA; n.textContent = '— Otra (escribir) —'; select.appendChild(n);
    }
  }

  function enlazarOtra(select, texto) {
    select.addEventListener('change', function () {
      var otra = select.value === OTRA;
      texto.hidden = !otra;
      if (otra) { texto.focus(); } else { texto.value = ''; }
    });
  }

  // Catálogos ----------------------------------------------------------------------
  pedir({ accion: 'catalogos' }).then(function (c) {
    opciones($('eq-marca'), c.marcas, '-- Seleccione --', true);
    modelos = c.modelos || [];
    filtrarModelos();
    opciones($('eq-proyecto'), c.proyectos, '-- Seleccione --');
    opciones($('eq-origen'), c.origenes, '-- Seleccione --');
    opciones($('eq-proveedor'), c.proveedores, '-- Seleccione --');
    ubicaciones = c.ubicaciones;
    filtrarUbicaciones();
    var cond = $('eq-condicion');
    c.condiciones.forEach(function (x) { var o = document.createElement('option'); o.value = x; o.textContent = x; cond.appendChild(o); });
    // Estado del lote: DISPONIBLE por defecto (también al limpiar el formulario).
    var est = $('eq-estatus');
    (c.estatus || []).forEach(function (x) {
      var o = document.createElement('option'); o.value = x.id; o.textContent = x.nombre;
      if (String(x.id) === String(c.estatusDefecto)) { o.selected = true; o.defaultSelected = true; }
      est.appendChild(o);
    });
    var dl = $('eq-categorias');
    c.categorias.forEach(function (x) { var o = document.createElement('option'); o.value = x; dl.appendChild(o); });
  }).catch(function (e) { estado(e.message, 'error'); });
  // Ubicaciones de ingreso (tb_ubicanueva): generales ('-') y las del proyecto elegido.
  var ubicaciones = [];
  function filtrarUbicaciones() {
    var sel = $('eq-ubicacion'), antes = sel.value, proyecto = $('eq-proyecto').value;
    var lista = ubicaciones.filter(function (u) { return u.proyecto === '-' || u.proyecto === proyecto; });
    opciones(sel, lista, lista.length ? '-- Seleccione --' : 'Sin ubicaciones de ingreso');
    if (lista.some(function (u) { return u.id === antes; })) { sel.value = antes; }
    else if (lista.length) { sel.value = lista[0].id; }
  }
  $('eq-proyecto').addEventListener('change', filtrarUbicaciones);
  // Modelos (tb_modelo): los de la marca elegida y los que no tienen marca; con «Otra» marca, solo los sin marca.
  var modelos = [];
  function filtrarModelos() {
    var sel = $('eq-modelo'), antes = sel.value, marca = $('eq-marca').value;
    var lista = modelos.filter(function (m) {
      if (!marca) { return true; }
      if (marca === OTRA) { return !m.marca; }
      return !m.marca || m.marca === marca;
    });
    opciones(sel, lista, '-- Sin modelo --', true);
    if (antes === OTRA || lista.some(function (m) { return m.id === antes; })) { sel.value = antes; }
  }
  $('eq-marca').addEventListener('change', filtrarModelos);
  // Al elegir un modelo con categoría, la propone si el campo está vacío.
  $('eq-modelo').addEventListener('change', function () {
    var id = $('eq-modelo').value, cat = $('eq-categoria');
    var m = modelos.filter(function (x) { return x.id === id; })[0];
    if (m && m.categoria && !cat.value.trim()) { cat.value = m.categoria; }
  });
  enlazarOtra($('eq-marca'), $('eq-marca-nueva'));
  enlazarOtra($('eq-modelo'), $('eq-modelo-nuevo'));

  // Búsqueda de insumo por clave o descripción ------------------------------------------
  var espera = null;
  function elegir(x) {
    $('eq-clave').value = x.clave;
    $('eq-elegido').textContent = x.clave + ' · ' + x.descripcion;
    $('eq-resultados').innerHTML = '';
    $('eq-buscar').value = '';
  }
  $('eq-buscar').addEventListener('input', function () {
    clearTimeout(espera);
    var t = this.value.trim();
    if (t.length < 2) { $('eq-resultados').innerHTML = ''; return; }
    espera = setTimeout(function () {
      pedir({ accion: 'insumos', texto: t }).then(function (r) {
        var ul = $('eq-resultados');
        ul.innerHTML = '';
        if (!r.insumos.length) {
          var li = document.createElement('li'); li.className = 'sialss-mr__vacio'; li.textContent = 'Sin resultados.'; ul.appendChild(li);
          return;
        }
        r.insumos.forEach(function (x) {
          var li = document.createElement('li');
          var b = document.createElement('button');
          b.type = 'button'; b.textContent = x.clave + ' · ' + x.descripcion;
          b.addEventListener('click', function () { elegir(x); $('eq-marca').focus(); });
          li.appendChild(b); ul.appendChild(li);
        });
      }).catch(function (e) { estado(e.message, 'error'); });
    }, 250);
  });
  $('eq-buscar').addEventListener('keydown', function (e) {
    if (e.key === 'Enter') {
      e.preventDefault();
      var primero = $('eq-resultados').querySelector('button');
      if (primero) { primero.click(); }
    }
  });

  // Generar CB (y serie si está vacía) ------------------------------------------------
  $('eq-generar-cb').addEventListener('click', function () {
    var b = this;
    b.disabled = true;
    pedir({ accion: 'cb' }).then(function (r) {
      $('eq-cb').value = r.cb;
      if (!$('eq-serie').value.trim()) { $('eq-serie').value = r.cb; }
      estado('Código generado: ' + r.cb + '.', 'ok');
    }).catch(function (e) { estado(e.message, 'error'); }).then(function () { b.disabled = false; });
  });

  // Empaque: mismo cálculo que la Entrada Manual (captura.jsp, totalPiezas) ----------------
  function num(id) { var v = parseInt(($(id).value || '').replace(/,/g, ''), 10); return isNaN(v) || v < 0 ? 0 : v; }
  function miles(n) { return n.toLocaleString('es-MX'); }
  function empaque() {
    var tc = num('eq-tarimas-c'), cxt = num('eq-cajas-xt'), pxc = num('eq-piezas-xc'),
        ti = num('eq-tarimas-i'), ci = num('eq-cajas-i'), resto = num('eq-resto');
    var vacio = !(tc || cxt || pxc || ti || ci || resto);
    var cajas = tc * cxt + ci;
    var piezas = vacio ? 1 : cajas * pxc + resto;
    var tarimas = tc + ti;
    if (tarimas === 0 && (resto > 0 || vacio)) { tarimas = vacio ? 0 : 1; }
    $('eq-total-tarimas').textContent = miles(tarimas);
    $('eq-total-cajas').textContent = miles(cajas + (resto > 0 ? 1 : 0));
    $('eq-total-piezas').textContent = miles(piezas);
    // Con una pieza es número de serie; con varias, lote.
    $('eq-serie-etiqueta').textContent = piezas === 1 ? 'No. de serie' : 'Lote';
    $('eq-serie-ayuda').textContent = piezas === 1
      ? 'Si no tiene, use "Generar CB": el código queda también como serie.'
      : 'Son ' + miles(piezas) + ' piezas: escriba el lote; si no tiene, se usa el código de barras.';
    return piezas;
  }
  Array.prototype.forEach.call(document.querySelectorAll('.eq-empaque'), function (el) {
    el.addEventListener('input', empaque);
  });

  // Formatos de Reimpresión de compras (acuse, marbetes de tarimas y de cajas) -----------------
  function ligas(x) {
    var base = { F_FolRemi: x.remision, F_OrdCom: x.oc, fol_gnkl: x.compra };
    function url(pagina, extra) { return CTX + '/' + pagina + '?' + new URLSearchParams(Object.assign({}, base, extra)); }
    return {
      acuse: url('reimpReporte.jsp', { fecha: x.fechaCompra }),
      tarimasC: url('reimp_marbete.jsp', { Ban: 1 }),
      tarimasA: url('reimp_marbete.jsp', { Ban: 2 }),
      cajas: url('reimp_marbeteCajas.jsp', { Ban: 2 })
    };
  }
  function abrir(ev) {
    var v = window.open(this.href, 'sialss-formato-equipo', 'width=1000,height=800,left=60,top=40');
    if (v) { ev.preventDefault(); v.focus(); }
  }
  function mostrarFormatos(x) {
    var l = ligas(x);
    Array.prototype.forEach.call($('eq-formatos').querySelectorAll('a[data-formato]'), function (a) {
      a.href = l[a.getAttribute('data-formato')];
      a.onclick = abrir;
    });
    $('eq-formatos').hidden = false;
  }

  // Últimas entradas ------------------------------------------------------------------
  function celda(t) { var td = document.createElement('td'); td.textContent = t == null ? '' : t; return td; }
  function recientes() {
    pedir({ accion: 'recientes' }).then(function (r) {
      var tb = $('eq-recientes');
      tb.innerHTML = '';
      if (!r.equipos.length) {
        var tr = document.createElement('tr'); var td = celda('Todavía no hay entradas de equipos.');
        td.colSpan = 15; td.className = 'sialss-mr__vacio'; tr.appendChild(td); tb.appendChild(tr);
        return;
      }
      r.equipos.forEach(function (x) {
        var tr = document.createElement('tr');
        [x.fecha, x.clave, x.descripcion, x.serie, x.cb, x.marca, x.modelo, x.categoria, x.condicion, x.estatus, x.costo, x.piezas, x.ubicacion, x.folio]
          .forEach(function (v) { tr.appendChild(celda(v)); });
        var td = document.createElement('td');
        if (x.compra) {
          var l = ligas(x), div = document.createElement('div');
          div.className = 'eq-formatos-fila';
          [['acuse', 'Acuse'], ['tarimasC', 'Tarimas C'], ['tarimasA', 'Tarimas A'], ['cajas', 'Cajas']].forEach(function (f) {
            var a = document.createElement('a');
            a.href = l[f[0]]; a.target = '_blank'; a.rel = 'noopener'; a.textContent = f[1]; a.onclick = abrir;
            div.appendChild(a);
          });
          td.appendChild(div);
        } else {
          td.textContent = 'Sin compra';
        }
        tr.appendChild(td);
        tb.appendChild(tr);
      });
    }).catch(function (e) { estado(e.message, 'error'); });
  }
  recientes();
  empaque();

  // Validación por campo -------------------------------------------------------------
  // Cada campo acepta solo lo que su función permite (al escribir se quitan los caracteres que no van) y al salir del
  // campo se revisa; el error sale debajo del campo. El servidor vuelve a validar al guardar.
  var COSTO_MAX = 999999999999.99; // tb_equipo.F_Costo DECIMAL(14,2)
  function hoy() { var d = new Date(); d.setMinutes(d.getMinutes() - d.getTimezoneOffset()); return d.toISOString().slice(0, 10); }
  function avisoDe(campo) {
    var id = campo.id + '-error', p = $(id);
    if (!p) {
      p = document.createElement('p');
      p.id = id;
      p.className = 'sialss-filtros__ayuda sialss-campo-error';
      p.setAttribute('role', 'alert');
      campo.insertAdjacentElement('afterend', p);
      campo.setAttribute('aria-describedby', ((campo.getAttribute('aria-describedby') || '') + ' ' + id).trim());
    }
    return p;
  }
  function marcar(campo, error) {
    var p = avisoDe(campo);
    p.textContent = error || '';
    p.hidden = !error;
    campo.setAttribute('aria-invalid', error ? 'true' : 'false');
    return !error;
  }
  /* Quita lo que no va sin mover el cursor al final si no hubo cambio. */
  function filtrar(campo, quitar, mayusculas) {
    var v = campo.value, n = v.replace(quitar, '');
    if (mayusculas) { n = n.toUpperCase(); }
    if (n !== v) {
      var pos = Math.max(0, (campo.selectionStart || n.length) - (v.length - n.length));
      campo.value = n;
      try { campo.setSelectionRange(pos, pos); } catch (e) { /* type=date/number */ }
    }
  }
  var REGLAS = {
    'eq-costo': {
      escribir: function (c) {
        filtrar(c, /[^0-9.]/g);
        var partes = c.value.split('.');
        if (partes.length > 2) { c.value = partes.shift() + '.' + partes.join(''); }
        var m = c.value.match(/^(\d*)(?:\.(\d*))?$/);
        if (m && m[2] && m[2].length > 2) { c.value = m[1] + '.' + m[2].slice(0, 2); }
      },
      revisar: function (c) {
        var v = c.value.replace(/,/g, '').trim();
        if (!v) { return marcar(c, ''); }
        if (!/^\d+(\.\d{1,2})?$/.test(v)) { return marcar(c, 'Escriba solo números, con máximo 2 decimales (ejemplo: 15250.50).'); }
        var n = Number(v);
        if (n > COSTO_MAX) { return marcar(c, 'El costo es demasiado grande (máximo 999,999,999,999.99).'); }
        c.value = n.toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
        return marcar(c, '');
      },
      alEnfocar: function (c) { c.value = c.value.replace(/,/g, ''); }
    },
    'eq-serie': {
      escribir: function (c) { filtrar(c, /[^A-Za-z0-9\-_/.]/g, true); },
      revisar: function (c) {
        return marcar(c, c.value && !/[A-Z0-9]/.test(c.value) ? 'La serie debe tener al menos una letra o número.' : '');
      }
    },
    'eq-cb': {
      escribir: function (c) { filtrar(c, /[^A-Za-z0-9]/g, true); },
      revisar: function (c) { return marcar(c, c.value && c.value.length < 4 ? 'El código de barras debe tener al menos 4 caracteres.' : ''); }
    },
    'eq-tarima': {
      escribir: function (c) { filtrar(c, /[^A-Za-z0-9\-]/g, true); },
      revisar: function (c) { return marcar(c, ''); }
    },
    'eq-oc': {
      escribir: function (c) { filtrar(c, /[^A-Za-z0-9\-_/. ]/g, true); },
      revisar: function (c) { c.value = c.value.replace(/\s+/g, ' ').trim(); return marcar(c, ''); }
    },
    'eq-remision': {
      escribir: function (c) { filtrar(c, /[^A-Za-z0-9\-_/. ]/g, true); },
      revisar: function (c) { c.value = c.value.replace(/\s+/g, ' ').trim(); return marcar(c, ''); }
    },
    'eq-compra': {
      revisar: function (c) {
        var ok = marcar(c, c.value && c.value > hoy() ? 'La fecha de compra no puede ser futura.' : '');
        $('eq-garantia').min = c.value || '';
        if ($('eq-garantia').value) { REGLAS['eq-garantia'].revisar($('eq-garantia')); }
        return ok;
      }
    },
    'eq-garantia': {
      revisar: function (c) {
        var compra = $('eq-compra').value;
        return marcar(c, c.value && compra && c.value < compra ? 'La garantía no puede terminar antes de la fecha de compra.' : '');
      }
    }
  };
  ['eq-marca-nueva', 'eq-modelo-nuevo', 'eq-categoria'].forEach(function (id) {
    REGLAS[id] = {
      escribir: function (c) { filtrar(c, /[<>{}\[\]|\\^~`]/g); },
      revisar: function (c) { c.value = c.value.replace(/\s+/g, ' ').trim(); return marcar(c, ''); }
    };
  });
  Array.prototype.forEach.call(document.querySelectorAll('.eq-empaque'), function (c) {
    c.setAttribute('maxlength', '7');
    REGLAS[c.id] = {
      escribir: function (x) { filtrar(x, /[^0-9]/g); },
      revisar: function (x) { return marcar(x, ''); }
    };
  });
  $('eq-compra').max = hoy();
  Object.keys(REGLAS).forEach(function (id) {
    var c = $(id), r = REGLAS[id];
    if (!c) { return; }
    if (r.escribir) { c.addEventListener('input', function () { r.escribir(c); if (c.getAttribute('aria-invalid') === 'true') { r.revisar(c); } }); }
    c.addEventListener('blur', function () { r.revisar(c); });
    c.addEventListener('change', function () { r.revisar(c); });
    if (r.alEnfocar) { c.addEventListener('focus', function () { r.alEnfocar(c); }); }
  });
  function camposValidos() {
    var primero = null;
    Object.keys(REGLAS).forEach(function (id) {
      var c = $(id);
      if (c && !c.hidden && !REGLAS[id].revisar(c) && !primero) { primero = c; }
    });
    if (primero) { primero.focus(); }
    return !primero;
  }

  // Guardar ------------------------------------------------------------------------
  function limpiarEquipo() {
    ['eq-clave', 'eq-serie', 'eq-cb', 'eq-costo', 'eq-tarima', 'eq-compra', 'eq-garantia', 'eq-accesorios', 'eq-notas',
     'eq-marca-nueva', 'eq-modelo-nuevo', 'eq-tarimas-c', 'eq-cajas-xt', 'eq-piezas-xc', 'eq-tarimas-i', 'eq-cajas-i', 'eq-resto']
      .forEach(function (id) { $(id).value = ''; marcar($(id), ''); });
    empaque();
    $('eq-elegido').textContent = '';
    $('eq-buscar').focus();
  }
  $('eq-limpiar').addEventListener('click', function () { limpiarEquipo(); estado(''); });

  $('eq-forma').addEventListener('submit', function (ev) {
    ev.preventDefault();
    var faltan = [];
    if (!$('eq-clave').value) { faltan.push('el equipo'); }
    if (!$('eq-marca').value || ($('eq-marca').value === OTRA && !$('eq-marca-nueva').value.trim())) { faltan.push('la marca'); }
    ['eq-proyecto', 'eq-origen', 'eq-proveedor', 'eq-ubicacion'].forEach(function (id) {
      if (!$(id).value.trim()) { faltan.push($(id).labels[0].firstChild.textContent.trim().toLowerCase()); }
    });
    if (faltan.length) { estado('Falta: ' + faltan.join(', ') + '.', 'error'); return; }
    if (!camposValidos()) { estado('Revise los campos marcados en rojo.', 'error'); return; }

    var datos = new URLSearchParams(new FormData(this));
    if (datos.get('costo')) { datos.set('costo', datos.get('costo').replace(/,/g, '')); }
    if (datos.get('marca') === OTRA) { datos.delete('marca'); }
    if (datos.get('modelo') === OTRA) { datos.delete('modelo'); }
    var boton = $('eq-guardar');
    boton.disabled = true;
    estado('Guardando…');
    fetch(CTX + '/EntradaEquipos', {
      method: 'POST', body: datos, credentials: 'same-origin',
      headers: { 'Accept': 'application/json', 'X-Requested-With': 'XMLHttpRequest' }
    }).then(respuesta).then(function (r) {
      estado('Entrada guardada: ' + miles(r.piezas) + (r.piezas === 1 ? ' pieza, serie ' : ' piezas, lote ') + r.serie + ', CB ' + r.cb
        + ', folio de lote ' + r.folio + ', documento ' + r.documento + ' (OC ' + r.oc + ', remisión ' + r.remision + ').', 'ok');
      mostrarFormatos(r);
      limpiarEquipo();
      recientes();
  empaque();
    }).catch(function (e) { estado(e.message, 'error'); }).then(function () { boton.disabled = false; });
  });
})();
