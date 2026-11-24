/*
  Plantilla de carga para SIALSS con k6 (https://k6.io). Simula usuarios que entran con contraseña y recorren las
  pantallas de paginas.csv según su peso, con pausas de usuario real. Solo lectura: no guarda nada.

  Uso:
    k6 run -e BASE=http://localhost:8094/SIALSS_MDF_1 -e ESCENARIO=carga pruebas/carga/sialss-carga.k6.js
  Escenarios (-e ESCENARIO=...): humo (1 usuario, 1 min), carga (sube a USUARIOS y se mantiene), estres (hasta 3×),
  picos (salto brusco) y resistencia (USUARIOS por DURACION, p. ej. 2h).
  Variables: USUARIOS (20), DURACION (10m), PAUSA_MIN/PAUSA_MAX en segundos (3/8), ARCHIVO_USUARIOS (usuarios.csv).

  usuarios.csv: usuario,contrasena — un usuario de prueba por usuario virtual. El login de Almacén tiene sesión única:
  si dos usuarios virtuales usan el mismo usuario, se sacan uno al otro. No usar usuarios reales ni subir ese archivo.
*/
import http from 'k6/http';
import { check, group, sleep, fail } from 'k6';
import { SharedArray } from 'k6/data';
import { Rate, Trend } from 'k6/metrics';

const BASE = (__ENV.BASE || 'http://localhost:8094/SIALSS_MDF_1').replace(/\/$/, '');
const USUARIOS = parseInt(__ENV.USUARIOS || '20', 10);
const DURACION = __ENV.DURACION || '10m';
const PAUSA_MIN = parseFloat(__ENV.PAUSA_MIN || '3');
const PAUSA_MAX = parseFloat(__ENV.PAUSA_MAX || '8');

function csv(texto) {
  const lineas = texto.split(/\r?\n/).filter((l) => l.trim() && !l.startsWith('#'));
  const titulos = lineas.shift().split(',');
  return lineas.map((l) => {
    const v = l.split(',');
    return Object.fromEntries(titulos.map((t, i) => [t.trim(), (v[i] || '').trim()]));
  });
}
const cuentas = new SharedArray('usuarios', () => csv(open(__ENV.ARCHIVO_USUARIOS || './usuarios.csv')));
const paginas = new SharedArray('paginas', () => {
  const lista = [];
  csv(open('./paginas.csv')).forEach((p) => { for (let i = 0; i < parseInt(p.peso, 10); i++) { lista.push(p); } });
  return lista;
});

const errores = new Rate('sialss_errores');
const tiempoLogin = new Trend('sialss_login_ms', true);

const ESCENARIOS = {
  humo: { executor: 'constant-vus', vus: 1, duration: '1m' },
  carga: { executor: 'ramping-vus', startVUs: 0, stages: [
    { duration: '2m', target: USUARIOS }, { duration: DURACION, target: USUARIOS }, { duration: '1m', target: 0 }] },
  estres: { executor: 'ramping-vus', startVUs: 0, stages: [
    { duration: '2m', target: USUARIOS }, { duration: '3m', target: USUARIOS * 2 }, { duration: '3m', target: USUARIOS * 3 },
    { duration: '2m', target: 0 }] },
  picos: { executor: 'ramping-vus', startVUs: 0, stages: [
    { duration: '1m', target: Math.ceil(USUARIOS / 4) }, { duration: '20s', target: USUARIOS * 2 }, { duration: '2m', target: USUARIOS * 2 },
    { duration: '20s', target: Math.ceil(USUARIOS / 4) }, { duration: '1m', target: 0 }] },
  resistencia: { executor: 'constant-vus', vus: USUARIOS, duration: __ENV.DURACION || '2h' }
};
const escenario = __ENV.ESCENARIO || 'humo';

export const options = {
  scenarios: { [escenario]: ESCENARIOS[escenario] },
  thresholds: {
    http_req_failed: ['rate<0.01'],            // menos de 1 % de respuestas con error HTTP
    sialss_errores: ['rate<0.01'],              // páginas con traza de error o que regresan al login
    http_req_duration: ['p(95)<2000', 'p(99)<5000'],
    sialss_login_ms: ['p(95)<3000']
  },
  noCookiesReset: true
};

function pagina(r) {
  return r.status === 200 && !/HTTP Status 5\d\d|java\.lang\.\w+Exception|JasperException|SQLSyntaxErrorException/.test(r.body || '')
    && !/id="forma-login"/.test(r.body || '');
}

let entro = false;
function entrar() {
  const c = cuentas[(__VU - 1) % cuentas.length];
  if (!c || !c.usuario) { fail('usuarios.csv sin usuarios'); }
  const r = http.post(`${BASE}/login`, { nombre: c.usuario, modo: 'contrasena', pass: c.contrasena },
    { tags: { name: 'login' }, redirects: 5 });
  tiempoLogin.add(r.timings.duration);
  const ok = check(r, { 'login entra al menú': (x) => x.status === 200 && /id="sialss-menu"/.test(x.body || '') });
  errores.add(!ok);
  entro = ok;
  return ok;
}

export default function () {
  if (!entro && !entrar()) { sleep(5); return; }
  const p = paginas[Math.floor(Math.random() * paginas.length)];
  group(p.nombre, () => {
    const r = http.get(`${BASE}/${p.pagina}`, { tags: { name: p.nombre } });
    const ok = check(r, { 'pantalla sin error': pagina });
    errores.add(!ok);
    if (/id="forma-login"/.test(r.body || '')) { entro = false; } // sesión cerrada o bloqueada: vuelve a entrar
  });
  sleep(PAUSA_MIN + Math.random() * (PAUSA_MAX - PAUSA_MIN));
}
