const prisma = require('../lib/prisma');
const { incluirDetalle, ROLES_GESTION } = require('./inspecciones.controller');
const { validarIngresoConfinado, evaluarAtmosfera } = require('../validators/inspeccion.validator');
const { avisarInspeccionNueva } = require('../lib/notificaciones');

const sinFirma = { firma: true };

// Un ingreso sigue "activo" mientras su medición no tenga hora de salida
const activo = { tipo: 'ESPACIO_CONFINADO', medicionGas: { is: { horaSalida: null } } };

async function registrarIngreso(req, res, next) {
  try {
    const errores = validarIngresoConfinado(req.body);
    if (errores.length) return res.status(400).json({ error: errores[0], errores });

    const { trabajadorId, h2s, o2, lel, lugar, lat, lng } = req.body;

    const trabajador = await prisma.trabajador.findUnique({ where: { id: trabajadorId } });
    if (!trabajador || !trabajador.activo) return res.status(404).json({ error: 'Trabajador no encontrado o inactivo' });

    const motivos = evaluarAtmosfera({ h2s, o2, lel });
    if (motivos.length) {
      return res.status(422).json({ error: `Atmósfera no apta para ingreso: ${motivos.join('; ')}`, motivos });
    }

    const dentro = await prisma.inspeccion.findFirst({ where: { ...activo, trabajadorId } });
    if (dentro) {
      return res.status(409).json({ error: `${trabajador.nombre} ya tiene un ingreso activo sin salida registrada` });
    }

    const inspeccion = await prisma.inspeccion.create({
      data: {
        tipo: 'ESPACIO_CONFINADO',
        lat: lat ?? null,
        lng: lng ?? null,
        datos: { lugar: lugar.trim() },
        usuarioId: req.usuario.id,
        obraId: trabajador.obraId,
        trabajadorId,
        medicionGas: { create: { h2s, o2, lel, horaIngreso: new Date() } },
      },
      omit: sinFirma,
      include: incluirDetalle,
    });

    await avisarInspeccionNueva(inspeccion, req.usuario.id);
    res.status(201).json(inspeccion);
  } catch (err) {
    next(err);
  }
}

// Ingresos sin salida: la app los usa para retomar el cronómetro
async function listarActivos(req, res, next) {
  try {
    const where = { ...activo };
    if (!ROLES_GESTION.includes(req.usuario.rol)) where.usuarioId = req.usuario.id;

    const inspecciones = await prisma.inspeccion.findMany({
      where,
      orderBy: { creadoEn: 'asc' },
      omit: sinFirma,
      include: incluirDetalle,
    });
    res.json(inspecciones);
  } catch (err) {
    next(err);
  }
}

async function registrarSalida(req, res, next) {
  try {
    const id = Number(req.params.id);
    if (!Number.isInteger(id)) return res.status(400).json({ error: 'id inválido' });

    const inspeccion = await prisma.inspeccion.findUnique({ where: { id }, include: { medicionGas: true } });
    const puedeVer =
      inspeccion?.tipo === 'ESPACIO_CONFINADO' &&
      (ROLES_GESTION.includes(req.usuario.rol) || inspeccion.usuarioId === req.usuario.id);
    if (!puedeVer || !inspeccion.medicionGas) return res.status(404).json({ error: 'Ingreso no encontrado' });
    if (inspeccion.medicionGas.horaSalida) return res.status(409).json({ error: 'La salida ya fue registrada' });

    await prisma.medicionGas.update({ where: { inspeccionId: id }, data: { horaSalida: new Date() } });

    const actualizada = await prisma.inspeccion.findUnique({ where: { id }, omit: sinFirma, include: incluirDetalle });
    res.json(actualizada);
  } catch (err) {
    next(err);
  }
}

module.exports = { registrarIngreso, listarActivos, registrarSalida };
