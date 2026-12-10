const TIPOS_ZONA = ['RIESGO', 'SEGURA'];
const RADIO_MIN = 5;
const RADIO_MAX = 2000;

const esNumero = (v) => typeof v === 'number' && Number.isFinite(v);

function validarZona(body) {
  const errores = [];
  const { nombre, tipo, descripcion, lat, lng, radio, obraId } = body || {};

  if (typeof nombre !== 'string' || !nombre.trim() || nombre.length > 120) {
    errores.push('nombre es obligatorio (máx. 120 caracteres)');
  }
  if (!TIPOS_ZONA.includes(tipo)) errores.push('tipo debe ser RIESGO o SEGURA');
  if (!esNumero(lat) || lat < -90 || lat > 90) errores.push('lat debe ser un número entre -90 y 90');
  if (!esNumero(lng) || lng < -180 || lng > 180) errores.push('lng debe ser un número entre -180 y 180');
  if (!esNumero(radio) || radio < RADIO_MIN || radio > RADIO_MAX) {
    errores.push(`radio debe estar entre ${RADIO_MIN} y ${RADIO_MAX} metros`);
  }
  if (obraId != null && !(Number.isInteger(obraId) && obraId > 0)) errores.push('obraId inválido');
  if (descripcion != null && (typeof descripcion !== 'string' || descripcion.length > 500)) {
    errores.push('descripcion debe ser texto de hasta 500 caracteres');
  }

  return errores;
}

module.exports = { validarZona, TIPOS_ZONA };
