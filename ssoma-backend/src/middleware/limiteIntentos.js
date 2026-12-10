// Límite de intentos de login: evita que alguien pruebe miles de contraseñas por fuerza bruta.
// Se cuenta por IP + email; se guarda en memoria (suficiente para un solo servidor).

const VENTANA_MS = 15 * 60 * 1000; // 15 minutos
const MAX_INTENTOS = 10;

const intentos = new Map(); // clave -> { cantidad, desde }

function clave(req) {
  const email = String(req.body?.email || '').toLowerCase().trim();
  return `${req.ip}|${email}`;
}

function limitarLogin(req, res, next) {
  const ahora = Date.now();
  const k = clave(req);
  const registro = intentos.get(k);

  if (registro && ahora - registro.desde < VENTANA_MS && registro.cantidad >= MAX_INTENTOS) {
    const minutos = Math.ceil((VENTANA_MS - (ahora - registro.desde)) / 60000);
    return res.status(429).json({ error: `Demasiados intentos fallidos. Espera ${minutos} min e inténtalo de nuevo.` });
  }

  // Al terminar la respuesta: si falló se suma, si entró se borra el contador
  res.on('finish', () => {
    if (res.statusCode === 401) {
      const actual = intentos.get(k);
      if (!actual || Date.now() - actual.desde >= VENTANA_MS) intentos.set(k, { cantidad: 1, desde: Date.now() });
      else actual.cantidad += 1;
    } else if (res.statusCode < 400) {
      intentos.delete(k);
    }
  });
  next();
}

// Limpieza cada hora para que el mapa no crezca sin fin
setInterval(() => {
  const ahora = Date.now();
  for (const [k, r] of intentos) if (ahora - r.desde >= VENTANA_MS) intentos.delete(k);
}, 60 * 60 * 1000).unref();

module.exports = { limitarLogin };
