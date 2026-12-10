const prisma = require('../lib/prisma');

// Endpoints del dashboard web (solo ADMIN y JEFE_SEGURIDAD).
// Las fechas de "mes" y "hoy" se calculan en hora de Perú (UTC-5, sin horario de verano).
const OFFSET_PERU_MS = -5 * 60 * 60 * 1000;
const HORAS_PERSONAL_EN_CAMPO = 12;

const TIPOS_INSPECCION = ['ZANJA', 'ESPACIO_CONFINADO', 'EPP', 'VEHICULAR'];

// Inicio del día / mes en hora de Perú, devuelto como Date (UTC)
function inicioDiaPeru(fecha = new Date()) {
  const local = new Date(fecha.getTime() + OFFSET_PERU_MS);
  return new Date(Date.UTC(local.getUTCFullYear(), local.getUTCMonth(), local.getUTCDate()) - OFFSET_PERU_MS);
}

function inicioMesPeru(anio, mes0) {
  return new Date(Date.UTC(anio, mes0, 1) - OFFSET_PERU_MS);
}

function mesActualPeru() {
  const local = new Date(Date.now() + OFFSET_PERU_MS);
  return { anio: local.getUTCFullYear(), mes0: local.getUTCMonth() };
}

// % de variación; null si el periodo anterior fue 0 (no hay base para comparar)
function variacion(actual, anterior) {
  if (anterior === 0) return null;
  return Math.round(((actual - anterior) / anterior) * 100);
}

async function contarPersonalDistinto(desde, hasta) {
  const filas = await prisma.inspeccion.findMany({
    where: { trabajadorId: { not: null }, creadoEn: { gte: desde, ...(hasta ? { lt: hasta } : {}) } },
    distinct: ['trabajadorId'],
    select: { trabajadorId: true },
  });
  return filas.length;
}

// GET /dashboard/resumen — tarjetas y gráfico de la pantalla de inicio
async function resumen(req, res, next) {
  try {
    const ahora = new Date();
    const { anio, mes0 } = mesActualPeru();
    const inicioMes = inicioMesPeru(anio, mes0);
    const inicioMesAnterior = inicioMesPeru(mes0 === 0 ? anio - 1 : anio, (mes0 + 11) % 12);
    // Para comparar justo: el mes anterior hasta el mismo día/hora transcurrido
    const mismoPuntoMesAnterior = new Date(inicioMesAnterior.getTime() + (ahora - inicioMes));
    const hoy = inicioDiaPeru(ahora);
    const ayer = new Date(hoy.getTime() - 24 * 60 * 60 * 1000);
    const desdeCampo = new Date(ahora.getTime() - HORAS_PERSONAL_EN_CAMPO * 60 * 60 * 1000);

    const [
      personalEnCampo, personalHoy, personalAyer,
      incidentesMes, incidentesMesAnterior,
      inspeccionesMes, inspeccionesMesAnterior,
      zonasRiesgo, zonasSeguras,
      porCategoria, porGravedad, pendientesInspeccion, pendientesIncidente,
    ] = await Promise.all([
      contarPersonalDistinto(desdeCampo),
      contarPersonalDistinto(hoy),
      contarPersonalDistinto(ayer, hoy),
      prisma.incidente.count({ where: { fecha: { gte: inicioMes } } }),
      prisma.incidente.count({ where: { fecha: { gte: inicioMesAnterior, lt: mismoPuntoMesAnterior } } }),
      prisma.inspeccion.count({ where: { creadoEn: { gte: inicioMes } } }),
      prisma.inspeccion.count({ where: { creadoEn: { gte: inicioMesAnterior, lt: mismoPuntoMesAnterior } } }),
      prisma.zonaMapa.count({ where: { activo: true, tipo: 'RIESGO' } }),
      prisma.zonaMapa.count({ where: { activo: true, tipo: 'SEGURA' } }),
      prisma.incidente.groupBy({ by: ['categoria'], where: { fecha: { gte: inicioMes } }, _count: { _all: true } }),
      prisma.incidente.groupBy({ by: ['gravedad'], where: { fecha: { gte: inicioMes } }, _count: { _all: true } }),
      prisma.inspeccion.count({ where: { estado: 'EN_REVISION' } }),
      prisma.incidente.count({ where: { estado: 'EN_REVISION' } }),
    ]);

    res.json({
      mes: `${anio}-${String(mes0 + 1).padStart(2, '0')}`,
      personalEnCampo: { total: personalEnCampo, hoy: personalHoy, diferenciaVsAyer: personalHoy - personalAyer },
      incidentesMes: { total: incidentesMes, variacion: variacion(incidentesMes, incidentesMesAnterior) },
      inspeccionesMes: { total: inspeccionesMes, variacion: variacion(inspeccionesMes, inspeccionesMesAnterior) },
      zonas: { riesgo: zonasRiesgo, seguras: zonasSeguras },
      pendientesRevision: pendientesInspeccion + pendientesIncidente,
      incidentesPorCategoria: porCategoria
        .map((c) => ({ categoria: c.categoria || 'Sin categoría', total: c._count._all }))
        .sort((a, b) => b.total - a.total),
      incidentesPorGravedad: porGravedad.map((g) => ({ gravedad: g.gravedad, total: g._count._all })),
    });
  } catch (err) {
    next(err);
  }
}

