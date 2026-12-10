const fs = require('fs/promises');
const path = require('path');
const crypto = require('crypto');

// En Railway se usa un disco persistente (variable UPLOADS_DIR); en la laptop, la carpeta uploads/
const CARPETA_UPLOADS = process.env.UPLOADS_DIR || path.join(__dirname, '..', '..', 'uploads');

const EXTENSIONES = { 'image/jpeg': 'jpg', 'image/png': 'png', 'image/webp': 'webp' };

// Acepta "data:image/jpeg;base64,AAAA..." o solo el base64 (se asume JPEG).
function parsearImagenBase64(valor) {
  if (typeof valor !== 'string' || valor.length === 0) return null;

  const match = valor.match(/^data:(image\/[a-z]+);base64,(.+)$/s);
  const mime = match ? match[1] : 'image/jpeg';
  const datos = match ? match[2] : valor;

  if (!EXTENSIONES[mime] || !/^[A-Za-z0-9+/=\s]+$/.test(datos)) return null;
  return { mime, buffer: Buffer.from(datos, 'base64') };
}

// Guarda la imagen en /uploads/<subcarpeta> y devuelve la URL pública relativa.
async function guardarImagenBase64(valor, subcarpeta) {
  const imagen = parsearImagenBase64(valor);
  if (!imagen) throw Object.assign(new Error('Imagen inválida'), { status: 400 });

  const carpeta = path.join(CARPETA_UPLOADS, subcarpeta);
  await fs.mkdir(carpeta, { recursive: true });

  const nombre = `${Date.now()}-${crypto.randomBytes(6).toString('hex')}.${EXTENSIONES[imagen.mime]}`;
  await fs.writeFile(path.join(carpeta, nombre), imagen.buffer);

  return `/uploads/${subcarpeta}/${nombre}`;
}

module.exports = { CARPETA_UPLOADS, parsearImagenBase64, guardarImagenBase64 };
