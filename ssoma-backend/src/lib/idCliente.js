const prisma = require('./prisma');

// Evita reportes duplicados.
// La app manda en cada envío la cabecera "X-Id-Cliente" con un código único del reporte.
// Si la conexión se corta DESPUÉS de que el servidor guardó, la app reintenta con el mismo código
// y aquí se devuelve el reporte ya guardado en vez de crear otro igual.

// Hasta 50 caracteres: con el prefijo "usuarioId:" entra en la columna de 64
const FORMATO = /^[A-Za-z0-9-]{8,50}$/;

// Se guarda como "usuarioId:código": así el código de una persona nunca devuelve el reporte de otra
function leerIdCliente(req) {
  const valor = req.get('X-Id-Cliente');
  return valor && FORMATO.test(valor) ? `${req.usuario.id}:${valor}` : null;
}

// modelo: 'inspeccion' o 'incidente'. Devuelve el reporte existente o null.
async function buscarExistente(modelo, clienteId, opciones = {}) {
  if (!clienteId) return null;
  return prisma[modelo].findUnique({ where: { clienteId }, ...opciones });
}

// Crea el reporte; si dos envíos iguales llegan a la vez y choca el índice único, devuelve el existente
async function crearSinDuplicar(modelo, clienteId, crear, opciones = {}) {
  try {
    return { registro: await crear(), nuevo: true };
  } catch (err) {
    if (clienteId && err.code === 'P2002') {
      const existente = await buscarExistente(modelo, clienteId, opciones);
      if (existente) return { registro: existente, nuevo: false };
    }
    throw err;
  }
}

module.exports = { leerIdCliente, buscarExistente, crearSinDuplicar };
