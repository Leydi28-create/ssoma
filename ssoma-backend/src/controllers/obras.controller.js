const prisma = require('../lib/prisma');

async function listar(req, res, next) {
  try {
    const obras = await prisma.obra.findMany({ orderBy: { nombre: 'asc' } });
    res.json(obras);
  } catch (err) {
    next(err);
  }
}

module.exports = { listar };
