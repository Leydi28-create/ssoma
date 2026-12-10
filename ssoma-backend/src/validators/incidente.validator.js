const { parsearImagenBase64 } = require('../lib/archivos');

const TIPOS = ['ACCIDENTE', 'CASI_ACCIDENTE'];
const GRAVEDADES = ['LEVE', 'MODERADO', 'SEVERO'];
const CATEGORIAS = [
  'Caída de personal',
  'Caída de objetos',
  'Golpe o corte',
  'Choque o atropello',
  'Atrapamiento',
  'Contacto eléctrico',
  'Exposición a sustancias',
  'Otro',
];
const MAX_FOTOS = 5;
const MAX_BYTES_IMAGEN = 5 * 1024 * 1024;
// Margen por diferencias de reloj entre el celular y el servidor
const TOLERANCIA_FUTURO_MS = 5 * 60 * 1000;

const esNumero = (v) => typeof v === 'number' && Number.isFinite(v);
const esEnteroPositivo = (v) => Number.isInteger(v) && v > 0;

function validarIncidente(body) {
  const errores = [];
  const { obraId, tipo, categoria, gravedad, descripcion, fecha, lat, lng, fotos } = body || {};

  if (!esEnteroPositivo(obraId)) errores.push('obraId es obligatorio');
  if (!TIPOS.includes(tipo)) errores.push('tipo debe ser ACCIDENTE o CASI_ACCIDENTE');
  if (!CATEGORIAS.includes(categoria)) errores.push(`categoria debe ser una de: ${CATEGORIAS.join(', ')}`);
  if (!GRAVEDADES.includes(gravedad)) errores.push('gravedad debe ser LEVE, MODERADO o SEVERO');

  if (typeof descripcion !== 'string' || descripcion.trim().length < 10 || descripcion.length > 2000) {
    errores.push('La descripción debe tener entre 10 y 2000 caracteres');
  }

  const instante = typeof fecha === 'string' ? Date.parse(fecha) : NaN;
  if (Number.isNaN(instante)) errores.push('fecha debe ser una fecha ISO válida');
  else if (instante > Date.now() + TOLERANCIA_FUTURO_MS) errores.push('La fecha del incidente no puede ser futura');

  if (lat != null || lng != null) {
    if (!esNumero(lat) || lat < -90 || lat > 90) errores.push('lat debe ser un número entre -90 y 90');
    if (!esNumero(lng) || lng < -180 || lng > 180) errores.push('lng debe ser un número entre -180 y 180');
  }

  if (fotos != null) {
    if (!Array.isArray(fotos) || fotos.length > MAX_FOTOS) {
      errores.push(`fotos debe ser una lista de hasta ${MAX_FOTOS} imágenes`);
    } else {
      fotos.forEach((f, i) => {
        const imagen = parsearImagenBase64(f);
        if (!imagen) errores.push(`fotos[${i}] debe ser una imagen base64 (jpeg, png o webp)`);
        else if (imagen.buffer.length > MAX_BYTES_IMAGEN) errores.push(`fotos[${i}] supera los 5 MB`);
      });
    }
  }

  return errores;
}

module.exports = { validarIncidente, TIPOS, GRAVEDADES, CATEGORIAS };
