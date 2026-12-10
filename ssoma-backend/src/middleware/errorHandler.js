const EN_PRODUCCION = process.env.NODE_ENV === 'production';

function noEncontrado(req, res) {
  res.status(404).json({ error: `Ruta no encontrada: ${req.method} ${req.originalUrl}` });
}

function manejarErrores(err, req, res, next) {
  // Cuerpo más grande que el límite de express.json (fotos demasiado pesadas)
  if (err.type === 'entity.too.large') {
    return res.status(413).json({ error: 'Las fotos pesan demasiado. Envía menos fotos o de menor tamaño.' });
  }
  // JSON mal formado
  if (err.type === 'entity.parse.failed') {
    return res.status(400).json({ error: 'El cuerpo de la petición no es un JSON válido' });
  }

  const status = err.status || 500;
  if (status >= 500) console.error(err);

  // En internet no se muestran detalles internos (consultas, rutas de archivos...) de los errores 500
  const mensaje = status >= 500 && EN_PRODUCCION
    ? 'Error interno del servidor'
    : err.message || 'Error interno del servidor';
  res.status(status).json({ error: mensaje });
}

module.exports = { noEncontrado, manejarErrores };
