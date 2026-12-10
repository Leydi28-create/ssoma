const prisma = require('../lib/prisma');
const { leerIdCliente, buscarExistente, crearSinDuplicar } = require('../lib/idCliente');
const { guardarImagenBase64 } = require('../lib/archivos');
const { validarZanja, validarEpp, validarVehicular } = require('../validators/inspeccion.validator');
const { avisarInspeccionNueva, avisarCambioEstado } = require('../lib/notificaciones');

const TIPOS = ['ZANJA', 'ESPACIO_CONFINADO', 'EPP', 'VEHICULAR'];
const ESTADOS = ['EN_REVISION', 'APROBADO'];
// Estos roles ven y gestionan las inspecciones de todos; el resto solo las propias.
const ROLES_GESTION = ['ADMIN', 'JEFE_SEGURIDAD'];

const incluirDetalle = {
  checklist: true,
  medicionGas: true,
  evidencias: true,
  obra: { select: { id: true, nombre: true } },
  usuario: { select: { id: true, nombre: true } },
  trabajador: { select: { id: true, nombre: true, area: true } },
};

async function crearZanja(req, res, next) {
  try {
    const errores = validarZanja(req.body);
    if (errores.length) return res.status(400).json({ error: errores[0], errores });

    // Si este mismo reporte ya llegó antes (reintento tras un corte de conexión), no se duplica
    const clienteId = leerIdCliente(req);
    const previo = await buscarExistente('inspeccion', clienteId, { include: incluirDetalle });
    if (previo) return res.status(200).json(previo);

    const { obraId, profundidad, lat, lng, checklist, firma, foto, observaciones } = req.body;

    const obra = await prisma.obra.findUnique({ where: { id: obraId } });
    if (!obra) return res.status(404).json({ error: 'La obra no existe' });

    // La foto se guarda en disco antes de abrir la transacción.
    const urlFoto = foto ? await guardarImagenBase64(foto, 'zanjas') : null;

    const { registro: inspeccion, nuevo } = await crearSinDuplicar('inspeccion', clienteId, () => prisma.inspeccion.create({
      data: {
        tipo: 'ZANJA',
        lat,
        lng,
        firma,
        observaciones: observaciones?.trim() || null,
        datos: { profundidad },
        usuarioId: req.usuario.id,
        clienteId,
        obraId,
        checklist: { create: checklist.map((c) => ({ item: c.item.trim(), cumple: c.cumple })) },
        evidencias: urlFoto ? { create: [{ url: urlFoto }] } : undefined,
      },
      include: incluirDetalle,
    }), { include: incluirDetalle });

    if (nuevo) await avisarInspeccionNueva(inspeccion, req.usuario.id);
    res.status(nuevo ? 201 : 200).json(inspeccion);
  } catch (err) {
    next(err);
  }
}

async function crearEpp(req, res, next) {
  try {
    const errores = validarEpp(req.body);
    if (errores.length) return res.status(400).json({ error: errores[0], errores });

    // Si este mismo reporte ya llegó antes (reintento tras un corte de conexión), no se duplica
    const clienteId = leerIdCliente(req);
    const previo = await buscarExistente('inspeccion', clienteId, { omit: { firma: true }, include: incluirDetalle });
    if (previo) return res.status(200).json(previo);

    const { trabajadorId, checklist, foto, lat, lng, observaciones } = req.body;

    const trabajador = await prisma.trabajador.findUnique({ where: { id: trabajadorId } });
    if (!trabajador || !trabajador.activo) return res.status(404).json({ error: 'Trabajador no encontrado o inactivo' });

    const urlFoto = await guardarImagenBase64(foto, 'epp');
    // EPP completo se aprueba solo; si falta algún elemento queda para revisión del jefe de seguridad
    const completo = checklist.every((c) => c.cumple);

    const { registro: inspeccion, nuevo } = await crearSinDuplicar('inspeccion', clienteId, () => prisma.inspeccion.create({
      data: {
        tipo: 'EPP',
        estado: completo ? 'APROBADO' : 'EN_REVISION',
        lat: lat ?? null,
        lng: lng ?? null,
        observaciones: observaciones?.trim() || null,
        usuarioId: req.usuario.id,
        clienteId,
        obraId: trabajador.obraId,
        trabajadorId,
        checklist: { create: checklist.map((c) => ({ item: c.item.trim(), cumple: c.cumple })) },
        evidencias: { create: [{ url: urlFoto }] },
      },
      omit: { firma: true },
      include: incluirDetalle,
    }), { omit: { firma: true }, include: incluirDetalle });

    if (nuevo) await avisarInspeccionNueva(inspeccion, req.usuario.id);
    res.status(nuevo ? 201 : 200).json(inspeccion);
  } catch (err) {
    next(err);
  }
}

