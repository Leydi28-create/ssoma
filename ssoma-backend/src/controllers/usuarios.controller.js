const prisma = require('../lib/prisma');

const ROLES = ['ADMIN', 'JEFE_SEGURIDAD', 'SUPERVISOR', 'CAMPO'];
const campos = { id: true, nombre: true, email: true, rol: true, activo: true, creadoEn: true };

// GET /usuarios — solo ADMIN
async function listar(req, res, next) {
  try {
    const usuarios = await prisma.usuario.findMany({ orderBy: [{ activo: 'desc' }, { nombre: 'asc' }], select: campos });
    res.json(usuarios);
  } catch (err) {
    next(err);
  }
}

// PATCH /usuarios/:id  { rol?, activo? } — solo ADMIN
async function actualizar(req, res, next) {
  try {
    const id = Number(req.params.id);
    if (!Number.isInteger(id)) return res.status(400).json({ error: 'id inválido' });

    const { rol, activo } = req.body || {};
    if (rol === undefined && activo === undefined) return res.status(400).json({ error: 'Envía rol o activo' });
    if (rol !== undefined && !ROLES.includes(rol)) return res.status(400).json({ error: `rol debe ser uno de: ${ROLES.join(', ')}` });
    if (activo !== undefined && typeof activo !== 'boolean') return res.status(400).json({ error: 'activo debe ser true o false' });

    // Evita que el admin se quite a sí mismo el acceso y deje el sistema sin administrador
    if (id === req.usuario.id && ((rol && rol !== 'ADMIN') || activo === false)) {
      return res.status(400).json({ error: 'No puedes quitarte tu propio rol de administrador ni desactivarte' });
    }

    const existe = await prisma.usuario.findUnique({ where: { id } });
    if (!existe) return res.status(404).json({ error: 'Usuario no encontrado' });

    const usuario = await prisma.usuario.update({ where: { id }, data: { rol, activo }, select: campos });
    res.json(usuario);
  } catch (err) {
    next(err);
  }
}

module.exports = { listar, actualizar, ROLES };
