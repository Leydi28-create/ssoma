// Clima en un lugar y momento dados (Open-Meteo: gratis y sin clave).
// Se usa para guardar el clima del momento de cada incidente, útil en la investigación.
// Funciona también con incidentes enviados horas después (modo sin conexión de la app):
// se pide el dato horario del día del incidente, no el clima "de ahora".

const URL_API = 'https://api.open-meteo.com/v1/forecast';
const TIEMPO_MAX_MS = 6000;

const DESCRIPCIONES = {
  0: 'Despejado', 1: 'Mayormente despejado', 2: 'Parcialmente nublado', 3: 'Nublado',
  45: 'Neblina', 48: 'Neblina',
  51: 'Llovizna ligera', 53: 'Llovizna', 55: 'Llovizna', 56: 'Llovizna helada', 57: 'Llovizna helada',
  61: 'Lluvia ligera', 63: 'Lluvia', 65: 'Lluvia intensa', 66: 'Lluvia helada', 67: 'Lluvia helada',
  71: 'Nieve', 73: 'Nieve', 75: 'Nieve', 77: 'Nieve',
  80: 'Chubascos', 81: 'Chubascos', 82: 'Chubascos fuertes', 85: 'Chubascos de nieve', 86: 'Chubascos de nieve',
  95: 'Tormenta eléctrica', 96: 'Tormenta con granizo', 99: 'Tormenta con granizo',
};

function descripcionDe(codigo, esDeDia) {
  if (codigo === 0) return esDeDia ? 'Soleado' : 'Despejado';
  return DESCRIPCIONES[codigo] ?? 'Nublado';
}

const redondear = (n) => (typeof n === 'number' ? Math.round(n * 10) / 10 : null);

/**
 * Devuelve el clima a la hora de `fecha` en (lat, lng), o null si no se pudo obtener.
 * Nunca lanza error: el incidente se guarda aunque el clima falle.
 */
async function climaEn(lat, lng, fecha = new Date()) {
  try {
    if (typeof lat !== 'number' || typeof lng !== 'number') return null;
    const momento = new Date(fecha);
    if (Number.isNaN(momento.getTime())) return null;

    const dia = momento.toISOString().slice(0, 10); // fecha en UTC
    const parametros = new URLSearchParams({
      latitude: String(lat),
      longitude: String(lng),
      hourly: 'temperature_2m,apparent_temperature,relative_humidity_2m,precipitation,weather_code,wind_speed_10m,wind_gusts_10m,uv_index,is_day',
      start_date: dia,
      end_date: dia,
      timezone: 'GMT',
    });
    const respuesta = await fetch(`${URL_API}?${parametros}`, { signal: AbortSignal.timeout(TIEMPO_MAX_MS) });
    if (!respuesta.ok) return null;
    const { hourly: h } = await respuesta.json();
    if (!h?.time?.length) return null;

    // Hora más cercana al incidente ("2026-12-08T21" en UTC)
    const horaBuscada = momento.toISOString().slice(0, 13);
    let i = h.time.findIndex((t) => t.slice(0, 13) === horaBuscada);
    if (i < 0) i = h.time.length - 1;
    if (h.temperature_2m?.[i] == null) return null;

    const codigo = h.weather_code?.[i] ?? 3;
    const esDeDia = h.is_day?.[i] === 1;
    return {
      hora: `${h.time[i]}:00Z`,
      descripcion: descripcionDe(codigo, esDeDia),
      codigo,
      temperatura: redondear(h.temperature_2m[i]),
      sensacion: redondear(h.apparent_temperature?.[i]),
      humedad: h.relative_humidity_2m?.[i] ?? null,
      precipitacion: redondear(h.precipitation?.[i]),
      viento: redondear(h.wind_speed_10m?.[i]),
      rafagas: redondear(h.wind_gusts_10m?.[i]),
      uv: redondear(h.uv_index?.[i]),
      esDeDia,
      fuente: 'Open-Meteo',
    };
  } catch (err) {
    console.warn('No se pudo obtener el clima:', err.message);
    return null;
  }
}

module.exports = { climaEn, descripcionDe };