async function crearVehicular(req, res, next) {
  try {
    const errores = validarVehicular(req.body);
    if (errores.length) return res.status(400).json({ error: errores[0], errores });

    // Si este mismo reporte ya llegó antes (reintento tras un corte de conexión), no se duplica
    const clienteId = leerIdCliente(req);
    const previo = await buscarExistente('inspeccion', clienteId, { omit: { firma: true }, include: incluirDetalle });
    if (previo) return res.status(200).json(previo);

    const { trabajadorId, checklist, fotos, lat, lng, observaciones } = req.body;

    const vigia = await prisma.trabajador.findUnique({ where: { id: trabajadorId } });
    if (!vigia || !vigia.activo) return res.status(404).json({ error: 'Vigía no encontrado o inactivo' });

    const urls = [];
    for (const foto of fotos) urls.push(await guardarImagenBase64(foto, 'vehicular'));
    // Si todos los desvíos están verificados se aprueba solo; si hay alguno pendiente queda en revisión
    const todoVerificado = checklist.every((c) => c.cumple);

    const { registro: inspeccion, nuevo } = await crearSinDuplicar('inspeccion', clienteId, () => prisma.inspeccion.create({
      data: {
        tipo: 'VEHICULAR',
        estado: todoVerificado ? 'APROBADO' : 'EN_REVISION',
        lat: lat ?? null,
        lng: lng ?? null,
        observaciones: observaciones?.trim() || null,
        usuarioId: req.usuario.id,
        clienteId,
        obraId: vigia.obraId,
        trabajadorId,
        checklist: { create: checklist.map((c) => ({ item: c.item.trim(), cumple: c.cumple })) },
        evidencias: { create: urls.map((url) => ({ url })) },
      },
      omit: { firma: true },
      include: incluirDetalle,
    }), { omit: { firma: true }, include: incluirDetalle });

    if (nuevo) await avisarInspeccionNueva(inspeccion, req.usuario.id);
    res.status(nuevo ? 201 : 200).json(inspeccion);
  } catch (err) {
    next(err);
  }
}

// GET /inspecciones?tipo=ZANJA&estado=APROBADO
async function listar(req, res, next) {
  try {
    const { tipo, estado } = req.query;
    if (tipo && !TIPOS.includes(tipo)) return res.status(400).json({ error: 'tipo inválido' });
    if (estado && !ESTADOS.includes(estado)) return res.status(400).json({ error: 'estado inválido' });

    const where = { tipo, estado };
    if (!ROLES_GESTION.includes(req.usuario.rol)) where.usuarioId = req.usuario.id;

    const inspecciones = await prisma.inspeccion.findMany({
      where,
      orderBy: { creadoEn: 'desc' },
      // La firma (base64) se omite en el listado para no inflar la respuesta.
      omit: { firma: true },
      include: { obra: { select: { id: true, nombre: true } }, evidencias: true },
    });
    res.json(inspecciones);
  } catch (err) {
    next(err);
  }
}

async function obtener(req, res, next) {
  try {
    const id = Number(req.params.id);
    if (!Number.isInteger(id)) return res.status(400).json({ error: 'id inválido' });

    const inspeccion = await prisma.inspeccion.findUnique({ where: { id }, include: incluirDetalle });
    const puedeVer =
      inspeccion && (ROLES_GESTION.includes(req.usuario.rol) || inspeccion.usuarioId === req.usuario.id);
    if (!puedeVer) return res.status(404).json({ error: 'Inspección no encontrada' });

    res.json(inspeccion);
  } catch (err) {
    next(err);
  }
}

async function cambiarEstado(req, res, next) {
  try {
    const id = Number(req.params.id);
    const { estado } = req.body;
    if (!Number.isInteger(id)) return res.status(400).json({ error: 'id inválido' });
    if (!ESTADOS.includes(estado)) return res.status(400).json({ error: 'estado debe ser EN_REVISION o APROBADO' });

    const existe = await prisma.inspeccion.findUnique({ where: { id } });
    if (!existe) return res.status(404).json({ error: 'Inspección no encontrada' });

    const inspeccion = await prisma.inspeccion.update({ where: { id }, data: { estado }, omit: { firma: true } });
    await avisarCambioEstado({
      origen: 'INSPECCION', id, tipo: existe.tipo, estadoAnterior: existe.estado, estadoNuevo: estado,
      autorId: existe.usuarioId, actorId: req.usuario.id,
    });
    res.json(inspeccion);
  } catch (err) {
    next(err);
  }
}

module.exports = { crearZanja, crearEpp, crearVehicular, listar, obtener, cambiarEstado, incluirDetalle, ROLES_GESTION };