// GET /dashboard/mensual?mes=2026-11 — datos del "Reporte mensual" que se imprime como PDF
async function mensual(req, res, next) {
  try {
    let { anio, mes0 } = mesActualPeru();
    if (req.query.mes != null) {
      const m = /^(\d{4})-(\d{2})$/.exec(String(req.query.mes));
      if (!m || Number(m[2]) < 1 || Number(m[2]) > 12) return res.status(400).json({ error: 'mes debe tener el formato AAAA-MM' });
      anio = Number(m[1]);
      mes0 = Number(m[2]) - 1;
    }
    const desde = inicioMesPeru(anio, mes0);
    const hasta = inicioMesPeru(mes0 === 11 ? anio + 1 : anio, (mes0 + 1) % 12);

    const [inspecciones, incidentes, zonasCreadas] = await Promise.all([
      prisma.inspeccion.findMany({
        where: { creadoEn: { gte: desde, lt: hasta } },
        orderBy: { creadoEn: 'asc' },
        select: {
          id: true, tipo: true, estado: true, creadoEn: true, datos: true,
          obra: { select: { nombre: true } },
          usuario: { select: { nombre: true } },
          trabajador: { select: { nombre: true } },
          checklist: { select: { cumple: true } },
        },
      }),
      prisma.incidente.findMany({
        where: { fecha: { gte: desde, lt: hasta } },
        orderBy: { fecha: 'asc' },
        select: {
          id: true, tipo: true, categoria: true, gravedad: true, estado: true, fecha: true, descripcion: true,
          obra: { select: { nombre: true } },
          usuario: { select: { nombre: true } },
        },
      }),
      prisma.zonaMapa.count({ where: { creadoEn: { gte: desde, lt: hasta } } }),
    ]);

    const inspeccionesPorTipo = TIPOS_INSPECCION.map((tipo) => {
      const delTipo = inspecciones.filter((i) => i.tipo === tipo);
      return {
        tipo,
        total: delTipo.length,
        aprobadas: delTipo.filter((i) => i.estado === 'APROBADO').length,
        enRevision: delTipo.filter((i) => i.estado === 'EN_REVISION').length,
        // Ítems de checklist que no se cumplieron en el mes (EPP faltante, desvíos pendientes, etc.)
        itemsNoCumplidos: delTipo.reduce((n, i) => n + i.checklist.filter((c) => !c.cumple).length, 0),
      };
    });

    const contarPor = (lista, campo) =>
      Object.entries(
        lista.reduce((acc, x) => ({ ...acc, [x[campo] || 'Sin dato']: (acc[x[campo] || 'Sin dato'] || 0) + 1 }), {})
      ).map(([clave, total]) => ({ clave, total })).sort((a, b) => b.total - a.total);

    res.json({
      mes: `${anio}-${String(mes0 + 1).padStart(2, '0')}`,
      desde,
      hasta,
      generadoEn: new Date(),
      totales: {
        inspecciones: inspecciones.length,
        incidentes: incidentes.length,
        accidentes: incidentes.filter((i) => i.tipo === 'ACCIDENTE').length,
        casiAccidentes: incidentes.filter((i) => i.tipo === 'CASI_ACCIDENTE').length,
        enRevision:
          inspecciones.filter((i) => i.estado === 'EN_REVISION').length +
          incidentes.filter((i) => i.estado === 'EN_REVISION').length,
        zonasCreadas,
      },
      inspeccionesPorTipo,
      incidentesPorCategoria: contarPor(incidentes, 'categoria'),
      incidentesPorGravedad: contarPor(incidentes, 'gravedad'),
      incidentes: incidentes.map(({ obra, usuario, ...i }) => ({ ...i, obra: obra?.nombre, usuario: usuario?.nombre })),
      inspecciones: inspecciones.map(({ obra, usuario, trabajador, checklist, ...i }) => ({
        ...i,
        obra: obra?.nombre,
        usuario: usuario?.nombre,
        trabajador: trabajador?.nombre ?? null,
        itemsNoCumplidos: checklist.filter((c) => !c.cumple).length,
      })),
    });
  } catch (err) {
    next(err);
  }
}

module.exports = { resumen, mensual };
