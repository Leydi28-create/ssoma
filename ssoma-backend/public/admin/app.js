'use strict';
// Dashboard web SSOMA — HTML + JS sin compilación. Habla con la misma API que la app (/api).

const API = '/api';
const ROLES_PANEL = ['ADMIN', 'JEFE_SEGURIDAD'];
const CLAVE_SESION = 'ssoma_admin_sesion';

const TIPOS = {
  ZANJA: { nombre: 'Inspección de zanja', corto: 'Zanjas', color: '#1259d6' },
  ESPACIO_CONFINADO: { nombre: 'Espacio confinado', corto: 'Confinados', color: '#0e8fb8' },
  EPP: { nombre: 'Control de EPP', corto: 'EPP', color: '#16a34a' },
  VEHICULAR: { nombre: 'Control vehicular', corto: 'Vehicular', color: '#f06a0f' },
  INCIDENTE: { nombre: 'Incidente', corto: 'Incidentes', color: '#e5383b' },
};
const ROLES = { ADMIN: 'Administrador', JEFE_SEGURIDAD: 'Jefe de seguridad', SUPERVISOR: 'Supervisor', CAMPO: 'Personal de campo' };
const GRAVEDAD = { LEVE: ['Leve', 'chip-verde'], MODERADO: ['Moderado', 'chip-naranja'], SEVERO: ['Severo', 'chip-rojo'] };
const MESES = ['enero', 'febrero', 'marzo', 'abril', 'mayo', 'junio', 'julio', 'agosto', 'septiembre', 'octubre', 'noviembre', 'diciembre'];
const COLORES_DONA = ['#1259d6', '#e5383b', '#f06a0f', '#16a34a', '#5b4bdb', '#0e8fb8', '#f5b300', '#94a3b8'];
// Colores del mapa (misma paleta que la app móvil)
const C_MAPA = { incidente: '#e5383b', personal: '#2f7bff', riesgo: '#f06a0f', segura: '#16a34a' };

if (window.Chart) {
  Chart.defaults.font.family = '"Archivo", system-ui, sans-serif';
  Chart.defaults.color = '#64748b';
}

const $ = (sel, raiz = document) => raiz.querySelector(sel);

// Escapa texto antes de meterlo en HTML (los datos vienen de usuarios)
function esc(valor) {
  return String(valor ?? '').replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
}

const fmtFecha = (iso) =>
  iso ? new Date(iso).toLocaleString('es-PE', { day: '2-digit', month: '2-digit', year: 'numeric', hour: '2-digit', minute: '2-digit' }) : '-';
const fmtHora = (iso) => (iso ? new Date(iso).toLocaleTimeString('es-PE', { hour: '2-digit', minute: '2-digit' }) : '-');
const fmtNumero = (n) => (Number.isInteger(n) ? String(n) : String(Math.round(n * 100) / 100));
const nombreMes = (aaaamm) => {
  const [a, m] = aaaamm.split('-').map(Number);
  return `${MESES[m - 1]} ${a}`;
};

function chipEstado(estado) {
  return estado === 'APROBADO'
    ? '<span class="chip chip-verde">Aprobado</span>'
    : '<span class="chip chip-naranja">En revisión</span>';
}

// ---------------- Sesión y llamadas a la API ----------------

let sesion = null;
try { sesion = JSON.parse(localStorage.getItem(CLAVE_SESION)); } catch { sesion = null; }

function guardarSesion(s) {
  sesion = s;
  try {
    if (s) localStorage.setItem(CLAVE_SESION, JSON.stringify(s));
    else localStorage.removeItem(CLAVE_SESION);
  } catch { /* sin almacenamiento: la sesión dura lo que la pestaña */ }
}

async function api(ruta, opciones = {}) {
  const resp = await fetch(API + ruta, {
    ...opciones,
    headers: {
      'Content-Type': 'application/json',
      ...(sesion?.token ? { Authorization: `Bearer ${sesion.token}` } : {}),
    },
    body: opciones.body ? JSON.stringify(opciones.body) : undefined,
  });
  if (resp.status === 401 && sesion) {
    // Token vencido (dura 8 h): volver al login
    cerrarSesion('Tu sesión expiró. Vuelve a ingresar.');
    throw new Error('Sesión expirada');
  }
  if (resp.status === 204) return null;
  const datos = await resp.json().catch(() => ({}));
  if (!resp.ok) throw new Error(datos.error || `Error ${resp.status}`);
  return datos;
}

function avisar(texto, esError = false) {
  const el = $('#aviso');
  el.textContent = texto;
  el.classList.toggle('aviso-error', esError);
  el.hidden = false;
  clearTimeout(avisar.t);
  avisar.t = setTimeout(() => { el.hidden = true; }, 3500);
}

function mostrarLogin(mensaje) {
  $('#app').hidden = true;
  $('#login').hidden = false;
  const err = $('#login-error');
  err.hidden = !mensaje;
  err.textContent = mensaje || '';
}

function cerrarSesion(mensaje) {
  guardarSesion(null);
  cerrarModal();
  mostrarLogin(mensaje);
}

$('#form-login').addEventListener('submit', async (e) => {
  e.preventDefault();
  const form = e.target;
  const boton = form.querySelector('button');
  boton.disabled = true;
  try {
    const r = await api('/auth/login', { method: 'POST', body: { email: form.email.value, password: form.password.value } });
    if (!ROLES_PANEL.includes(r.usuario.rol)) {
      mostrarLogin('Tu usuario no tiene acceso al panel. Pide a un administrador que te asigne el rol de Jefe de seguridad o Administrador.');
      return;
    }
    guardarSesion({ token: r.token, usuario: r.usuario });
    form.reset();
    iniciarApp();
  } catch (err) {
    mostrarLogin(err.message);
  } finally {
    boton.disabled = false;
  }
});

$('#btn-salir').addEventListener('click', () => cerrarSesion());
function menuMovil(abrir) {
  $('#lateral').classList.toggle('abierto', abrir);
  $('#velo').hidden = !abrir;
}
$('#btn-menu').addEventListener('click', () => menuMovil(!$('#lateral').classList.contains('abierto')));
$('#velo').addEventListener('click', () => menuMovil(false));

// ---------------- Modal ----------------

function abrirModal(titulo, html) {
  $('#modal-titulo').textContent = titulo;
  $('#modal-cuerpo').innerHTML = html;
  $('#modal').hidden = false;
  return $('#modal-cuerpo');
}
function cerrarModal() { $('#modal').hidden = true; $('#modal-cuerpo').innerHTML = ''; }
$('#modal-cerrar').addEventListener('click', cerrarModal);
$('#modal').addEventListener('click', (e) => { if (e.target.id === 'modal') cerrarModal(); });
document.addEventListener('keydown', (e) => { if (e.key === 'Escape' && !$('#modal').hidden) cerrarModal(); });

// ---------------- Mapas (Leaflet + OpenStreetMap) ----------------

