const prisma = require('./prisma');

// Crea los avisos de la campanita.
// Si falla, solo se registra en consola: un aviso perdido no debe impedir que se guarde el reporte.

const ROLES_GESTION = ['ADMIN', 'JEFE_SEGURIDAD'];

const NOMBRE_TIPO = {
  ZANJA: 'Inspección de zanja',
  ESPACIO_CONFINADO: 'Ingreso a espacio confinado',
  EPP: 'Control de EPP',
  VEHICULAR: 'Control vehicular',
  ACCIDENTE: 'Accidente',
  CASI_ACCIDENTE: 'Casi accidente',
};

async function crearPara(usuarioIds, { titulo, mensaje, origen = null, refId = null }) {
  const ids = [...new Set(usuarioIds)];
  if (!ids.length) return;
  await prisma.notificacion.createMany({
    data: ids.map((usuarioId) => ({ usuarioId, titulo, mensaje, origen, refId })),
  });
}

// Aviso para admin y jefes de seguridad activos, menos quien hizo la acción
async function notificarGestores(autorId, aviso) {
  try {
    const gestores = await prisma.usuario.findMany({
      where: { rol: { in: ROLES_GESTION }, activo: true, id: { not: autorId } },
      select: { id: true },
    });
    await crearPara(gestores.map((g) => g.id), aviso);
  } catch (err) {
    console.error('No se pudo crear la notificación:', err.message);
  }
}

async function notificarUsuario(usuarioId, aviso) {
  try {
    await crearPara([usuarioId], aviso);
  } catch (err) {
    console.error('No se pudo crear la notificación:', err.message);
  }
}

// --- Avisos concretos que usan los controladores ---

// Nueva inspección: solo avisa a los gestores si quedó pendiente de revisión
async function avisarInspeccionNueva(inspeccion, autorId) {
  if (inspeccion.estado !== 'EN_REVISION') return;
  const autor = inspeccion.usuario?.nombre ?? 'Un usuario';
  const obra = inspeccion.obra?.nombre ? ` en ${inspeccion.obra.nombre}` : '';
  await notificarGestores(autorId, {
    titulo: `${NOMBRE_TIPO[inspeccion.tipo]} por revisar`,
    mensaje: `${autor} registró un reporte${obra}.`,
    origen: 'INSPECCION',
    refId: inspeccion.id,
  });
}

async function avisarIncidenteNuevo(incidente, autorId) {
  const autor = incidente.usuario?.nombre ?? 'Un usuario';
  const obra = incidente.obra?.nombre ? ` en ${incidente.obra.nombre}` : '';
  const gravedad = { LEVE: 'leve', MODERADO: 'moderado', SEVERO: 'SEVERO' }[incidente.gravedad];
  await notificarGestores(autorId, {
    titulo: `${incidente.gravedad === 'SEVERO' ? '⚠ ' : ''}Nuevo ${NOMBRE_TIPO[incidente.tipo].toLowerCase()} (${gravedad})`,
    mensaje: `${autor} reportó: ${incidente.categoria ?? 'incidente'}${obra}.`,
    origen: 'INCIDENTE',
    refId: incidente.id,
  });
}

// Aprobado o devuelto: avisa al autor del reporte (si no fue él mismo quien lo cambió)
async function avisarCambioEstado({ origen, id, tipo, estadoAnterior, estadoNuevo, autorId, actorId }) {
  if (estadoAnterior === estadoNuevo || autorId === actorId) return;
  // Solo la primera letra en minúscula: "control de EPP", no "control de epp"
  const base = NOMBRE_TIPO[tipo] ?? 'Reporte';
  const nombre = base[0].toLowerCase() + base.slice(1);
  const aprobado = estadoNuevo === 'APROBADO';
  await notificarUsuario(autorId, {
    titulo: aprobado ? 'Reporte aprobado ✓' : 'Reporte devuelto a revisión',
    mensaje: aprobado
      ? `Tu ${nombre} #${id} fue aprobado.`
      : `Tu ${nombre} #${id} fue devuelto. Revisa las observaciones.`,
    origen,
    refId: id,
  });
}

module.exports = { avisarInspeccionNueva, avisarIncidenteNuevo, avisarCambioEstado };
