const jwt = require('jsonwebtoken');
const prisma = require('../lib/prisma');

async function verificarToken(req, res, next) {
  const header = req.headers.authorization || '';
  const [tipo, token] = header.split(' ');

  if (tipo !== 'Bearer' || !token) {
    return res.status(401).json({ error: 'Token requerido' });
  }

  let payload;
  try {
    payload = jwt.verify(token, process.env.JWT_SECRET);
  } catch (err) {
    return res.status(401).json({ error: 'Token inválido o expirado' });
  }

  try {
    // Se consulta al usuario en cada petición: si un admin lo desactivó o le cambió el rol,
    // se aplica de inmediato y no recién cuando vence el token (8 h)
    const usuario = await prisma.usuario.findUnique({
      where: { id: payload.id },
      select: { id: true, rol: true, activo: true },
    });
    if (!usuario || !usuario.activo) {
      return res.status(401).json({ error: 'Tu usuario fue desactivado. Comunícate con el administrador.' });
    }
    req.usuario = { id: usuario.id, rol: usuario.rol };
    next();
  } catch (err) {
    next(err);
  }
}

function permitirRoles(...roles) {
  return (req, res, next) => {
    if (!req.usuario || !roles.includes(req.usuario.rol)) {
      return res.status(403).json({ error: 'No tienes permisos para esta acción' });
    }
    next();
  };
}

module.exports = { verificarToken, permitirRoles };
