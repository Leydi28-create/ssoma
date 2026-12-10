const prisma = require('../lib/prisma');

const incluirObra = { obra: { select: { id: true, nombre: true } } };
const ROLES_GESTION = ['ADMIN', 'JEFE_SEGURIDAD'];

// GET /trabajadores?obraId=1&incluirInactivos=1 (lo segundo solo para admin/jefe, lo usa el dashboard)
async function listar(req, res, next) {
  try {
    const obraId = req.query.obraId ? Number(req.query.obraId) : undefined;
    if (obraId !== undefined && !Number.isInteger(obraId)) return res.status(400).json({ error: 'obraId inválido' });
    const incluirInactivos = req.query.incluirInactivos === '1' && ROLES_GESTION.includes(req.usuario.rol);

    const trabajadores = await prisma.trabajador.findMany({
      where: { obraId, activo: incluirInactivos ? undefined : true },
      orderBy: { nombre: 'asc' },
      include: incluirObra,
    });
    res.json(trabajadores);
  } catch (err) {
    next(err);
  }
}

// GET /trabajadores/qr/:codigo — lo que devuelve el escáner de la app
async function buscarPorQr(req, res, next) {
  try {
    const codigo = String(req.params.codigo || '').trim();
    if (!codigo || codigo.length > 100) return res.status(400).json({ error: 'Código QR inválido' });

    const trabajador = await prisma.trabajador.findUnique({ where: { codigoQr: codigo }, include: incluirObra });
    if (!trabajador) return res.status(404).json({ error: 'No existe un trabajador con ese código QR' });
    if (!trabajador.activo) return res.status(403).json({ error: 'El trabajador está inactivo' });

    res.json(trabajador);
  } catch (err) {
    next(err);
  }
}

function validarTrabajador({ nombre, area, obraId, activo }, parcial) {
  const errores = [];
  if (!parcial || nombre !== undefined) {
    if (typeof nombre !== 'string' || !nombre.trim() || nombre.length > 120) errores.push('nombre es obligatorio (máx. 120 caracteres)');
  }
  if (area != null && (typeof area !== 'string' || area.length > 100)) errores.push('area debe ser texto de hasta 100 caracteres');
  if (!parcial || obraId !== undefined) {
    if (!Number.isInteger(obraId) || obraId < 1) errores.push('obraId es obligatorio');
  }
  if (activo !== undefined && typeof activo !== 'boolean') errores.push('activo debe ser true o false');
  return errores;
}

// Siguiente código libre: TRB-0004, TRB-0005... (es lo que va impreso en el QR del fotocheck)
async function siguienteCodigoQr() {
  const existentes = await prisma.trabajador.findMany({
    where: { codigoQr: { startsWith: 'TRB-' } },
    select: { codigoQr: true },
  });
  const max = existentes.reduce((m, t) => Math.max(m, Number(t.codigoQr.slice(4)) || 0), 0);
  return `TRB-${String(max + 1).padStart(4, '0')}`;
}

// POST /trabajadores — admin y jefe de seguridad
async function crear(req, res, next) {
  try {
    const errores = validarTrabajador(req.body || {}, false);
    if (errores.length) return res.status(400).json({ error: errores[0], errores });

    const { nombre, area, obraId } = req.body;
    const obra = await prisma.obra.findUnique({ where: { id: obraId } });
    if (!obra) return res.status(404).json({ error: 'La obra no existe' });

    const trabajador = await prisma.trabajador.create({
      data: { nombre: nombre.trim(), area: area?.trim() || null, obraId, codigoQr: await siguienteCodigoQr() },
      include: incluirObra,
    });
    res.status(201).json(trabajador);
  } catch (err) {
    next(err);
  }
}

// PATCH /trabajadores/:id { nombre?, area?, obraId?, activo? } — admin y jefe de seguridad
async function actualizar(req, res, next) {
  try {
    const id = Number(req.params.id);
    if (!Number.isInteger(id)) return res.status(400).json({ error: 'id inválido' });

    const errores = validarTrabajador(req.body || {}, true);
    if (errores.length) return res.status(400).json({ error: errores[0], errores });

    const existe = await prisma.trabajador.findUnique({ where: { id } });
    if (!existe) return res.status(404).json({ error: 'Trabajador no encontrado' });

    const { nombre, area, obraId, activo } = req.body;
    if (obraId !== undefined && !(await prisma.obra.findUnique({ where: { id: obraId } }))) {
      return res.status(404).json({ error: 'La obra no existe' });
    }

    const trabajador = await prisma.trabajador.update({
      where: { id },
      data: {
        nombre: nombre?.trim(),
        area: area === undefined ? undefined : area?.trim() || null,
        obraId,
        activo,
      },
      include: incluirObra,
    });
    res.json(trabajador);
  } catch (err) {
    next(err);
  }
}

module.exports = { listar, buscarPorQr, crear, actualizar };
