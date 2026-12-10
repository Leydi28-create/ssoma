const prisma = require('../lib/prisma');

// Historial unificado: inspecciones (zanjas, confinados, EPP, vehicular) + incidentes en una sola lista.
// Devuelve solo lo necesario para pintar la lista; el detalle completo sigue en
// GET /inspecciones/:id y GET /incidentes/:id.

const TIPOS_INSPECCION = ['ZANJA', 'ESPACIO_CONFINADO', 'EPP', 'VEHICULAR'];
const TIPOS = [...TIPOS_INSPECCION, 'INCIDENTE'];
const ESTADOS = ['EN_REVISION', 'APROBADO'];
const ROLES_GESTION = ['ADMIN', 'JEFE_SEGURIDAD'];
const LIMITE_POR_DEFECTO = 50;
const LIMITE_MAXIMO = 200;

const TITULOS = {
  ZANJA: 'Inspección de zanja',
  ESPACIO_CONFINADO: 'Control de espacio confinado',
  EPP: 'Control de EPP',
  VEHICULAR: 'Control vehicular',
  ACCIDENTE: 'Incidente: accidente',
  CASI_ACCIDENTE: 'Incidente: casi accidente',
};

const GRAVEDAD_TEXTO = { LEVE: 'Leve', MODERADO: 'Moderado', SEVERO: 'Severo' };

// Línea corta que resume cada reporte debajo del título
function resumenInspeccion(i) {
  const datos = i.datos || {};
  const persona = i.trabajador?.nombre;
  switch (i.tipo) {
    case 'ZANJA':
      return datos.profundidad != null ? `Profundidad ${datos.profundidad} m` : null;
    case 'ESPACIO_CONFINADO':
      return [datos.lugar, persona].filter(Boolean).join(' · ') || null;
    case 'EPP':
      return persona ? `Trabajador: ${persona}` : null;
    case 'VEHICULAR':
      return persona ? `Vigía: ${persona}` : null;
    default:
      return null;
  }
}

function aReporteInspeccion(i) {
  return {
    id: i.id,
    origen: 'INSPECCION',
    tipo: i.tipo,
    titulo: TITULOS[i.tipo],
    resumen: resumenInspeccion(i),
    estado: i.estado,
    fecha: i.creadoEn,
    obra: i.obra?.nombre ?? null,
    usuario: i.usuario?.nombre ?? null,
    lat: i.lat,
    lng: i.lng,
    evidencias: i._count.evidencias,
  };
}

function aReporteIncidente(x) {
  return {
    id: x.id,
    origen: 'INCIDENTE',
    tipo: 'INCIDENTE',
    titulo: TITULOS[x.tipo],
    resumen: [x.categoria, GRAVEDAD_TEXTO[x.gravedad]].filter(Boolean).join(' · ') || null,
    estado: x.estado,
    fecha: x.fecha,
    obra: x.obra?.nombre ?? null,
    usuario: x.usuario?.nombre ?? null,
    lat: x.lat,
    lng: x.lng,
    evidencias: x._count.evidencias,
  };
}

// GET /reportes?tipo=EPP&estado=APROBADO&limite=50
async function listar(req, res, next) {
  try {
    const { tipo, estado } = req.query;
    if (tipo && !TIPOS.includes(tipo)) return res.status(400).json({ error: `tipo debe ser uno de: ${TIPOS.join(', ')}` });
    if (estado && !ESTADOS.includes(estado)) return res.status(400).json({ error: 'estado debe ser EN_REVISION o APROBADO' });

    const limite = req.query.limite == null ? LIMITE_POR_DEFECTO : Number(req.query.limite);
    if (!Number.isInteger(limite) || limite < 1 || limite > LIMITE_MAXIMO) {
      return res.status(400).json({ error: `limite debe ser un entero entre 1 y ${LIMITE_MAXIMO}` });
    }

    // Supervisores y personal de campo ven solo lo suyo; admin y jefe de seguridad ven todo
    const soloPropios = !ROLES_GESTION.includes(req.usuario.rol);
    const filtroUsuario = soloPropios ? { usuarioId: req.usuario.id } : {};
    const comun = {
      obra: { select: { nombre: true } },
      usuario: { select: { nombre: true } },
      _count: { select: { evidencias: true } },
    };

    // Cada consulta trae hasta "limite" filas; después de mezclar se recorta al mismo límite
    const [inspecciones, incidentes] = await Promise.all([
      tipo === 'INCIDENTE'
        ? []
        : prisma.inspeccion.findMany({
            where: { ...filtroUsuario, tipo, estado },
            orderBy: { creadoEn: 'desc' },
            take: limite,
            select: {
              id: true, tipo: true, estado: true, creadoEn: true, lat: true, lng: true, datos: true,
              trabajador: { select: { nombre: true } },
              ...comun,
            },
          }),
      tipo && tipo !== 'INCIDENTE'
        ? []
        : prisma.incidente.findMany({
            where: { ...filtroUsuario, estado },
            orderBy: { fecha: 'desc' },
            take: limite,
            select: {
              id: true, tipo: true, categoria: true, gravedad: true, estado: true, fecha: true, lat: true, lng: true,
              ...comun,
            },
          }),
    ]);

    const reportes = [...inspecciones.map(aReporteInspeccion), ...incidentes.map(aReporteIncidente)]
      .sort((a, b) => b.fecha - a.fecha)
      .slice(0, limite);

    res.json(reportes);
  } catch (err) {
    next(err);
  }
}

module.exports = { listar, TIPOS };
