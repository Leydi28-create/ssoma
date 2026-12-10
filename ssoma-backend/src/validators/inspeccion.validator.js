const { parsearImagenBase64 } = require('../lib/archivos');

const MAX_BYTES_IMAGEN = 5 * 1024 * 1024;

const esNumero = (v) => typeof v === 'number' && Number.isFinite(v);
const esEnteroPositivo = (v) => Number.isInteger(v) && v > 0;

function validarUbicacion({ lat, lng }, errores) {
  if (!esNumero(lat) || lat < -90 || lat > 90) errores.push('lat debe ser un número entre -90 y 90');
  if (!esNumero(lng) || lng < -180 || lng > 180) errores.push('lng debe ser un número entre -180 y 180');
}

function validarChecklist(checklist, errores) {
  if (!Array.isArray(checklist) || checklist.length === 0) {
    errores.push('checklist debe ser una lista con al menos un ítem');
    return;
  }
  checklist.forEach((c, i) => {
    if (!c || typeof c.item !== 'string' || !c.item.trim() || c.item.length > 150) {
      errores.push(`checklist[${i}].item es obligatorio (máx. 150 caracteres)`);
    }
    if (typeof c?.cumple !== 'boolean') {
      errores.push(`checklist[${i}].cumple debe ser true o false`);
    }
  });
}

function validarImagen(valor, campo, errores) {
  const imagen = parsearImagenBase64(valor);
  if (!imagen) errores.push(`${campo} debe ser una imagen base64 (jpeg, png o webp)`);
  else if (imagen.buffer.length > MAX_BYTES_IMAGEN) errores.push(`${campo} supera los 5 MB`);
}

// Devuelve la lista de errores; vacía si el cuerpo es válido.
function validarZanja(body) {
  const errores = [];
  const { obraId, profundidad, checklist, firma, foto, observaciones } = body || {};

  if (!esEnteroPositivo(obraId)) errores.push('obraId es obligatorio');
  if (!esNumero(profundidad) || profundidad <= 0 || profundidad > 30) {
    errores.push('profundidad debe ser un número mayor a 0 y hasta 30 metros');
  }
  validarUbicacion(body || {}, errores);
  validarChecklist(checklist, errores);

  if (!firma) errores.push('La firma del supervisor es obligatoria');
  else validarImagen(firma, 'firma', errores);

  if (foto != null) validarImagen(foto, 'foto', errores);

  if (observaciones != null && (typeof observaciones !== 'string' || observaciones.length > 2000)) {
    errores.push('observaciones debe ser texto de hasta 2000 caracteres');
  }

  return errores;
}

function validarEpp(body) {
  const errores = [];
  const { trabajadorId, checklist, foto, lat, lng, observaciones } = body || {};

  if (!esEnteroPositivo(trabajadorId)) errores.push('trabajadorId es obligatorio');
  validarChecklist(checklist, errores);

  if (!foto) errores.push('La foto de evidencia es obligatoria');
  else validarImagen(foto, 'foto', errores);

  if (lat != null || lng != null) validarUbicacion({ lat, lng }, errores);
  if (observaciones != null && (typeof observaciones !== 'string' || observaciones.length > 2000)) {
    errores.push('observaciones debe ser texto de hasta 2000 caracteres');
  }

  return errores;
}

const MAX_FOTOS_VEHICULAR = 5;

// Control vehicular: el vigía se identifica por QR (trabajadorId), los desvíos
// van como checklist (cumple = verificado) y las fotos de señalización son evidencias.
function validarVehicular(body) {
  const errores = [];
  const { trabajadorId, checklist, fotos, lat, lng, observaciones } = body || {};

  if (!esEnteroPositivo(trabajadorId)) errores.push('trabajadorId (vigía) es obligatorio');
  validarChecklist(checklist, errores);

  if (!Array.isArray(fotos) || fotos.length === 0 || fotos.length > MAX_FOTOS_VEHICULAR) {
    errores.push(`fotos debe tener entre 1 y ${MAX_FOTOS_VEHICULAR} imágenes de la señalización`);
  } else {
    fotos.forEach((f, i) => validarImagen(f, `fotos[${i}]`, errores));
  }

  if (lat != null || lng != null) validarUbicacion({ lat, lng }, errores);
  if (observaciones != null && (typeof observaciones !== 'string' || observaciones.length > 2000)) {
    errores.push('observaciones debe ser texto de hasta 2000 caracteres');
  }

  return errores;
}

// Límites de atmósfera segura para autorizar el ingreso (referencia OSHA 1910.146).
// Ajustar aquí si la empresa usa valores más estrictos.
const LIMITES_GAS = {
  o2: { min: 19.5, max: 23.5 },
  h2s: { max: 10 },
  lel: { max: 10 },
};

function validarIngresoConfinado(body) {
  const errores = [];
  const { trabajadorId, h2s, o2, lel, lugar, lat, lng } = body || {};

  if (!esEnteroPositivo(trabajadorId)) errores.push('trabajadorId es obligatorio');
  if (!esNumero(h2s) || h2s < 0 || h2s > 500) errores.push('h2s debe ser un número entre 0 y 500 ppm');
  if (!esNumero(o2) || o2 < 0 || o2 > 100) errores.push('o2 debe ser un número entre 0 y 100 %');
  if (!esNumero(lel) || lel < 0 || lel > 100) errores.push('lel debe ser un número entre 0 y 100 %');
  if (typeof lugar !== 'string' || !lugar.trim() || lugar.length > 150) {
    errores.push('lugar es obligatorio (máx. 150 caracteres)');
  }
  // El GPS es opcional aquí: en espacios cerrados muchas veces no hay señal
  if (lat != null || lng != null) validarUbicacion({ lat, lng }, errores);

  return errores;
}

// Devuelve los motivos por los que la atmósfera NO es apta; vacío si es segura.
function evaluarAtmosfera({ h2s, o2, lel }) {
  const motivos = [];
  if (o2 < LIMITES_GAS.o2.min) motivos.push(`O2 bajo (${o2} %, mínimo ${LIMITES_GAS.o2.min} %)`);
  if (o2 > LIMITES_GAS.o2.max) motivos.push(`O2 alto (${o2} %, máximo ${LIMITES_GAS.o2.max} %)`);
  if (h2s >= LIMITES_GAS.h2s.max) motivos.push(`H2S alto (${h2s} ppm, debe ser menor a ${LIMITES_GAS.h2s.max})`);
  if (lel >= LIMITES_GAS.lel.max) motivos.push(`Explosividad alta (${lel} % LEL, debe ser menor a ${LIMITES_GAS.lel.max})`);
  return motivos;
}

module.exports = { validarZanja, validarEpp, validarVehicular, MAX_FOTOS_VEHICULAR, validarIngresoConfinado, evaluarAtmosfera, LIMITES_GAS };
