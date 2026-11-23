/* Alta de proyecto (ProyectoNuevo.jsp). Sin dependencias. */
(function () {
    'use strict';
    var script = document.currentScript;
    var CTX = script.getAttribute('data-ctx');
    var TOKEN = script.getAttribute('data-token');
    var $ = function (id) { return document.getElementById(id); };
    var forma = $('pr-forma');
    var abrTocada = false;
    var temporizador = null;
    var ultimaValida = false;

    function estado(t, tipo) {
        var e = $('pr-estado');
        e.textContent = t || '';
        e.className = 'sialss-mr__estado' + (tipo ? ' sialss-mr__estado--' + tipo : '');
    }

    function pedir(params, metodo) {
        var cuerpo = new URLSearchParams(params);
        var op = { method: metodo || 'GET', credentials: 'same-origin', headers: { 'Accept': 'application/json', 'X-Requested-With': 'XMLHttpRequest' } };
        var url = CTX + '/ProyectoNuevo';
        if (op.method === 'GET') { url += '?' + cuerpo; } else {
            op.headers['Content-Type'] = 'application/x-www-form-urlencoded;charset=UTF-8';
            op.headers['X-SIALSS-Token'] = TOKEN;
            op.body = cuerpo.toString();
        }
        return fetch(url, op).then(function (r) {
            return r.json().catch(function () { return {}; }).then(function (j) {
                if (!r.ok && !j.plan) { throw new Error(j.error || 'Error ' + r.status); }
                j.status = r.status;
                return j;
            });
        });
    }

    function campos() {
        var d = {};
        new FormData(forma).forEach(function (v, k) { d[k] = v; });
        return d;
    }

    function el(tag, texto, clase) {
        var n = document.createElement(tag);
        if (texto !== undefined) { n.textContent = texto; }
        if (clase) { n.className = clase; }
        return n;
    }

    function fila(dl, termino, valor, nota) {
        dl.appendChild(el('dt', termino));
        var dd = el('dd', valor);
        if (nota) { dd.appendChild(el('span', ' ' + nota, 'sialss-proy__nota')); }
        dl.appendChild(dd);
    }

    function pintarPlan(p) {
        var c = $('pr-previa');
        c.textContent = '';
        if (p.errores && p.errores.length) {
            var ul = el('ul', undefined, 'sialss-proy__errores');
            p.errores.forEach(function (e) { ul.appendChild(el('li', e)); });
            c.appendChild(el('p', 'Falta corregir:', 'sialss-proy__titulo-error'));
            c.appendChild(ul);
        }
        var dl = el('dl', undefined, 'sialss-proy__plan');
        fila(dl, 'Id del proyecto', String(p.id), '(el mismo en tb_ubicafact y tb_tipocause)');
        fila(dl, 'Nomenclatura', p.nomenclatura);
        fila(dl, 'Columna en tb_medica', p.campoMedica, p.crearCampoMedica ? '(se crea; no hay columnas libres)'
            : '(columna existente sin proyecto' + (p.insumosYaMarcados ? '; ya tiene ' + p.insumosYaMarcados + ' insumos marcados' : '') + ')');
        fila(dl, 'Índice de facturación', 'tb_indice.' + p.columnaIndice, p.crearColumnaIndice ? '(se crea, inicia en 1)' : '(ya existe)');
        fila(dl, 'Ubicaciones de ingreso', p.ingreso.join(', '), '(tb_ubica y tb_ubicanueva)');
        fila(dl, 'Ubicaciones de salida', p.salida.join(', '), '(tb_ubica)');
        fila(dl, 'tb_ubicafact', p.abreviatura + ' · ' + p.ubicaSql);
        fila(dl, 'tb_tipocause', p.abreviatura);
        c.appendChild(dl);
        ultimaValida = !p.errores || !p.errores.length;
        $('pr-guardar').disabled = !ultimaValida;
    }

    function previa() {
        var d = campos();
        if (!d.nombre.trim() || !d.abreviatura.trim()) {
            $('pr-previa').textContent = '';
            $('pr-previa').appendChild(el('p', 'Escriba el nombre y la abreviatura.', 'sialss-pin__ayuda'));
            $('pr-guardar').disabled = true;
            return;
        }
        d.accion = 'previa';
        pedir(d).then(pintarPlan).catch(function (e) { estado(e.message, 'error'); });
    }

    function programar() {
        clearTimeout(temporizador);
        temporizador = setTimeout(previa, 400);
    }

    forma.addEventListener('input', function (e) {
        if (e.target.id === 'pr-abreviatura') {
            abrTocada = true;
            e.target.value = e.target.value.toUpperCase().replace(/[^A-Z0-9]/g, '');
        }
        if (e.target.id === 'pr-rfc') { e.target.value = e.target.value.toUpperCase(); }
        programar();
    });

    $('pr-nombre').addEventListener('change', function () {
        if (abrTocada || !this.value.trim()) { return; }
        pedir({ accion: 'sugerir', nombre: this.value }).then(function (r) {
            if (!abrTocada) { $('pr-abreviatura').value = r.abreviatura; previa(); }
        });
    });

    /* Aviso al terminar: confirmación con lo creado o el error (con la lista de lo que falta corregir). */
    function aviso(titulo, parrafo, lista, error) {
        var dlg = $('pr-aviso');
        dlg.className = 'sialss-proy__aviso' + (error ? ' sialss-proy__aviso--error' : '');
        $('pr-aviso-titulo').textContent = titulo;
        var cuerpo = $('pr-aviso-cuerpo');
        cuerpo.textContent = '';
        cuerpo.appendChild(el('p', parrafo));
        if (lista && lista.length) {
            var ul = el('ul', undefined, error ? 'sialss-proy__errores' : '');
            lista.forEach(function (t) { ul.appendChild(el('li', t)); });
            cuerpo.appendChild(ul);
        }
        if (typeof dlg.showModal === 'function') {
            dlg.showModal();
            $('pr-aviso-aceptar').focus();
        } else {
            window.alert(titulo + '\n\n' + parrafo + (lista && lista.length ? '\n- ' + lista.join('\n- ') : ''));
        }
    }

    /* Deja la captura en blanco para el siguiente proyecto (los responsables vuelven a los del proyecto 1). */
    function limpiar() {
        forma.reset();
        abrTocada = false;
        ultimaValida = false;
        $('pr-guardar').disabled = true;
        $('pr-previa').textContent = '';
        $('pr-previa').appendChild(el('p', 'Escriba el nombre y la abreviatura.', 'sialss-pin__ayuda'));
        return cargarBase();
    }

    forma.addEventListener('submit', function (ev) {
        ev.preventDefault();
        if (!ultimaValida) { return; }
        var d = campos();
        if (!window.confirm('¿Dar de alta el proyecto "' + d.nombre + '" (' + d.abreviatura + ')?\n\nSe crean sus ubicaciones, su índice y, si hace falta, columnas nuevas en la base. No se puede deshacer desde esta pantalla.')) {
            return;
        }
        d.accion = 'alta';
        $('pr-guardar').disabled = true;
        estado('Guardando…');
        pedir(d, 'POST').then(function (r) {
            if (r.status !== 200) {
                if (r.plan) { pintarPlan(r.plan); }
                var errores = r.plan && r.plan.errores ? r.plan.errores : [];
                estado('No se dio de alta el proyecto. ' + (r.error || 'Revise los datos.'), 'error');
                aviso('No se pudo dar de alta el proyecto', (r.error || 'Revise los datos.') + ' No se guardó nada.', errores, true);
                return;
            }
            var p = r.plan;
            estado(r.mensaje, 'ok');
            aviso('Proyecto dado de alta', 'Se dio de alta el proyecto "' + d.nombre + '" con el id ' + p.id + '.', [
                'Nomenclatura: ' + p.nomenclatura,
                'Columna en tb_medica: ' + p.campoMedica,
                'Índice de facturación: tb_indice.' + p.columnaIndice,
                'Ubicaciones de ingreso: ' + p.ingreso.join(', '),
                'Ubicaciones de salida: ' + p.salida.join(', '),
                'tb_ubicafact y tb_tipocause: ' + p.abreviatura
            ], false);
            pintarProyectos(r.proyectos);
            limpiar();
            elegir(p.id);
        }).catch(function (e) {
            estado('No se dio de alta el proyecto. ' + e.message, 'error');
            aviso('No se pudo dar de alta el proyecto', e.message + ' Revise y vuelva a intentarlo.', [], true);
            $('pr-guardar').disabled = !ultimaValida;
        });
    });

    /* ---------- Proyectos existentes: al elegir uno se muestran sus datos ---------- */
    var elegido = null;

    function pintarProyectos(lista) {
        var t = $('pr-proyectos');
        t.textContent = '';
        lista.forEach(function (p) {
            var tr = el('tr');
            tr.setAttribute('data-id', p.id);
            tr.setAttribute('aria-selected', String(String(p.id) === String(elegido)));
            tr.appendChild(el('td', p.id));
            var td = el('td');
            var b = el('button', p.nombre, 'sialss-proy__elegir');
            b.type = 'button';
            b.setAttribute('aria-label', 'Ver datos del proyecto ' + p.nombre);
            td.appendChild(b);
            tr.appendChild(td);
            [p.nomenclatura, p.campo].forEach(function (v) { tr.appendChild(el('td', v === 'null' ? '' : v)); });
            t.appendChild(tr);
        });
    }

    $('pr-proyectos').addEventListener('click', function (ev) {
        var tr = ev.target.closest('tr[data-id]');
        if (tr) { elegir(tr.getAttribute('data-id')); }
    });

    function nota(dl, termino, valor, notaTexto, falta) {
        dl.appendChild(el('dt', termino));
        var dd = el('dd', valor || '—', falta ? 'sialss-proy__falta' : '');
        if (notaTexto) { dd.appendChild(el('span', ' ' + notaTexto, 'sialss-proy__nota')); }
        dl.appendChild(dd);
    }

    function elegir(id) {
        elegido = String(id);
        Array.prototype.forEach.call($('pr-proyectos').querySelectorAll('tr[data-id]'), function (tr) {
            tr.setAttribute('aria-selected', String(tr.getAttribute('data-id') === elegido));
        });
        var c = $('pr-detalle');
        c.textContent = '';
        c.appendChild(el('p', 'Cargando…', 'sialss-pin__ayuda'));
        pedir({ accion: 'detalle', id: elegido }).then(function (p) {
            if (String(p.id) !== elegido) { return; }
            c.textContent = '';
            var dl = el('dl', undefined, 'sialss-proy__plan');
            nota(dl, 'Id del proyecto', String(p.id));
            nota(dl, 'Proyecto', p.nombre);
            nota(dl, 'Nomenclatura', p.nomenclatura);
            nota(dl, 'Dirección', p.direccion);
            nota(dl, 'RFC', p.rfc);
            nota(dl, 'Encabezado', p.encabezado);
            nota(dl, 'Contrato', p.contrato);
            nota(dl, 'Responsable de medicamento (2504)', p.qfbMedicamento);
            nota(dl, 'Responsable de dispositivos (2505)', p.qfbDispositivos);
            var sec = el('dt', 'Lo que tiene en la base', 'sialss-proy__seccion');
            dl.appendChild(sec);
            nota(dl, 'Columna en tb_medica', p.campoMedica,
                p.existeCampoMedica ? '(' + p.insumosMarcados + ' insumos marcados)' : '(no existe en tb_medica)', !p.existeCampoMedica);
            nota(dl, 'Índice de facturación', 'tb_indice.' + p.columnaIndice,
                p.existeIndice ? '(folio actual ' + p.folioActual + ')' : '(no existe)', !p.existeIndice);
            nota(dl, 'Ubicaciones de ingreso', p.ingreso.join(', '), p.ingreso.length ? '(tb_ubicanueva)' : '(sin ubicaciones en tb_ubicanueva)');
            nota(dl, 'Ubicaciones de salida', p.salida.join(', '), p.salida.length ? '(tb_ubicafact)' : '');
            nota(dl, 'tb_ubicafact', p.ubicaFact ? p.ubicaFact + ' · ' + p.ubicaSql : '', p.ubicaFact ? '' : '(sin registro)', !p.ubicaFact);
            nota(dl, 'tb_tipocause', p.tipoCause, p.tipoCause ? '' : '(sin registro)', !p.tipoCause);
            c.appendChild(dl);
            if (window.matchMedia('(max-width: 900px)').matches) {
                $('pr-detalle-caja').scrollIntoView({ behavior: 'smooth', block: 'start' });
            }
        }).catch(function (e) {
            c.textContent = '';
            c.appendChild(el('p', e.message, 'sialss-proy__titulo-error'));
        });
    }

    function cargarBase() {
        return pedir({ accion: 'base' }).then(function (r) {
            $('pr-qfb1').value = r.responsables['2504'] || '';
            $('pr-qfb2').value = r.responsables['2505'] || '';
            pintarProyectos(r.proyectos);
        }).catch(function (e) { estado(e.message, 'error'); });
    }

    cargarBase();
})();