let mapasActivos = [];
function crearMapa(elemento) {
  const mapa = L.map(elemento, { scrollWheelZoom: false }).setView([-12.0464, -77.0428], 12);
  L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
    maxZoom: 19,
    attribution: '&copy; colaboradores de <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>',
  }).addTo(mapa);
  mapasActivos.push(mapa);
  return mapa;
}

const puntoMapa = (lat, lng, color, radio = 8) =>
  L.circleMarker([lat, lng], { radius: radio, color: '#fff', weight: 2, fillColor: color, fillOpacity: 1 });

function dibujarDatosMapa(mapa, datos, { incidentes = true, personal = true, zonas = true } = {}) {
  const capa = L.featureGroup().addTo(mapa);
  if (zonas) {
    datos.zonas.forEach((z) => {
      const color = z.tipo === 'RIESGO' ? C_MAPA.riesgo : C_MAPA.segura;
      L.circle([z.lat, z.lng], { radius: z.radio, color, weight: 2, fillOpacity: 0.22 })
        .bindPopup(`<strong>${esc(z.nombre)}</strong><br>${z.tipo === 'RIESGO' ? 'Zona de riesgo' : 'Área segura'} · ${Math.round(z.radio)} m${z.descripcion ? `<br>${esc(z.descripcion)}` : ''}`)
        .addTo(capa);
    });
  }
  if (incidentes) {
    datos.incidentes.forEach((i) => {
      puntoMapa(i.lat, i.lng, C_MAPA.incidente)
        .bindPopup(`<strong>${i.tipo === 'ACCIDENTE' ? 'Accidente' : 'Casi accidente'}</strong><br>${esc(i.categoria || '')} · ${GRAVEDAD[i.gravedad]?.[0] || ''}<br>${fmtFecha(i.fecha)}`)
        .addTo(capa);
    });
  }
  if (personal) {
    datos.personal.forEach((p) => {
      puntoMapa(p.lat, p.lng, C_MAPA.personal)
        .bindPopup(`<strong>${esc(p.nombre)}</strong><br>${esc(p.area || '')}${p.dentroConfinado ? '<br><b>Dentro de espacio confinado</b>' : ''}<br>Visto a las ${fmtHora(p.ultimaVez)}`)
        .addTo(capa);
    });
  }
  // Encuadre: todos los puntos; si no hay ninguno, la obra
  if (capa.getLayers().length) mapa.fitBounds(capa.getBounds().pad(0.25), { maxZoom: 17 });
  else if (datos.obra?.lat != null) mapa.setView([datos.obra.lat, datos.obra.lng], 16);
  return capa;
}

// ---------------- Enrutador ----------------

const VISTAS = {
  inicio: { titulo: 'Inicio', render: vistaInicio },
  trabajadores: { titulo: 'Trabajadores', render: vistaTrabajadores },
  reportes: { titulo: 'Reportes', render: () => vistaReportes(null) },
  incidentes: { titulo: 'Incidentes', render: () => vistaReportes('INCIDENTE') },
  zonas: { titulo: 'Zonas de riesgo', render: vistaZonas },
  usuarios: { titulo: 'Usuarios', render: vistaUsuarios, soloAdmin: true },
};
let graficos = [];

