const prisma = require('../lib/prisma');

const LIMITE = 50;

// GET /notificaciones — las últimas del usuario y cuántas faltan leer
async function listar(req, res, next) {
  try {
    const usuarioId = req.usuario.id;
    const [notificaciones, noLeidas] = await Promise.all([
      prisma.notificacion.findMany({
        where: { usuarioId },
        orderBy: { creadoEn: 'desc' },
        take: LIMITE,
        omit: { usuarioId: true },
      }),
      prisma.notificacion.count({ where: { usuarioId, leida: false } }),
    ]);
    res.json({ noLeidas, notificaciones });
  } catch (err) {
    next(err);
  }
}

// GET /notificaciones/no-leidas — solo el número para la burbuja roja de la campanita
async function contarNoLeidas(req, res, next) {
  try {
    const noLeidas = await prisma.notificacion.count({ where: { usuarioId: req.usuario.id, leida: false } });
    res.json({ noLeidas });
  } catch (err) {
    next(err);
  }
}

// PATCH /notificaciones/:id/leida
async function marcarLeida(req, res, next) {
  try {
    const id = Number(req.params.id);
    if (!Number.isInteger(id)) return res.status(400).json({ error: 'id inválido' });

    // updateMany con usuarioId evita marcar avisos de otra persona
    const { count } = await prisma.notificacion.updateMany({
      where: { id, usuarioId: req.usuario.id },
      data: { leida: true },
    });
    if (!count) return res.status(404).json({ error: 'Notificación no encontrada' });

    const noLeidas = await prisma.notificacion.count({ where: { usuarioId: req.usuario.id, leida: false } });
    res.json({ noLeidas });
  } catch (err) {
    next(err);
  }
}

// PATCH /notificaciones/leer-todas
async function marcarTodas(req, res, next) {
  try {
    await prisma.notificacion.updateMany({
      where: { usuarioId: req.usuario.id, leida: false },
      data: { leida: true },
    });
    res.json({ noLeidas: 0 });
  } catch (err) {
    next(err);
  }
}

module.exports = { listar, contarNoLeidas, marcarLeida, marcarTodas };
