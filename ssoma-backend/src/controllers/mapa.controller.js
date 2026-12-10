const prisma = require('../lib/prisma');
const { validarZona } = require('../validators/zona.validator');

// "Personal en campo" = trabajadores con alguna inspección con GPS en las últimas N horas
const HORAS_PERSONAL_EN_CAMPO = 12;
const MAX_INCIDENTES = 200;

// Si no se indica obraId se usa la primera obra (hoy solo existe "Obra Principal")
async function resolverObra(obraIdTexto) {
  if (obraIdTexto != null) {
    const id = Number(obraIdTexto);
    if (!Number.isInteger(id) || id < 1) return { error: 'obraId inválido' };
    const obra = await prisma.obra.findUnique({ where: { id } });
    return obra ? { obra } : { error: 'La obra no existe', status: 404 };
  }
  const obra = await prisma.obra.findFirst({ orderBy: { id: 'asc' } });
  return obra ? { obra } : { error: 'No hay obras registradas', status: 404 };
}

// GET /mapa?obraId=1 — todo lo que se dibuja en el mapa de una obra.
// Es información de seguridad del sitio, por eso todos los roles ven todos los puntos.
async function obtener(req, res, next) {
  try {
    const { obra, error, status } = await resolverObra(req.query.obraId);
    if (error) return res.status(status || 400).json({ error });

    const desde = new Date(Date.now() - HORAS_PERSONAL_EN_CAMPO * 60 * 60 * 1000);

    const [inspeccionesRecientes, incidentes, zonas] = await Promise.all([
      prisma.inspeccion.findMany({
        where: {
          obraId: obra.id,
          trabajadorId: { not: null },
          lat: { not: null },
          lng: { not: null },
          creadoEn: { gte: desde },
        },
        orderBy: { creadoEn: 'desc' },
        select: {
          tipo: true, lat: true, lng: true, creadoEn: true,
          trabajador: { select: { id: true, nombre: true, area: true } },
          medicionGas: { select: { horaSalida: true } },
        },
      }),
      prisma.incidente.findMany({
        where: { obraId: obra.id, lat: { not: null }, lng: { not: null } },
        orderBy: { fecha: 'desc' },
        take: MAX_INCIDENTES,
        select: { id: true, tipo: true, categoria: true, gravedad: true, estado: true, fecha: true, lat: true, lng: true },
      }),
      prisma.zonaMapa.findMany({
        where: { obraId: obra.id, activo: true },
        orderBy: { creadoEn: 'desc' },
        select: { id: true, nombre: true, tipo: true, descripcion: true, lat: true, lng: true, radio: true },
      }),
    ]);

    // Última posición conocida de cada trabajador (la lista ya viene de la más reciente a la más antigua)
    const porTrabajador = new Map();
    for (const i of inspeccionesRecientes) {
      if (porTrabajador.has(i.trabajador.id)) continue;
      porTrabajador.set(i.trabajador.id, {
        trabajadorId: i.trabajador.id,
        nombre: i.trabajador.nombre,
        area: i.trabajador.area,
        lat: i.lat,
        lng: i.lng,
        ultimaVez: i.creadoEn,
        actividad: i.tipo,
        // Sigue dentro de un espacio confinado si aún no registró salida
        dentroConfinado: i.tipo === 'ESPACIO_CONFINADO' && i.medicionGas != null && i.medicionGas.horaSalida == null,
      });
    }

    res.json({
      obra: { id: obra.id, nombre: obra.nombre, ubicacion: obra.ubicacion, lat: obra.lat, lng: obra.lng },
      personal: [...porTrabajador.values()],
      incidentes,
      zonas,
    });
  } catch (err) {
    next(err);
  }
}

// POST /mapa/zonas — solo admin y jefe de seguridad
async function crearZona(req, res, next) {
  try {
    const errores = validarZona(req.body);
    if (errores.length) return res.status(400).json({ error: errores[0], errores });

    const { nombre, tipo, descripcion, lat, lng, radio } = req.body;
    const { obra, error, status } = await resolverObra(req.body.obraId);
    if (error) return res.status(status || 400).json({ error });

    const zona = await prisma.zonaMapa.create({
      data: {
        nombre: nombre.trim(),
        tipo,
        descripcion: descripcion?.trim() || null,
        lat,
        lng,
        radio,
        obraId: obra.id,
        usuarioId: req.usuario.id,
      },
      select: { id: true, nombre: true, tipo: true, descripcion: true, lat: true, lng: true, radio: true },
    });
    res.status(201).json(zona);
  } catch (err) {
    next(err);
  }
}

// DELETE /mapa/zonas/:id — no se borra la fila, se desactiva (queda el historial)
async function eliminarZona(req, res, next) {
  try {
    const id = Number(req.params.id);
    if (!Number.isInteger(id)) return res.status(400).json({ error: 'id inválido' });

    const zona = await prisma.zonaMapa.findUnique({ where: { id } });
    if (!zona || !zona.activo) return res.status(404).json({ error: 'Zona no encontrada' });

    await prisma.zonaMapa.update({ where: { id }, data: { activo: false } });
    res.status(204).end();
  } catch (err) {
    next(err);
  }
}

module.exports = { obtener, crearZona, eliminarZona };
