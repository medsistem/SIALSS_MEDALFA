/* Agenda de citas de entrega de proveedores (CitasEntrega.jsp). Datos: /CitasEntrega (JSON).
   Las reglas (días hábiles, reparto de entregas, duración, cruces) viven en el servidor (ReglasCita); aquí solo se
   muestran y se marcan los horarios ocupados para elegir. */
(function () {
  'use strict';
  var raiz = document.getElementById('ci');
  if (!raiz) { return; }
  var CTX = raiz.getAttribute('data-ctx') || '';
  var URL_API = CTX + '/CitasEntrega';
  var $ = function (id) { return document.getElementById(id); };
  var nf = new Intl.NumberFormat('es-MX');
  var MESES = ['enero', 'febrero', 'marzo', 'abril', 'mayo', 'junio', 'julio', 'agosto', 'septiembre', 'octubre', 'noviembre', 'diciembre'];
  var DIAS = ['Lun', 'Mar', 'Mié', 'Jue', 'Vie', 'Sáb', 'Dom'];

  var conf = { inicio: '08:00', fin: '17:00', paso: 30, hoy: null };
  var vehiculos = [];
  var oc = null;            // detalle de la OC elegida
  var mesVista = null;      // {anio, mes}
  var diaElegido = null;    // 'aaaa-mm-dd'
  var citasDia = [];        // citas activas del día elegido
  var editando = null;      // cita que se reprograma

  function el(tag, texto, clase) {
    var n = document.createElement(tag);
    if (texto != null) { n.textContent = texto; }
    if (clase) { n.className = clase; }
    return n;
  }
  function estado(t, tipo) {
    var e = $('ci-estado');
    e.textContent = t || '';
    e.className = 'sialss-mr__estado' + (tipo ? ' sialss-mr__estado--' + tipo : '');
  }
  function minutos(h) { var x = h.split(':'); return parseInt(x[0], 10) * 60 + parseInt(x[1], 10); }
  function hhmm(m) { return ('0' + Math.floor(m / 60)).slice(-2) + ':' + ('0' + (m % 60)).slice(-2); }
  function dma(iso) { var x = iso.split('-'); return x[2] + '/' + x[1] + '/' + x[0]; }
  function duracion(m) {
    var h = Math.floor(m / 60), r = m % 60;
    return (h ? h + (h === 1 ? ' hora' : ' horas') : '') + (h && r ? ' ' : '') + (r ? r + ' min' : '');
  }

  function api(params, post) {
    var cuerpo = new URLSearchParams(params);
    var op = post
      ? { method: 'POST', body: cuerpo, headers: { 'X-Requested-With': 'XMLHttpRequest' }, credentials: 'same-origin' }
      : { headers: { 'X-Requested-With': 'XMLHttpRequest' }, credentials: 'same-origin' };
    return fetch(post ? URL_API : URL_API + '?' + cuerpo.toString(), op).then(function (r) {
      return r.json().catch(function () { return {}; }).then(function (j) {
        if (r.status === 401) { j.error = j.error || 'Su sesión terminó. Vuelva a iniciar sesión.'; }
        if (!r.ok) { var e = new Error(j.error || 'No se pudo completar la operación.'); e.estado = r.status; e.datos = j; throw e; }
        return j;
      });
    });
  }

  /* ---------------------------------------------------------------- diálogo */
  function dialogo(titulo, cuerpo, boton, pideMotivo) {
    var d = $('ci-dlg');
    $('ci-dlg-titulo').textContent = titulo;
    var c = $('ci-dlg-cuerpo');
    c.innerHTML = '';
    (Array.isArray(cuerpo) ? cuerpo : [cuerpo]).forEach(function (n) { c.appendChild(typeof n === 'string' ? el('p', n) : n); });
    $('ci-dlg-si').textContent = boton;
    $('ci-dlg-motivo').hidden = !pideMotivo;
    $('ci-dlg-texto').value = '';
    return new Promise(function (ok) {
      d.addEventListener('close', function f() {
        d.removeEventListener('close', f);
        ok(d.returnValue === 'si' ? { si: true, motivo: $('ci-dlg-texto').value } : { si: false });
      });
      d.returnValue = '';
      d.showModal();
      (pideMotivo ? $('ci-dlg-texto') : $('ci-dlg-si')).focus();
    });
  }

  /* ---------------------------------------------------------------- órdenes */
  function cargarOrdenes(seleccion) {
    return api({ accion: 'ordenes' }).then(function (j) { pintarOrdenes(j.ordenes, seleccion); });
  }
  function pintarOrdenes(lista, seleccion) {
    var s = $('ci-oc');
    s.innerHTML = '';
    s.appendChild(new Option(lista.length ? '— Elija una orden (' + lista.length + ') —' : 'No hay órdenes abiertas por agendar', ''));
    lista.forEach(function (o) {
      var t = o.oc + ' · ' + o.proveedor + ' · entrega ' + o.fechaEntrega + ' · citas ' + o.agendadas + ' de ' + o.entregas;
      s.appendChild(new Option(t, o.oc));
    });
    if (seleccion) { s.value = seleccion; }
  }

  function cargarOC(extra, silencioso) {
    var clave = $('ci-oc').value;
    if (!clave) { oc = null; pintarOC(); return Promise.resolve(); }
    var p = { accion: 'oc', oc: clave };
    Object.keys(extra || {}).forEach(function (k) { if (extra[k] != null && extra[k] !== '') { p[k] = extra[k]; } });
    if (!silencioso) { estado('Calculando la recomendación…'); }
    return api(p).then(function (j) {
      oc = j;
      if (!silencioso) { estado(''); }
      pintarOC();
    }).catch(function (e) { estado(e.message, 'error'); });
  }

  function dato(dl, titulo, valor) {
    dl.appendChild(el('dt', titulo));
    dl.appendChild(el('dd', valor));
  }

  function pintarOC() {
    var hay = !!oc;
    $('ci-resumen').hidden = !hay;
    $('ci-reco').hidden = !hay;
    $('ci-form').hidden = !hay;
    $('ci-citas-oc').hidden = !hay;
    if (!hay) { return; }
    var dl = $('ci-resumen');
    dl.innerHTML = '';
    dato(dl, 'Proveedor', oc.proveedor || oc.claveProveedor);
    dato(dl, 'Proyecto', oc.proyecto);
    dato(dl, 'Fecha de la OC', oc.fechaOC);
    dato(dl, 'Fecha de entrega', oc.fechaEntrega + (oc.hora ? ' · ' + oc.hora : ''));
    dato(dl, 'Vencimiento', oc.vencimiento || '—');
    dato(dl, 'Entregas', oc.entregas + ' programadas · ' + oc.agendadas + ' con cita · ' + oc.remisiones + ' recibidas');
    dato(dl, 'Piezas', nf.format(oc.piezas) + ' en ' + oc.claves + (oc.claves === 1 ? ' clave' : ' claves') + ' · ' + nf.format(oc.pendientes) + ' pendientes');

    var r = oc.recomendacion;
    var reco = $('ci-reco-texto');
    var ops = $('ci-opciones');
    ops.innerHTML = '';
    var avisos = $('ci-avisos');
    avisos.innerHTML = '';
    (r.avisos || []).forEach(function (a) { avisos.appendChild(el('li', a)); });
    var veh = vehiculos.filter(function (v) { return v.id === r.vehiculo; })[0];
    if (r.completa) {
      reco.textContent = 'Todas las entregas de esta orden ya tienen cita.';
    } else {
      reco.textContent = (editando ? 'Reprogramar la entrega ' : 'Entrega ') + r.numero + ' de ' + oc.entregas
        + ': le tocaba el ' + r.objetivoTexto + '. ' + (veh ? veh.nombre : 'Vehículo') + ', ' + duracion(r.minutos)
        + ' para ' + nf.format(r.piezas) + ' piezas estimadas. Elija un horario:';
      r.opciones.forEach(function (o, i) {
        var b = el('button', null, 'sialss-citas__opcion');
        b.type = 'button';
        b.appendChild(el('strong', o.fechaTexto));
        b.appendChild(el('span', o.inicio + ' a ' + o.fin));
        if (i === 0) { b.appendChild(el('em', 'Recomendado')); }
        b.setAttribute('aria-pressed', 'false');
        b.addEventListener('click', function () { elegirOpcion(o, b); });
        ops.appendChild(b);
      });
    }
    // Formulario
    $('ci-form').hidden = !!r.completa && !editando;
    $('ci-form-titulo').textContent = editando ? '2. Reprogramar la entrega ' + editando.entrega : '2. Cita';
    $('ci-guardar').textContent = editando ? 'Guardar cambios' : 'Agendar cita';
    $('ci-nueva').hidden = !editando;
    if (!editando) {
      $('ci-id').value = '';
      $('ci-vehiculo').value = r.vehiculo || '';
      $('ci-minutos').value = r.minutos || '';
      $('ci-piezas').value = r.piezas || 0;
      $('ci-obs').value = '';
    }
    if (r.opciones && r.opciones.length) {
      elegirOpcion(r.opciones[0], ops.firstChild);
    }
    pintarCitasOC();
  }

  function elegirOpcion(o, boton) {
    Array.prototype.forEach.call($('ci-opciones').children, function (b) { b.setAttribute('aria-pressed', String(b === boton)); });
    $('ci-fecha').value = o.fecha;
    irADia(o.fecha).then(function () { $('ci-hora').value = o.inicio; revisarCruce(); });
  }

  function pintarCitasOC() {
    var tb = $('ci-citas');
    tb.innerHTML = '';
    if (!oc.citas.length) {
      var tr = el('tr');
      var td = el('td', 'Esta orden aún no tiene citas.', 'sialss-mr__vacio');
      td.colSpan = 6;
      tr.appendChild(td);
      tb.appendChild(tr);
      return;
    }
    oc.citas.forEach(function (c) {
      var tr = el('tr', null, c.activa ? '' : 'sialss-citas__cancelada');
      tr.appendChild(el('td', c.entrega + ' de ' + oc.entregas));
      tr.appendChild(el('td', c.fechaTexto));
      tr.appendChild(el('td', c.inicio + ' a ' + c.fin + (c.traslape ? ' (cruzada)' : '')));
      tr.appendChild(el('td', c.vehiculo));
      tr.appendChild(el('td', c.estado + (c.motivo ? ': ' + c.motivo : '')));
      var acc = el('td', null, 'sialss-citas__celda-acciones');
      if (c.activa) {
        var rep = el('button', 'Reprogramar', 'sialss-boton');
        rep.type = 'button';
        rep.addEventListener('click', function () { reprogramar(c); });
        var can = el('button', 'Cancelar', 'sialss-boton sialss-citas__peligro');
        can.type = 'button';
        can.addEventListener('click', function () { cancelar(c); });
        acc.appendChild(rep);
        acc.appendChild(can);
      }
      tr.appendChild(acc);
      tb.appendChild(tr);
    });
  }

  function reprogramar(c) {
    editando = c;
    $('ci-id').value = c.id;
    $('ci-vehiculo').value = c.idVehiculo;
    $('ci-minutos').value = c.minutos;
    $('ci-piezas').value = c.piezas;
    $('ci-obs').value = c.obs || '';
    cargarOC({ vehiculo: c.idVehiculo, minutos: c.minutos, excluir: c.id }).then(function () {
      $('ci-fecha').focus();
      estado('Reprogramando la entrega ' + c.entrega + '. Elija otro horario y guarde.', 'aviso');
    });
  }

  function dejarDeReprogramar() {
    editando = null;
    cargarOC();
  }

  function cancelar(c) {
    dialogo('Cancelar la entrega ' + c.entrega, ['Cita del ' + c.fechaTexto + ' de ' + c.inicio + ' a ' + c.fin + ' (' + c.oc + ').',
      'La cita queda cancelada con el motivo; el horario se libera para otros proveedores.'], 'Cancelar cita', true).then(function (r) {
      if (!r.si) { return; }
      if (!r.motivo.trim()) { estado('Escriba el motivo de la cancelación.', 'error'); return; }
      api({ accion: 'cancelar', id: c.id, motivo: r.motivo }, true).then(function (j) {
        estado(j.texto, 'ok');
        if (editando && editando.id === c.id) { editando = null; }
        refrescar();
      }).catch(function (e) { estado(e.message, 'error'); });
    });
  }

  /* ---------------------------------------------------------------- formulario */
  function llenarCatalogos() {
    var v = $('ci-vehiculo');
    v.innerHTML = '';
    vehiculos.forEach(function (x) {
      v.appendChild(new Option(x.nombre + ' · ' + duracion(x.minutos) + (x.piezasMax ? ' · hasta ' + nf.format(x.piezasMax) + ' pzas' : ''), x.id));
    });
    var m = $('ci-minutos');
    m.innerHTML = '';
    for (var i = conf.paso; i <= minutos(conf.fin) - minutos(conf.inicio); i += conf.paso) { m.appendChild(new Option(duracion(i), i)); }
  }

  function pintarHoras() {
    var s = $('ci-hora');
    var actual = s.value;
    var dur = parseInt($('ci-minutos').value, 10) || conf.paso;
    s.innerHTML = '';
    var excluir = editando ? editando.id : null;
    for (var t = minutos(conf.inicio); t + dur <= minutos(conf.fin); t += conf.paso) {
      var ocupa = citasDia.filter(function (c) { return c.activa && c.id !== excluir && minutos(c.inicio) < t + dur && t < minutos(c.fin); });
      var o = new Option(hhmm(t) + ' a ' + hhmm(t + dur) + (ocupa.length ? ' · se cruza con ' + ocupa.map(function (c) { return c.oc; }).join(', ') : ' · libre'), hhmm(t));
      if (ocupa.length) { o.className = 'sialss-citas__hora-ocupada'; }
      s.appendChild(o);
    }
    if (actual) { s.value = actual; }
    revisarCruce();
  }

  function revisarCruce() {
    var t = $('ci-hora').value;
    var p = $('ci-cruce');
    if (!t) { p.hidden = true; return; }
    var dur = parseInt($('ci-minutos').value, 10) || conf.paso;
    var ini = minutos(t), excluir = editando ? editando.id : null;
    var ocupa = citasDia.filter(function (c) { return c.activa && c.id !== excluir && minutos(c.inicio) < ini + dur && ini < minutos(c.fin); });
    p.hidden = !ocupa.length;
    p.textContent = ocupa.length ? 'Este horario se cruza con ' + ocupa.map(function (c) { return c.oc + ' (' + c.inicio + ' a ' + c.fin + ')'; }).join(', ')
      + '. Al guardar se le pedirá confirmar.' : '';
  }

  function guardar(ev, aceptaCruce) {
    if (ev) { ev.preventDefault(); }
    if (!oc) { return; }
    if (!$('ci-fecha').value || !$('ci-hora').value) { estado('Elija el día y la hora de la cita.', 'error'); return; }
    var p = {
      accion: 'guardar', oc: oc.oc, fecha: $('ci-fecha').value, hora: $('ci-hora').value, vehiculo: $('ci-vehiculo').value,
      minutos: $('ci-minutos').value, piezas: $('ci-piezas').value || 0, obs: $('ci-obs').value
    };
    if ($('ci-id').value) { p.id = $('ci-id').value; }
    if (aceptaCruce) { p.aceptaCruce = '1'; }
    $('ci-guardar').disabled = true;
    api(p, true).then(function (j) {
      estado(j.texto + (j.avisos && j.avisos.length ? ' ' + j.avisos.join(' ') : ''), j.avisos && j.avisos.length ? 'aviso' : 'ok');
      editando = null;
      refrescar();
    }).catch(function (e) {
      if (e.estado === 409 && e.datos && e.datos.cruces) {
        var lista = el('ul');
        e.datos.cruces.forEach(function (c) {
          lista.appendChild(el('li', c.oc + ' · ' + c.proveedor + ' · ' + c.inicio + ' a ' + c.fin + ' · ' + c.vehiculo));
        });
        dialogo('El horario se cruza con otra entrega', [e.message, lista,
          '¿Quiere agendarla así? Las dos entregas coincidirán en el andén.'], 'Agendar aunque se cruce').then(function (r) {
          if (r.si) { guardar(null, true); }
        });
      } else {
        estado(e.message, 'error');
      }
    }).then(function () { $('ci-guardar').disabled = false; });
  }

  function refrescar() {
    var sel = $('ci-oc').value;
    return cargarOrdenes(sel).then(function () { return cargarOC(null, true); }).then(function () { return cargarMes(); });
  }

  /* ---------------------------------------------------------------- calendario */
  function cargarMes() {
    $('ci-cal-titulo').textContent = MESES[mesVista.mes - 1].replace(/^./, function (x) { return x.toUpperCase(); }) + ' ' + mesVista.anio;
    return api({ accion: 'mes', anio: mesVista.anio, mes: mesVista.mes }).then(pintarMes).then(function () {
      if (diaElegido) { return cargarDia(diaElegido); }
    }).catch(function (e) { estado(e.message, 'error'); });
  }

  function pintarMes(j) {
    var cal = $('ci-cal');
    cal.innerHTML = '';
    var fila = el('div', null, 'sialss-citas__semana');
    fila.setAttribute('role', 'row');
    DIAS.forEach(function (d) { var h = el('div', d, 'sialss-citas__dsem'); h.setAttribute('role', 'columnheader'); fila.appendChild(h); });
    cal.appendChild(fila);
    fila = el('div', null, 'sialss-citas__semana');
    fila.setAttribute('role', 'row');
    for (var i = 1; i < j.dias[0].semana; i++) { fila.appendChild(el('div', null, 'sialss-citas__vacio')); }
    j.dias.forEach(function (d) {
      var b = el('button', null, 'sialss-citas__d' + (d.habil ? '' : ' sialss-citas__d--inhabil') + (d.fecha === conf.hoy ? ' sialss-citas__d--hoy' : '')
        + (d.fecha === diaElegido ? ' sialss-citas__d--sel' : ''));
      b.type = 'button';
      b.setAttribute('role', 'gridcell');
      b.dataset.fecha = d.fecha;
      b.appendChild(el('span', String(d.dia), 'sialss-citas__num'));
      var etiqueta = d.dia + ' de ' + MESES[j.mes - 1];
      if (!d.habil) {
        var mot = d.motivo || (d.semana >= 6 ? 'Fin de semana' : 'Inhábil');
        b.appendChild(el('span', d.motivo ? d.motivo : '', 'sialss-citas__motivo'));
        etiqueta += ', inhábil: ' + mot;
      }
      if (d.citas.length) {
        b.appendChild(el('span', d.citas.length + (d.citas.length === 1 ? ' cita' : ' citas'), 'sialss-citas__cuenta'));
        var barra = el('span', null, 'sialss-citas__ocupa');
        var lleno = el('span');
        lleno.style.width = Math.min(100, Math.round(d.minutos * 100 / j.minutosDia)) + '%';
        barra.appendChild(lleno);
        b.appendChild(barra);
        etiqueta += ', ' + d.citas.length + ' citas, ' + Math.round(d.minutos * 100 / j.minutosDia) + ' % del horario ocupado';
      }
      b.setAttribute('aria-label', etiqueta);
      if (d.fecha === diaElegido) { b.setAttribute('aria-selected', 'true'); }
      b.addEventListener('click', function () {
        diaElegido = d.fecha;
        if (oc && !$('ci-form').hidden) { $('ci-fecha').value = d.fecha; }
        Array.prototype.forEach.call(cal.querySelectorAll('.sialss-citas__d--sel'), function (x) { x.classList.remove('sialss-citas__d--sel'); x.removeAttribute('aria-selected'); });
        b.classList.add('sialss-citas__d--sel');
        b.setAttribute('aria-selected', 'true');
        cargarDia(d.fecha);
        if (!d.habil) { estado('El ' + dma(d.fecha) + ' es inhábil' + (d.motivo ? ' (' + d.motivo + ')' : '') + ': no se agendan entregas.', 'aviso'); }
      });
      fila.appendChild(b);
      if (d.semana === 7) { cal.appendChild(fila); fila = el('div', null, 'sialss-citas__semana'); fila.setAttribute('role', 'row'); }
    });
    if (fila.children.length) { cal.appendChild(fila); }
  }

  function irADia(fecha) {
    diaElegido = fecha;
    var x = fecha.split('-');
    var a = parseInt(x[0], 10), m = parseInt(x[1], 10);
    if (!mesVista || mesVista.anio !== a || mesVista.mes !== m) {
      mesVista = { anio: a, mes: m };
      return cargarMes();
    }
    Array.prototype.forEach.call($('ci-cal').querySelectorAll('.sialss-citas__d'), function (b) {
      var sel = b.dataset.fecha === fecha;
      b.classList.toggle('sialss-citas__d--sel', sel);
      if (sel) { b.setAttribute('aria-selected', 'true'); } else { b.removeAttribute('aria-selected'); }
    });
    return cargarDia(fecha);
  }

  function cargarDia(fecha) {
    $('ci-dia-titulo').textContent = 'Agenda del ' + dma(fecha);
    return api({ accion: 'dia', fecha: fecha }).then(function (j) {
      citasDia = j.citas;
      pintarDia();
      pintarHoras();
    }).catch(function (e) { estado(e.message, 'error'); });
  }

  function pintarDia() {
    var cont = $('ci-dia');
    cont.innerHTML = '';
    var ini = minutos(conf.inicio), fin = minutos(conf.fin);
    var activas = citasDia.filter(function (c) { return c.activa; });
    var linea = el('div', null, 'sialss-citas__linea');
    for (var t = ini; t < fin; t += 60) {
      var h = el('div', hhmm(t), 'sialss-citas__hora');
      h.style.top = ((t - ini) * 100 / (fin - ini)) + '%';
      linea.appendChild(h);
    }
    // Columnas para las citas que se cruzan (para que se vean lado a lado).
    var columnas = [];
    activas.forEach(function (c) {
      var col = 0;
      while (columnas[col] && columnas[col] > minutos(c.inicio)) { col++; }
      columnas[col] = minutos(c.fin);
      c._col = col;
    });
    var ncol = Math.max(1, columnas.length);
    activas.forEach(function (c) {
      var b = el('div', null, 'sialss-citas__bloque' + (oc && c.oc === oc.oc ? ' sialss-citas__bloque--propia' : '') + (c.traslape ? ' sialss-citas__bloque--cruce' : ''));
      b.style.top = ((minutos(c.inicio) - ini) * 100 / (fin - ini)) + '%';
      b.style.height = ((minutos(c.fin) - minutos(c.inicio)) * 100 / (fin - ini)) + '%';
      b.style.left = 'calc(52px + (100% - 56px) * ' + (c._col / ncol) + ')';
      b.style.width = 'calc((100% - 56px) / ' + ncol + ' - 4px)';
      b.appendChild(el('strong', c.inicio + '–' + c.fin + ' · ' + c.oc));
      b.appendChild(el('span', c.proveedor + ' · ' + c.vehiculo + ' · entrega ' + c.entrega));
      b.title = c.oc + ' · ' + c.proveedor + ' · ' + c.inicio + ' a ' + c.fin + ' · ' + c.vehiculo + (c.obs ? ' · ' + c.obs : '');
      linea.appendChild(b);
    });
    cont.appendChild(linea);
    var lista = el('ul', null, 'sr-only');
    activas.forEach(function (c) { lista.appendChild(el('li', c.inicio + ' a ' + c.fin + ', ' + c.oc + ', ' + c.proveedor + ', ' + c.vehiculo)); });
    if (!activas.length) { cont.appendChild(el('p', 'Sin citas este día: todo el horario está libre.', 'sialss-citas__ayuda')); }
    cont.appendChild(lista);
  }

  function moverMes(delta) {
    var m = mesVista.mes + delta, a = mesVista.anio;
    if (m < 1) { m = 12; a--; }
    if (m > 12) { m = 1; a++; }
    mesVista = { anio: a, mes: m };
    cargarMes();
  }

  /* ---------------------------------------------------------------- días inhábiles */
  function cargarInhabiles() {
    var anio = mesVista.anio;
    $('ci-inh-anio').textContent = 'Días inhábiles de ' + anio;
    return api({ accion: 'inhabiles', anio: anio }).then(function (j) {
      var tb = $('ci-inh-lista');
      tb.innerHTML = '';
      j.dias.forEach(function (d) {
        var tr = el('tr');
        tr.appendChild(el('td', d.texto));
        tr.appendChild(el('td', d.descripcion));
        tr.appendChild(el('td', d.oficial ? 'Feriado oficial' : 'Agregado' + (d.usuario ? ' por ' + d.usuario : '')));
        var td = el('td');
        if (!d.oficial) {
          var q = el('button', 'Quitar', 'sialss-boton');
          q.type = 'button';
          q.addEventListener('click', function () {
            api({ accion: 'quitarInhabil', fecha: d.fecha }, true).then(function (r) { estado(r.texto, 'ok'); cargarInhabiles(); cargarMes(); })
              .catch(function (e) { estado(e.message, 'error'); });
          });
          td.appendChild(q);
        }
        tr.appendChild(td);
        tb.appendChild(tr);
      });
    }).catch(function (e) { estado(e.message, 'error'); });
  }

  /* ---------------------------------------------------------------- arranque */
  $('ci-oc').addEventListener('change', function () { editando = null; cargarOC(); });
  $('ci-vehiculo').addEventListener('change', function () {
    var v = vehiculos.filter(function (x) { return String(x.id) === $('ci-vehiculo').value; })[0];
    if (v) { $('ci-minutos').value = v.minutos; }
    cargarOC({ vehiculo: $('ci-vehiculo').value, minutos: $('ci-minutos').value, excluir: editando ? editando.id : null });
  });
  $('ci-minutos').addEventListener('change', function () { pintarHoras(); });
  $('ci-hora').addEventListener('change', revisarCruce);
  $('ci-fecha').addEventListener('change', function () { if ($('ci-fecha').value) { irADia($('ci-fecha').value); } });
  $('ci-form').addEventListener('submit', guardar);
  $('ci-nueva').addEventListener('click', dejarDeReprogramar);
  $('ci-ant').addEventListener('click', function () { moverMes(-1); });
  $('ci-sig').addEventListener('click', function () { moverMes(1); });
  $('ci-hoy').addEventListener('click', function () { irADia(conf.hoy); });
  $('ci-inh').addEventListener('toggle', function () { if ($('ci-inh').open) { cargarInhabiles(); } });
  $('ci-inh-form').addEventListener('submit', function (ev) {
    ev.preventDefault();
    api({ accion: 'inhabil', fecha: $('ci-inh-fecha').value, descripcion: $('ci-inh-desc').value }, true).then(function (r) {
      estado(r.texto, 'ok');
      $('ci-inh-desc').value = '';
      cargarInhabiles();
      cargarMes();
    }).catch(function (e) { estado(e.message, 'error'); });
  });

  api({ accion: 'inicio' }).then(function (j) {
    conf.hoy = j.hoy;
    conf.inicio = j.inicio;
    conf.fin = j.fin;
    conf.paso = j.paso;
    vehiculos = j.vehiculos;
    llenarCatalogos();
    pintarOrdenes(j.ordenes);
    $('ci-fecha').min = j.hoy;
    irADia(j.hoy);
  }).catch(function (e) { estado(e.message, 'error'); });
}());