async function navegar() {
  if (!sesion) return;
  let ruta = (location.hash.replace(/^#\//, '') || 'inicio').split('?')[0];
  if (!VISTAS[ruta] || (VISTAS[ruta].soloAdmin && sesion.usuario.rol !== 'ADMIN')) ruta = 'inicio';
  const vista = VISTAS[ruta];

  // Limpiar mapas y gráficos de la vista anterior
  mapasActivos.forEach((m) => m.remove());
  mapasActivos = [];
  graficos.forEach((g) => g.destroy());
  graficos = [];

  document.querySelectorAll('#menu a').forEach((a) => a.classList.toggle('activo', a.dataset.ruta === ruta));
  menuMovil(false);
  $('#titulo').textContent = vista.titulo;
  const contenedor = $('#vista');
  contenedor.innerHTML = '<p class="cargando">Cargando…</p>';
  try {
    await vista.render(contenedor);
  } catch (err) {
    if (err.message !== 'Sesión expirada') contenedor.innerHTML = `<p class="error">${esc(err.message)}</p>`;
  }
}
window.addEventListener('hashchange', navegar);

function iniciarApp() {
  const u = sesion.usuario;
  $('#login').hidden = true;
  $('#app').hidden = false;
  $('#usuario-nombre').textContent = u.nombre;
  $('#usuario-rol').textContent = ROLES[u.rol] || u.rol;
  $('#avatar').textContent = (u.nombre || '?').trim().split(/\s+/).slice(0, 2).map((p) => p.charAt(0)).join('').toUpperCase();
  $('#fecha-hoy').textContent = new Date().toLocaleDateString('es-PE', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' });
  document.querySelectorAll('[data-solo-admin]').forEach((el) => { el.hidden = u.rol !== 'ADMIN'; });
  navegar();
}

// ---------------- Vista: Inicio ----------------

function tendencia(variacion, menosEsMejor) {
  if (variacion == null) return '<span class="tendencia neutra">Sin datos del mes anterior</span>';
  if (variacion === 0) return '<span class="tendencia neutra">Sin cambios vs. mes anterior</span>';
  const bueno = menosEsMejor ? variacion < 0 : variacion > 0;
  return `<span class="tendencia ${bueno ? 'sube' : 'baja'}">${variacion > 0 ? '+' : ''}${variacion}% vs. mes anterior</span>`;
}

function kpi(titulo, valor, detalle, icono, tono, tonoClaro) {
  return `<div class="kpi" style="--tono:${tono};--tono-claro:${tonoClaro}">
    <div class="kpi-cab"><span class="kpi-icono">${icono}</span><small>${titulo}</small></div>
    <strong>${valor}</strong>${detalle}
  </div>`;
}

const ICONOS = {
  personal: '<svg viewBox="0 0 24 24"><path d="M12 12a5 5 0 1 0 0-10 5 5 0 0 0 0 10Zm0 2c-5.3 0-9 2.7-9 6v2h18v-2c0-3.3-3.7-6-9-6Z"/></svg>',
  incidente: '<svg viewBox="0 0 24 24"><path d="M12 2 1 21h22Zm-1 7h2v6h-2Zm0 8h2v2h-2Z"/></svg>',
  inspeccion: '<svg viewBox="0 0 24 24"><path d="M6 2h9l5 5v15H6a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2Zm3.5 15.5 7-7-1.4-1.4-5.6 5.6-2.6-2.6L5.5 13.5Z"/></svg>',
  zona: '<svg viewBox="0 0 24 24"><path d="M12 7a5 5 0 1 0 0 10 5 5 0 0 0 0-10Zm0-5 2 3h-4Zm0 20-2-3h4ZM2 12l3-2v4Zm20 0-3 2v-4Z"/></svg>',
};

async function vistaInicio(contenedor) {
  const [r, mapa, reportes] = await Promise.all([
    api('/dashboard/resumen'),
    api('/mapa'),
    api('/reportes?limite=8'),
  ]);

  const diffHoy = r.personalEnCampo.diferenciaVsAyer;
  contenedor.innerHTML = `
    <div class="kpis">
      ${kpi('Trabajadores en campo (12 h)', r.personalEnCampo.total,
        `<span class="tendencia ${diffHoy > 0 ? 'sube' : diffHoy < 0 ? 'baja' : 'neutra'}">${r.personalEnCampo.hoy} hoy (${diffHoy >= 0 ? '+' : ''}${diffHoy} vs. ayer)</span>`,
        ICONOS.personal, 'var(--azul-marca)', 'var(--azul-brillante)')}
      ${kpi('Incidentes del mes', r.incidentesMes.total, tendencia(r.incidentesMes.variacion, true), ICONOS.incidente, 'var(--rojo)', 'var(--rojo-claro)')}
      ${kpi('Inspecciones del mes', r.inspeccionesMes.total, tendencia(r.inspeccionesMes.variacion, false), ICONOS.inspeccion, 'var(--verde)', 'var(--verde-claro)')}
      ${kpi('Zonas de riesgo', r.zonas.riesgo, `<span class="tendencia neutra">${r.zonas.seguras} área(s) segura(s)</span>`, ICONOS.zona, 'var(--naranja)', 'var(--naranja-claro)')}
    </div>

    <div id="clima-obra"><section class="tarjeta"><p class="cargando">Obteniendo el clima de la obra…</p></section></div>

    ${r.pendientesRevision > 0 ? `<div class="aviso-revision">${ICONOS.incidente}
      Hay ${r.pendientesRevision} reporte(s) en revisión esperando aprobación.
      <a href="#/reportes?estado=EN_REVISION">Revisar</a></div>` : ''}

    <div class="fila-2">
      <section class="tarjeta">
        <h3>Incidentes por tipo <small class="nota">(${nombreMes(r.mes)})</small></h3>
        <div id="dona"></div>
      </section>
      <section class="tarjeta">
        <h3>Ubicación de incidencias</h3>
        <div id="mapa-inicio" class="mapa"></div>
        <div class="mapa-leyenda">
          <span><i class="punto" style="background:${C_MAPA.incidente}"></i>Incidente</span>
          <span><i class="punto" style="background:${C_MAPA.personal}"></i>Personal</span>
          <span><i class="punto" style="background:${C_MAPA.riesgo}"></i>Zona de riesgo</span>
          <span><i class="punto" style="background:${C_MAPA.segura}"></i>Área segura</span>
        </div>
      </section>
    </div>

    <div class="fila-3">
      <section class="tarjeta">
        <div class="tarjeta-cabecera"><h3>Últimos reportes</h3><a href="#/reportes">Ver todos</a></div>
        <div class="tabla-envoltura">${tablaReportes(reportes, true)}</div>
      </section>
      <section class="tarjeta">
        <h3>Reporte mensual</h3>
        <div class="formulario">
          <label>Mes<input type="month" id="mes-reporte" value="${r.mes}" max="${r.mes}"></label>
          <button class="btn btn-primario btn-bloque" id="btn-pdf">
            <svg viewBox="0 0 24 24"><path d="M6 2h9l5 5v15H6a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2Zm6 16 4-4h-3V9h-2v5H8Z"/></svg>Generar PDF
          </button>
          <p class="nota">Se abre la ventana de impresión: elige <b>Guardar como PDF</b>.</p>
        </div>
      </section>
    </div>`;

  dibujarDona($('#dona'), r.incidentesPorCategoria);
  dibujarDatosMapa(crearMapa($('#mapa-inicio')), mapa);
  cargarClimaObra($('#clima-obra'), mapa.obra);
  activarFilasReportes(contenedor);
  $('#btn-pdf').addEventListener('click', () => generarReporteMensual($('#mes-reporte').value));
}

// ---------------- Clima de la obra (Open-Meteo: gratis y sin clave) ----------------

const CLIMA_DESC = {
  0: 'Despejado', 1: 'Mayormente despejado', 2: 'Parcialmente nublado', 3: 'Nublado', 45: 'Neblina', 48: 'Neblina',
  51: 'Llovizna ligera', 53: 'Llovizna', 55: 'Llovizna', 56: 'Llovizna helada', 57: 'Llovizna helada',
  61: 'Lluvia ligera', 63: 'Lluvia', 65: 'Lluvia intensa', 66: 'Lluvia helada', 67: 'Lluvia helada',
  71: 'Nieve', 73: 'Nieve', 75: 'Nieve', 77: 'Nieve', 80: 'Chubascos', 81: 'Chubascos', 82: 'Chubascos fuertes',
  85: 'Chubascos de nieve', 86: 'Chubascos de nieve', 95: 'Tormenta eléctrica', 96: 'Tormenta con granizo', 99: 'Tormenta con granizo',
};
const descClima = (codigo, dia) => (codigo === 0 ? (dia ? 'Soleado' : 'Despejado') : CLIMA_DESC[codigo] || 'Nublado');

function iconoClima(codigo, dia) {
  if (codigo === 0 || codigo === 1) return dia ? '☀️' : '🌙';
  if (codigo === 2) return dia ? '⛅' : '☁️';
  if (codigo >= 95) return '⛈️';
  if ((codigo >= 51 && codigo <= 67) || (codigo >= 80 && codigo <= 82)) return '🌧️';
  if ((codigo >= 71 && codigo <= 77) || codigo === 85 || codigo === 86) return '🌨️';
  if (codigo === 45 || codigo === 48) return '🌫️';
  return '☁️';
}

// Mismas reglas de seguridad que la app móvil (data/clima/Clima.kt)
function alertasClima(c) {
  const a = [];
  const lluvia = (c.codigo >= 51 && c.codigo <= 67) || (c.codigo >= 80 && c.codigo <= 82) || c.precipitacion >= 0.2;
  if (c.codigo >= 95) a.push(['tormenta', '⛈️', 'Tormenta eléctrica', 'Detén los trabajos en exteriores y aléjate de estructuras metálicas y equipos altos.']);
  if (c.rafagas >= 50 || c.viento >= 40) a.push(['viento', '💨', `Ráfagas de ${Math.max(c.rafagas, c.viento)} km/h`, 'Suspender trabajos en altura e izaje con grúa hasta que baje el viento.']);
  if (c.sensacion >= 32) a.push(['calor', '🥵', `Calor intenso (${c.sensacion}°)`, 'Pausas de hidratación y sombra: riesgo de golpe de calor.']);
  if (c.uv >= 8) a.push(['uv', '☀️', `Radiación UV ${c.uv >= 11 ? 'extrema' : 'muy alta'} (${c.uv})`, 'Bloqueador, cubrenuca y lentes. Hidratación cada hora.']);
  if (lluvia) a.push(['lluvia', '🌧️', `${c.codigo >= 51 && c.codigo <= 57 ? 'Llovizna' : 'Lluvia'}: superficies resbaladizas`, 'Revisa taludes y entibado de las zanjas antes de ingresar. Usa calzado antideslizante.']);
  return a;
}

async function cargarClimaObra(contenedor, obra) {
  const lat = obra?.lat ?? -12.0464;
  const lng = obra?.lng ?? -77.0428;
  try {
    const q = new URLSearchParams({
      latitude: lat, longitude: lng, timezone: 'auto', forecast_hours: 8,
      current: 'temperature_2m,apparent_temperature,relative_humidity_2m,precipitation,weather_code,wind_speed_10m,wind_gusts_10m,uv_index,is_day',
      hourly: 'temperature_2m,weather_code,is_day',
    });
    const resp = await fetch(`https://api.open-meteo.com/v1/forecast?${q}`);
    if (!resp.ok) throw new Error();
    const { current: a, hourly: h } = await resp.json();
    const r = Math.round;
    const c = {
      temperatura: r(a.temperature_2m), sensacion: r(a.apparent_temperature), humedad: r(a.relative_humidity_2m),
      precipitacion: a.precipitation || 0, codigo: a.weather_code, viento: r(a.wind_speed_10m),
      rafagas: r(a.wind_gusts_10m ?? a.wind_speed_10m), uv: r(a.uv_index || 0), dia: a.is_day === 1,
    };
    const horaActual = a.time.slice(0, 13);
    const inicio = Math.max(0, h.time.findIndex((t) => t.slice(0, 13) > horaActual));
    const horas = h.time.slice(inicio, inicio + 6).map((t, i) => ({
      hora: `${t.slice(11, 13)}h`, temp: r(h.temperature_2m[inicio + i]), codigo: h.weather_code[inicio + i], dia: h.is_day[inicio + i] === 1,
    }));
    const alertas = alertasClima(c);
    contenedor.innerHTML = `
      <section class="clima-panel ${c.dia ? 'dia' : 'noche'}">
        <div class="clima-principal">
          <div class="clima-lugar">📍 ${esc(obra?.nombre || 'Obra')} · actualizado ${a.time.slice(11, 16)}</div>
          <div class="clima-ahora">
            <span class="clima-icono">${iconoClima(c.codigo, c.dia)}</span>
            <strong>${c.temperatura}<small>°C</small></strong>
            <div><b>${descClima(c.codigo, c.dia)}</b><span>Sensación ${c.sensacion}° · Humedad ${c.humedad}%</span></div>
          </div>
        </div>
        <div class="clima-metricas">
          <div><small>Viento</small><b>${c.viento} km/h</b></div>
          <div><small>Ráfagas</small><b>${c.rafagas} km/h</b></div>
          <div><small>Lluvia</small><b>${c.precipitacion} mm</b></div>
          <div><small>UV</small><b>${c.uv}</b></div>
        </div>
        <div class="clima-horas">${horas.map((x) => `<div><small>${x.hora}</small><span>${iconoClima(x.codigo, x.dia)}</span><b>${x.temp}°</b></div>`).join('')}</div>
      </section>
      ${alertas.length ? `<div class="clima-alertas">${alertas.map(([tipo, ic, tit, txt]) =>
        `<div class="clima-alerta alerta-${tipo}"><span class="ic">${ic}</span><div><b>${tit}</b><span>${txt}</span></div></div>`).join('')}</div>` : ''}`;
  } catch {
    contenedor.innerHTML = '<section class="tarjeta"><p class="nota">No se pudo obtener el clima de la obra en este momento.</p></section>';
  }
}

// Clima guardado al registrar el incidente (detalle del reporte)
function htmlClimaIncidente(c) {
  if (!c) return '';
  const hora = c.hora ? new Date(c.hora).toLocaleTimeString('es-PE', { hour: '2-digit', minute: '2-digit' }) : '';
  return `<h4>Clima al momento del incidente</h4>
    <div class="clima-incidente">
      <div><span>${iconoClima(c.codigo, c.esDeDia)}</span><b>${c.temperatura ?? '-'}°C</b><small>${esc(c.descripcion || '')}${hora ? ` · ${hora}` : ''}</small></div>
      <div><small>Sensación</small><b>${c.sensacion ?? '-'}°</b></div>
      <div><small>Viento / ráfagas</small><b>${c.viento ?? '-'} / ${c.rafagas ?? '-'} km/h</b></div>
      <div><small>Lluvia</small><b>${c.precipitacion ?? 0} mm</b></div>
      <div><small>Humedad</small><b>${c.humedad ?? '-'}%</b></div>
      <div><small>UV</small><b>${c.uv ?? '-'}</b></div>
    </div>`;
}

function dibujarDona(contenedor, categorias) {
  const total = categorias.reduce((s, c) => s + c.total, 0);
  if (total === 0) {
    contenedor.innerHTML = '<p class="vacio">Sin incidentes registrados este mes.</p>';
    return;
  }
  contenedor.innerHTML = `<div class="dona">
    <div class="dona-lienzo"><canvas></canvas><div class="dona-centro"><div><strong>${total}</strong><small>Total</small></div></div></div>
    <ul class="leyenda">${categorias.map((c, i) => `<li><span class="punto" style="background:${COLORES_DONA[i % COLORES_DONA.length]}"></span><span>${esc(c.categoria)}</span><strong>${c.total}</strong></li>`).join('')}</ul>
  </div>`;
  graficos.push(new Chart(contenedor.querySelector('canvas'), {
    type: 'doughnut',
    data: {
      labels: categorias.map((c) => c.categoria),
      datasets: [{ data: categorias.map((c) => c.total), backgroundColor: categorias.map((_, i) => COLORES_DONA[i % COLORES_DONA.length]), borderWidth: 3, borderColor: '#fff', hoverOffset: 4 }],
    },
    options: { cutout: '72%', plugins: { legend: { display: false } }, maintainAspectRatio: false },
  }));
}

// ---------------- Tabla y detalle de reportes ----------------

// compacta = sin columnas de obra y usuario (tabla del inicio)
function tablaReportes(reportes, compacta = false) {
  if (!reportes.length) return '<p class="vacio">No hay reportes con estos filtros.</p>';
  return `<table>
    <thead><tr><th>Fecha</th><th>Tipo</th><th>Detalle</th>${compacta ? '' : '<th>Obra</th><th>Registrado por</th>'}<th>Estado</th></tr></thead>
    <tbody>${reportes.map((r) => `
      <tr class="clic" data-origen="${r.origen}" data-id="${r.id}">
        <td>${fmtFecha(r.fecha)}</td>
        <td><span class="punto" style="background:${TIPOS[r.tipo]?.color};display:inline-block;margin-right:6px"></span>${esc(r.titulo)}</td>
        <td class="envolver">${esc(r.resumen || '-')}</td>
        ${compacta ? '' : `<td>${esc(r.obra || '-')}</td><td>${esc(r.usuario || '-')}</td>`}
        <td>${chipEstado(r.estado)}</td>
      </tr>`).join('')}</tbody>
  </table>`;
}

function activarFilasReportes(raiz, alCambiar) {
  raiz.querySelectorAll('tr[data-origen]').forEach((fila) => {
    fila.addEventListener('click', () => abrirDetalle(fila.dataset.origen, Number(fila.dataset.id), alCambiar));
  });
}

async function vistaReportes(tipoFijo) {
  const contenedor = $('#vista');
  const params = new URLSearchParams(location.hash.split('?')[1] || '');
  const filtros = { tipo: tipoFijo || params.get('tipo') || '', estado: params.get('estado') || '' };

  contenedor.innerHTML = `<section class="tarjeta">
    <div class="tarjeta-cabecera">
      <div class="filtros">
        ${tipoFijo ? '' : `<label>Tipo <select id="f-tipo"><option value="">Todos</option>
          ${Object.entries(TIPOS).map(([k, v]) => `<option value="${k}" ${filtros.tipo === k ? 'selected' : ''}>${v.corto}</option>`).join('')}</select></label>`}
        <label>Estado <select id="f-estado">
          <option value="">Todos</option>
          <option value="EN_REVISION" ${filtros.estado === 'EN_REVISION' ? 'selected' : ''}>En revisión</option>
          <option value="APROBADO" ${filtros.estado === 'APROBADO' ? 'selected' : ''}>Aprobado</option>
        </select></label>
      </div>
      <span class="nota" id="conteo"></span>
    </div>
    <div class="tabla-envoltura" id="tabla"><p class="cargando">Cargando…</p></div>
  </section>`;

  async function cargar() {
    const q = new URLSearchParams({ limite: '200' });
    if (filtros.tipo) q.set('tipo', filtros.tipo);
    if (filtros.estado) q.set('estado', filtros.estado);
    const lista = await api(`/reportes?${q}`);
    $('#tabla').innerHTML = tablaReportes(lista);
    $('#conteo').textContent = `${lista.length} reporte(s)${lista.length === 200 ? ' (se muestran los 200 más recientes)' : ''}`;
    activarFilasReportes($('#tabla'), cargar);
  }

  $('#f-tipo')?.addEventListener('change', (e) => { filtros.tipo = e.target.value; cargar(); });
  $('#f-estado').addEventListener('change', (e) => { filtros.estado = e.target.value; cargar(); });
  await cargar();
}

function listaChecklist(items, si, no) {
  if (!items?.length) return '';
  return `<ul class="checklist">${items.map((c) => `<li><span>${esc(c.item)}</span>
    <span class="chip ${c.cumple ? 'chip-verde' : 'chip-rojo'}">${c.cumple ? si : no}</span></li>`).join('')}</ul>`;
}

function htmlFotos(evidencias) {
  if (!evidencias?.length) return '';
  return `<h4>Fotos (${evidencias.length})</h4><div class="fotos">
    ${evidencias.map((e) => `<img src="${esc(e.url)}" alt="Foto de evidencia" loading="lazy" data-foto="${esc(e.url)}">`).join('')}</div>`;
}

async function abrirDetalle(origen, id, alCambiar) {
  const esIncidente = origen === 'INCIDENTE';
  const cuerpo = abrirModal('Detalle del reporte', '<p class="cargando">Cargando…</p>');
  let d;
  try {
    d = await api(esIncidente ? `/incidentes/${id}` : `/inspecciones/${id}`);
  } catch (err) {
    cuerpo.innerHTML = `<p class="error">${esc(err.message)}</p>`;
    return;
  }

  const tipo = esIncidente ? 'INCIDENTE' : d.tipo;
  const titulo = esIncidente ? (d.tipo === 'ACCIDENTE' ? 'Accidente' : 'Casi accidente') : TIPOS[d.tipo].nombre;
  const fecha = esIncidente ? d.fecha : d.creadoEn;
  let especifico = '';

  if (esIncidente) {
    const [g, cls] = GRAVEDAD[d.gravedad] || [d.gravedad, 'chip-gris'];
    especifico = `<dl class="datos">
        <dt>Tipo</dt><dd>${esc(d.categoria || '-')}</dd>
        <dt>Gravedad</dt><dd><span class="chip ${cls}">${g}</span></dd>
      </dl>
      <h4>Descripción</h4><p style="margin:0">${esc(d.descripcion)}</p>
      ${htmlClimaIncidente(d.clima)}`;
  } else if (d.tipo === 'ZANJA') {
    especifico = `<dl class="datos"><dt>Profundidad</dt><dd>${d.datos?.profundidad != null ? fmtNumero(d.datos.profundidad) + ' m' : '-'}</dd></dl>
      <h4>Checklist de seguridad</h4>${listaChecklist(d.checklist, 'Cumple', 'No cumple')}
      ${d.firma ? `<h4>Firma del supervisor</h4><img class="firma" src="${esc(d.firma)}" alt="Firma">` : ''}`;
  } else if (d.tipo === 'ESPACIO_CONFINADO') {
    const g = d.medicionGas;
    const ingreso = g?.horaIngreso ? new Date(g.horaIngreso) : null;
    const salida = g?.horaSalida ? new Date(g.horaSalida) : null;
    const perm = ingreso && salida ? Math.round((salida - ingreso) / 60000) : null;
    especifico = `<dl class="datos">
        <dt>Trabajador</dt><dd>${esc(d.trabajador?.nombre || '-')}</dd>
        <dt>Lugar</dt><dd>${esc(d.datos?.lugar || '-')}</dd>
        <dt>Ingreso</dt><dd>${fmtFecha(g?.horaIngreso)}</dd>
        <dt>Salida</dt><dd>${salida ? fmtFecha(g.horaSalida) : '<span class="chip chip-naranja">Aún dentro</span>'}</dd>
        ${perm != null ? `<dt>Permanencia</dt><dd>${Math.floor(perm / 60)} h ${perm % 60} min</dd>` : ''}
      </dl>
      ${g ? `<h4>Mediciones de gases</h4><div class="gases">
        <div><small>H₂S</small><strong>${fmtNumero(g.h2s)} ppm</strong></div>
        <div><small>O₂</small><strong>${fmtNumero(g.o2)} %</strong></div>
        <div><small>Explosividad</small><strong>${fmtNumero(g.lel)} % LEL</strong></div></div>` : ''}`;
  } else if (d.tipo === 'EPP') {
    especifico = `<dl class="datos"><dt>Trabajador</dt><dd>${esc(d.trabajador?.nombre || '-')}</dd><dt>Área</dt><dd>${esc(d.trabajador?.area || '-')}</dd></dl>
      <h4>Equipo de protección</h4>${listaChecklist(d.checklist, 'Cumple', 'Falta')}`;
  } else if (d.tipo === 'VEHICULAR') {
    especifico = `<dl class="datos"><dt>Vigía</dt><dd>${esc(d.trabajador?.nombre || '-')}</dd><dt>Área</dt><dd>${esc(d.trabajador?.area || '-')}</dd></dl>
      <h4>Inspección de desvíos</h4>${listaChecklist(d.checklist, 'Verificado', 'Pendiente')}`;
  }

  const gps = d.lat != null && d.lng != null
    ? `<a href="https://www.openstreetmap.org/?mlat=${d.lat}&mlon=${d.lng}#map=18/${d.lat}/${d.lng}" target="_blank" rel="noopener">${d.lat.toFixed(5)}, ${d.lng.toFixed(5)}</a>`
    : 'Sin GPS';

  function pintar() {
    const aprobado = d.estado === 'APROBADO';
    cuerpo.innerHTML = `
      <div class="tarjeta-cabecera" style="margin:0">
        <div><h3 style="color:${TIPOS[tipo].color}">${esc(titulo)}</h3><span class="nota">${fmtFecha(fecha)}</span></div>
        ${chipEstado(d.estado)}
      </div>
      <dl class="datos">
        <dt>Obra</dt><dd>${esc(d.obra?.nombre || '-')}</dd>
        <dt>Registrado por</dt><dd>${esc(d.usuario?.nombre || '-')}</dd>
        <dt>Ubicación</dt><dd>${gps}</dd>
      </dl>
      ${especifico}
      ${d.observaciones ? `<h4>Observaciones</h4><p style="margin:0">${esc(d.observaciones)}</p>` : ''}
      ${htmlFotos(d.evidencias)}
      <div class="acciones-modal">
        <button class="btn ${aprobado ? 'btn-naranja' : 'btn-verde'}" id="btn-estado">${aprobado ? 'Devolver a revisión' : 'Aprobar'}</button>
      </div>`;

    cuerpo.querySelectorAll('[data-foto]').forEach((img) => img.addEventListener('click', () => {
      window.open(img.dataset.foto, '_blank', 'noopener');
    }));
    $('#btn-estado').addEventListener('click', async (e) => {
      e.target.disabled = true;
      const nuevo = aprobado ? 'EN_REVISION' : 'APROBADO';
      try {
        await api(`${esIncidente ? '/incidentes' : '/inspecciones'}/${id}/estado`, { method: 'PATCH', body: { estado: nuevo } });
        d.estado = nuevo;
        avisar(nuevo === 'APROBADO' ? 'Reporte aprobado' : 'Reporte devuelto a revisión');
        pintar();
        alCambiar?.();
      } catch (err) {
        avisar(err.message, true);
        e.target.disabled = false;
      }
    });
  }
  pintar();
}

// ---------------- Vista: Trabajadores ----------------

async function vistaTrabajadores(contenedor) {
  const [trabajadores, obras] = await Promise.all([api('/trabajadores?incluirInactivos=1'), api('/obras')]);

  contenedor.innerHTML = `<section class="tarjeta">
    <div class="tarjeta-cabecera">
      <h3>${trabajadores.filter((t) => t.activo).length} trabajador(es) activo(s)</h3>
      <div class="filtros">
        <button class="btn btn-fantasma" id="btn-imprimir-qr">Imprimir fotochecks QR</button>
        <button class="btn btn-primario" id="btn-nuevo">+ Nuevo trabajador</button>
      </div>
    </div>
    <div class="tabla-envoltura">${trabajadores.length ? `<table>
      <thead><tr><th>Código QR</th><th>Nombre</th><th>Área</th><th>Obra</th><th>Estado</th><th></th></tr></thead>
      <tbody>${trabajadores.map((t) => `<tr>
        <td><strong>${esc(t.codigoQr)}</strong></td>
        <td>${esc(t.nombre)}</td>
        <td>${esc(t.area || '-')}</td>
        <td>${esc(t.obra?.nombre || '-')}</td>
        <td>${t.activo ? '<span class="chip chip-verde">Activo</span>' : '<span class="chip chip-gris">Inactivo</span>'}</td>
        <td style="text-align:right">
          <button class="btn btn-fantasma btn-chico" data-qr="${t.id}">QR</button>
          <button class="btn btn-fantasma btn-chico" data-editar="${t.id}">Editar</button>
          <button class="btn btn-chico ${t.activo ? 'btn-peligro' : 'btn-fantasma'}" data-activo="${t.id}">${t.activo ? 'Desactivar' : 'Activar'}</button>
        </td></tr>`).join('')}</tbody></table>` : '<p class="vacio">Aún no hay trabajadores.</p>'}
    </div>
  </section>`;

  const porId = (id) => trabajadores.find((t) => t.id === Number(id));

  $('#btn-nuevo').addEventListener('click', () => formularioTrabajador(null, obras));
  $('#btn-imprimir-qr').addEventListener('click', () => imprimirFotochecks(trabajadores.filter((t) => t.activo)));
  contenedor.querySelectorAll('[data-editar]').forEach((b) => b.addEventListener('click', () => formularioTrabajador(porId(b.dataset.editar), obras)));
  contenedor.querySelectorAll('[data-qr]').forEach((b) => b.addEventListener('click', () => {
    const t = porId(b.dataset.qr);
    const cuerpo = abrirModal(`QR de ${t.nombre}`, `<div class="qr-tarjeta">
      <img src="${qrDataUrl(t.codigoQr)}" alt="QR ${esc(t.codigoQr)}">
      <strong>${esc(t.nombre)}</strong><span class="nota">${esc(t.area || '')} · ${esc(t.codigoQr)}</span>
      <button class="btn btn-primario" id="btn-uno">Imprimir</button></div>`);
    cuerpo.querySelector('#btn-uno').addEventListener('click', () => imprimirFotochecks([t]));
  }));
  contenedor.querySelectorAll('[data-activo]').forEach((b) => b.addEventListener('click', async () => {
    const t = porId(b.dataset.activo);
    if (t.activo && !confirm(`¿Desactivar a ${t.nombre}? Su QR dejará de funcionar en la app.`)) return;
    try {
      await api(`/trabajadores/${t.id}`, { method: 'PATCH', body: { activo: !t.activo } });
      avisar(t.activo ? 'Trabajador desactivado' : 'Trabajador activado');
      navegar();
    } catch (err) { avisar(err.message, true); }
  }));
}

function formularioTrabajador(t, obras) {
  const cuerpo = abrirModal(t ? `Editar ${t.nombre}` : 'Nuevo trabajador', `<form class="formulario" id="form-trab">
    <label>Nombre completo<input name="nombre" required maxlength="120" value="${esc(t?.nombre || '')}"></label>
    <label>Área / cargo<input name="area" maxlength="100" placeholder="Ej. Operaciones, Vigía de seguridad" value="${esc(t?.area || '')}"></label>
    <label>Obra<select name="obraId">${obras.map((o) => `<option value="${o.id}" ${t?.obraId === o.id ? 'selected' : ''}>${esc(o.nombre)}</option>`).join('')}</select></label>
    ${t ? '' : '<p class="nota">El código QR (TRB-0004, TRB-0005…) se genera automáticamente.</p>'}
    <p class="error" id="form-error" hidden></p>
    <div class="acciones"><button type="button" class="btn btn-fantasma" id="btn-cancelar">Cancelar</button><button class="btn btn-primario">Guardar</button></div>
  </form>`);
  cuerpo.querySelector('#btn-cancelar').addEventListener('click', cerrarModal);
  cuerpo.querySelector('form').addEventListener('submit', async (e) => {
    e.preventDefault();
    const f = e.target;
    const body = { nombre: f.nombre.value, area: f.area.value || null, obraId: Number(f.obraId.value) };
    f.querySelector('button:last-child').disabled = true;
    try {
      const r = await api(t ? `/trabajadores/${t.id}` : '/trabajadores', { method: t ? 'PATCH' : 'POST', body });
      cerrarModal();
      avisar(t ? 'Trabajador actualizado' : `Trabajador creado con código ${r.codigoQr}`);
      navegar();
    } catch (err) {
      const el = cuerpo.querySelector('#form-error');
      el.textContent = err.message;
      el.hidden = false;
      f.querySelector('button:last-child').disabled = false;
    }
  });
}

function qrDataUrl(texto) {
  const qr = qrcode(0, 'M');
  qr.addData(texto);
  qr.make();
  return qr.createDataURL(8, 2);
}

function imprimir(html) {
  $('#impresion').innerHTML = html;
  // Pequeña espera para que el navegador pinte las imágenes antes de abrir el diálogo
  setTimeout(() => window.print(), 300);
}

function imprimirFotochecks(lista) {
  if (!lista.length) return avisar('No hay trabajadores activos', true);
  imprimir(`<div class="fotochecks">${lista.map((t) => `<div class="fotocheck">
    <small>SSOMA · ${esc(t.obra?.nombre || '')}</small>
    <img src="${qrDataUrl(t.codigoQr)}" alt="">
    <strong>${esc(t.nombre)}</strong><small>${esc(t.area || '')}</small><br><small>${esc(t.codigoQr)}</small>
  </div>`).join('')}</div>`);
}

// ---------------- Vista: Zonas ----------------

async function vistaZonas(contenedor) {
  const datos = await api('/mapa');
  contenedor.innerHTML = `
    <section class="tarjeta">
      <div class="tarjeta-cabecera"><h3>Mapa de zonas · ${esc(datos.obra.nombre)}</h3>
        <span class="nota">Haz clic en el mapa para crear una zona nueva</span></div>
      <div id="mapa-zonas" class="mapa mapa-alto"></div>
    </section>
    <section class="tarjeta">
      <h3>${datos.zonas.length} zona(s) activa(s)</h3>
      <div class="tabla-envoltura">${datos.zonas.length ? `<table>
        <thead><tr><th>Nombre</th><th>Tipo</th><th>Radio</th><th>Descripción</th><th></th></tr></thead>
        <tbody>${datos.zonas.map((z) => `<tr>
          <td><strong>${esc(z.nombre)}</strong></td>
          <td>${z.tipo === 'RIESGO' ? '<span class="chip chip-naranja">Zona de riesgo</span>' : '<span class="chip chip-verde">Área segura</span>'}</td>
          <td>${Math.round(z.radio)} m</td>
          <td class="envolver">${esc(z.descripcion || '-')}</td>
          <td style="text-align:right"><button class="btn btn-fantasma btn-chico" data-ver="${z.id}">Ver</button>
            <button class="btn btn-peligro btn-chico" data-borrar="${z.id}">Eliminar</button></td>
        </tr>`).join('')}</tbody></table>` : '<p class="vacio">No hay zonas. Crea una haciendo clic en el mapa o desde la app (mantén presionado el mapa).</p>'}
      </div>
    </section>`;

  const mapa = crearMapa($('#mapa-zonas'));
  mapa.scrollWheelZoom.enable();
  dibujarDatosMapa(mapa, datos);

  mapa.on('click', (e) => formularioZona(e.latlng, datos.obra.id));
  contenedor.querySelectorAll('[data-ver]').forEach((b) => b.addEventListener('click', () => {
    const z = datos.zonas.find((x) => x.id === Number(b.dataset.ver));
    mapa.setView([z.lat, z.lng], 18);
    $('#mapa-zonas').scrollIntoView({ behavior: 'smooth' });
  }));
  contenedor.querySelectorAll('[data-borrar]').forEach((b) => b.addEventListener('click', async () => {
    const z = datos.zonas.find((x) => x.id === Number(b.dataset.borrar));
    if (!confirm(`¿Eliminar la zona "${z.nombre}"?`)) return;
    try {
      await api(`/mapa/zonas/${z.id}`, { method: 'DELETE' });
      avisar('Zona eliminada');
      navegar();
    } catch (err) { avisar(err.message, true); }
  }));
}

function formularioZona(latlng, obraId) {
  const cuerpo = abrirModal('Nueva zona', `<form class="formulario">
    <label>Tipo<select name="tipo"><option value="RIESGO">Zona de riesgo</option><option value="SEGURA">Área segura</option></select></label>
    <label>Nombre<input name="nombre" required maxlength="120" placeholder="Ej. Excavación profunda"></label>
    <label>Radio (metros)<input name="radio" type="number" min="5" max="2000" step="1" value="30" required></label>
    <label>Descripción (opcional)<textarea name="descripcion" maxlength="500" rows="2"></textarea></label>
    <p class="nota">Centro: ${latlng.lat.toFixed(5)}, ${latlng.lng.toFixed(5)}</p>
    <p class="error" id="form-error" hidden></p>
    <div class="acciones"><button type="button" class="btn btn-fantasma" id="btn-cancelar">Cancelar</button><button class="btn btn-primario">Guardar</button></div>
  </form>`);
  cuerpo.querySelector('#btn-cancelar').addEventListener('click', cerrarModal);
  cuerpo.querySelector('form').addEventListener('submit', async (e) => {
    e.preventDefault();
    const f = e.target;
    try {
      await api('/mapa/zonas', {
        method: 'POST',
        body: {
          nombre: f.nombre.value, tipo: f.tipo.value, radio: Number(f.radio.value),
          descripcion: f.descripcion.value || null, lat: latlng.lat, lng: latlng.lng, obraId,
        },
      });
      cerrarModal();
      avisar('Zona creada');
      navegar();
    } catch (err) {
      const el = cuerpo.querySelector('#form-error');
      el.textContent = err.message;
      el.hidden = false;
    }
  });
}

// ---------------- Vista: Usuarios (solo ADMIN) ----------------

async function vistaUsuarios(contenedor) {
  const usuarios = await api('/usuarios');
  contenedor.innerHTML = `<section class="tarjeta">
    <div class="tarjeta-cabecera"><h3>${usuarios.length} usuario(s)</h3>
      <span class="nota">Las cuentas nuevas creadas desde la app empiezan como "Personal de campo".</span></div>
    <div class="tabla-envoltura"><table>
      <thead><tr><th>Nombre</th><th>Correo</th><th>Rol</th><th>Estado</th><th>Creado</th></tr></thead>
      <tbody>${usuarios.map((u) => {
        const yo = u.id === sesion.usuario.id;
        return `<tr>
          <td><strong>${esc(u.nombre)}</strong>${yo ? ' <span class="chip chip-azul">Tú</span>' : ''}</td>
          <td>${esc(u.email)}</td>
          <td><select data-rol="${u.id}" ${yo ? 'disabled' : ''}>${Object.entries(ROLES).map(([k, v]) => `<option value="${k}" ${u.rol === k ? 'selected' : ''}>${v}</option>`).join('')}</select></td>
          <td>${yo ? '<span class="chip chip-verde">Activo</span>'
            : `<button class="btn btn-chico ${u.activo ? 'btn-fantasma' : 'btn-peligro'}" data-activo="${u.id}">${u.activo ? 'Activo · desactivar' : 'Inactivo · activar'}</button>`}</td>
          <td>${fmtFecha(u.creadoEn)}</td>
        </tr>`;
      }).join('')}</tbody></table></div>
  </section>`;

  contenedor.querySelectorAll('[data-rol]').forEach((sel) => sel.addEventListener('change', async () => {
    try {
      await api(`/usuarios/${sel.dataset.rol}`, { method: 'PATCH', body: { rol: sel.value } });
      avisar(`Rol cambiado a ${ROLES[sel.value]}. El cambio aplica cuando el usuario vuelva a iniciar sesión.`);
    } catch (err) { avisar(err.message, true); navegar(); }
  }));
  contenedor.querySelectorAll('[data-activo]').forEach((b) => b.addEventListener('click', async () => {
    const u = usuarios.find((x) => x.id === Number(b.dataset.activo));
    if (u.activo && !confirm(`¿Desactivar a ${u.nombre}? Ya no podrá iniciar sesión.`)) return;
    try {
      await api(`/usuarios/${u.id}`, { method: 'PATCH', body: { activo: !u.activo } });
      avisar(u.activo ? 'Usuario desactivado' : 'Usuario activado');
      navegar();
    } catch (err) { avisar(err.message, true); }
  }));
}

// ---------------- Reporte mensual (PDF vía impresión) ----------------

const NOMBRE_GRAVEDAD = { LEVE: 'Leve', MODERADO: 'Moderado', SEVERO: 'Severo' };

async function generarReporteMensual(mes) {
  if (!mes) return avisar('Elige un mes', true);
  const boton = $('#btn-pdf');
  boton.disabled = true;
  try {
    const r = await api(`/dashboard/mensual?mes=${encodeURIComponent(mes)}`);
    const t = r.totales;
    imprimir(`
      <div class="rep-cabecera">
        <div><h1>Reporte mensual SSOMA</h1><p>Seguridad, Salud Ocupacional y Medio Ambiente</p></div>
        <div style="text-align:right"><strong style="font-size:16px;text-transform:capitalize">${nombreMes(r.mes)}</strong>
          <p>Generado el ${fmtFecha(r.generadoEn)} por ${esc(sesion.usuario.nombre)}</p></div>
      </div>

      <div class="rep-totales">
        <div><small>Inspecciones realizadas</small><strong>${t.inspecciones}</strong></div>
        <div><small>Incidentes</small><strong>${t.incidentes}</strong><small>${t.accidentes} accidente(s) · ${t.casiAccidentes} casi accidente(s)</small></div>
        <div><small>Pendientes de revisión</small><strong>${t.enRevision}</strong><small>Zonas creadas en el mes: ${t.zonasCreadas}</small></div>
      </div>

      <h2>Inspecciones por tipo</h2>
      <table><thead><tr><th>Tipo</th><th>Total</th><th>Aprobadas</th><th>En revisión</th><th>Ítems no conformes</th></tr></thead>
        <tbody>${r.inspeccionesPorTipo.map((i) => `<tr><td>${TIPOS[i.tipo].nombre}</td><td>${i.total}</td><td>${i.aprobadas}</td><td>${i.enRevision}</td><td>${i.itemsNoCumplidos}</td></tr>`).join('')}</tbody></table>

      <h2>Incidentes por tipo y gravedad</h2>
      ${r.incidentes.length ? `<table><thead><tr><th>Tipo de incidente</th><th>Cantidad</th></tr></thead>
        <tbody>${r.incidentesPorCategoria.map((c) => `<tr><td>${esc(c.clave)}</td><td>${c.total}</td></tr>`).join('')}</tbody></table>
        <p class="nota" style="margin-top:6px">Gravedad: ${r.incidentesPorGravedad.map((g) => `${NOMBRE_GRAVEDAD[g.clave] || g.clave}: ${g.total}`).join(' · ')}</p>

        <h2>Detalle de incidentes</h2>
        <table><thead><tr><th>Fecha</th><th>Tipo</th><th>Gravedad</th><th>Descripción</th><th>Reportó</th><th>Estado</th></tr></thead>
          <tbody>${r.incidentes.map((i) => `<tr><td>${fmtFecha(i.fecha)}</td><td>${i.tipo === 'ACCIDENTE' ? 'Accidente' : 'Casi accidente'}<br><small>${esc(i.categoria || '')}</small></td>
            <td>${NOMBRE_GRAVEDAD[i.gravedad]}</td><td>${esc(i.descripcion)}</td><td>${esc(i.usuario || '-')}</td><td>${i.estado === 'APROBADO' ? 'Aprobado' : 'En revisión'}</td></tr>`).join('')}</tbody></table>`
        : '<p>No se registraron incidentes en el mes.</p>'}

      <h2>Detalle de inspecciones</h2>
      ${r.inspecciones.length ? `<table><thead><tr><th>Fecha</th><th>Tipo</th><th>Trabajador / vigía</th><th>No conformes</th><th>Registró</th><th>Estado</th></tr></thead>
        <tbody>${r.inspecciones.map((i) => `<tr><td>${fmtFecha(i.creadoEn)}</td><td>${TIPOS[i.tipo].nombre}${i.tipo === 'ZANJA' && i.datos?.profundidad != null ? `<br><small>${fmtNumero(i.datos.profundidad)} m</small>` : ''}${i.tipo === 'ESPACIO_CONFINADO' && i.datos?.lugar ? `<br><small>${esc(i.datos.lugar)}</small>` : ''}</td>
          <td>${esc(i.trabajador || '-')}</td><td>${i.itemsNoCumplidos}</td><td>${esc(i.usuario || '-')}</td><td>${i.estado === 'APROBADO' ? 'Aprobado' : 'En revisión'}</td></tr>`).join('')}</tbody></table>`
        : '<p>No se registraron inspecciones en el mes.</p>'}

      <div class="rep-pie"><div>Jefe de Seguridad</div><div>Gerencia de Obra</div></div>`);
  } catch (err) {
    avisar(err.message, true);
  } finally {
    boton.disabled = false;
  }
}

// ---------------- Arranque ----------------

if (sesion?.token && ROLES_PANEL.includes(sesion.usuario?.rol)) iniciarApp();
else mostrarLogin();
