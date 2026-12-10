const bcrypt = require('bcryptjs');
const jwt = require('jsonwebtoken');
const prisma = require('../lib/prisma');

const emailValido = (email) => /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email);

const generarToken = (usuario) =>
  jwt.sign({ id: usuario.id, rol: usuario.rol }, process.env.JWT_SECRET, {
    expiresIn: process.env.JWT_EXPIRES_IN || '8h',
  });

const sinPassword = ({ password, ...resto }) => resto;

// Registro público: siempre crea usuarios con rol CAMPO.
// Los demás roles los asigna un ADMIN (se agrega en el siguiente paso).
async function register(req, res, next) {
  try {
    const { nombre, email, password } = req.body;

    if (!nombre || !email || !password) {
      return res.status(400).json({ error: 'nombre, email y password son obligatorios' });
    }
    if (!emailValido(email)) {
      return res.status(400).json({ error: 'Email inválido' });
    }
    if (password.length < 6) {
      return res.status(400).json({ error: 'La contraseña debe tener al menos 6 caracteres' });
    }

    const correo = email.toLowerCase().trim();
    const existe = await prisma.usuario.findUnique({ where: { email: correo } });
    if (existe) {
      return res.status(409).json({ error: 'Ya existe una cuenta con ese email' });
    }

    const usuario = await prisma.usuario.create({
      data: {
        nombre: nombre.trim(),
        email: correo,
        password: await bcrypt.hash(password, 10),
        rol: 'CAMPO',
      },
    });

    res.status(201).json({ token: generarToken(usuario), usuario: sinPassword(usuario) });
  } catch (err) {
    next(err);
  }
}

async function login(req, res, next) {
  try {
    const { email, password } = req.body;

    if (!email || !password) {
      return res.status(400).json({ error: 'email y password son obligatorios' });
    }

    const usuario = await prisma.usuario.findUnique({ where: { email: email.toLowerCase().trim() } });
    const coincide = usuario && (await bcrypt.compare(password, usuario.password));

    if (!usuario || !coincide) {
      return res.status(401).json({ error: 'Credenciales incorrectas' });
    }
    if (!usuario.activo) {
      return res.status(403).json({ error: 'Usuario desactivado' });
    }

    res.json({ token: generarToken(usuario), usuario: sinPassword(usuario) });
  } catch (err) {
    next(err);
  }
}

const TIPOS_INSPECCION = ['ZANJA', 'ESPACIO_CONFINADO', 'EPP', 'VEHICULAR'];

// Cuántos reportes registró el usuario, por tipo, y cuántos siguen en revisión
async function estadisticasDe(usuarioId) {
  const [porTipo, porEstado, incidentes, incidentesEnRevision, ultimaInspeccion, ultimoIncidente] = await Promise.all([
    prisma.inspeccion.groupBy({ by: ['tipo'], where: { usuarioId }, _count: { _all: true } }),
    prisma.inspeccion.count({ where: { usuarioId, estado: 'EN_REVISION' } }),
    prisma.incidente.count({ where: { usuarioId } }),
    prisma.incidente.count({ where: { usuarioId, estado: 'EN_REVISION' } }),
    prisma.inspeccion.findFirst({ where: { usuarioId }, orderBy: { creadoEn: 'desc' }, select: { creadoEn: true } }),
    prisma.incidente.findFirst({ where: { usuarioId }, orderBy: { fecha: 'desc' }, select: { fecha: true } }),
  ]);

  const conteo = Object.fromEntries(TIPOS_INSPECCION.map((t) => [t, 0]));
  porTipo.forEach((p) => { conteo[p.tipo] = p._count._all; });
  conteo.INCIDENTE = incidentes;

  const fechas = [ultimaInspeccion?.creadoEn, ultimoIncidente?.fecha].filter(Boolean);
  return {
    total: Object.values(conteo).reduce((a, b) => a + b, 0),
    enRevision: porEstado + incidentesEnRevision,
    porTipo: conteo,
    ultimoReporte: fechas.length ? new Date(Math.max(...fechas.map((f) => f.getTime()))) : null,
  };
}

// GET /auth/perfil — datos frescos del usuario + estadísticas.
// Si un admin le cambió el rol, devuelve también un token nuevo con el rol actualizado
// para que el cambio se aplique sin cerrar sesión.
async function perfil(req, res, next) {
  try {
    const usuario = await prisma.usuario.findUnique({ where: { id: req.usuario.id } });
    if (!usuario) return res.status(404).json({ error: 'Usuario no encontrado' });
    if (!usuario.activo) return res.status(403).json({ error: 'Usuario desactivado' });

    const respuesta = { ...sinPassword(usuario), estadisticas: await estadisticasDe(usuario.id) };
    if (usuario.rol !== req.usuario.rol) respuesta.token = generarToken(usuario);
    res.json(respuesta);
  } catch (err) {
    next(err);
  }
}

// PATCH /auth/perfil { nombre }
async function actualizarPerfil(req, res, next) {
  try {
    const { nombre } = req.body || {};
    if (typeof nombre !== 'string' || nombre.trim().length < 2 || nombre.length > 120) {
      return res.status(400).json({ error: 'El nombre debe tener entre 2 y 120 caracteres' });
    }
    const usuario = await prisma.usuario.update({ where: { id: req.usuario.id }, data: { nombre: nombre.trim() } });
    res.json(sinPassword(usuario));
  } catch (err) {
    next(err);
  }
}

// PATCH /auth/password { actual, nueva }
async function cambiarPassword(req, res, next) {
  try {
    const { actual, nueva } = req.body || {};
    if (typeof actual !== 'string' || !actual) return res.status(400).json({ error: 'Ingresa tu contraseña actual' });
    if (typeof nueva !== 'string' || nueva.length < 6) {
      return res.status(400).json({ error: 'La nueva contraseña debe tener al menos 6 caracteres' });
    }
    if (nueva.length > 100) return res.status(400).json({ error: 'La nueva contraseña es demasiado larga' });

    const usuario = await prisma.usuario.findUnique({ where: { id: req.usuario.id } });
    if (!usuario) return res.status(404).json({ error: 'Usuario no encontrado' });
    // 400 y no 401: un 401 haría que la app cierre la sesión como si el token hubiera vencido
    if (!(await bcrypt.compare(actual, usuario.password))) {
      return res.status(400).json({ error: 'La contraseña actual no es correcta' });
    }
    if (await bcrypt.compare(nueva, usuario.password)) {
      return res.status(400).json({ error: 'La nueva contraseña debe ser distinta de la actual' });
    }

    await prisma.usuario.update({ where: { id: usuario.id }, data: { password: await bcrypt.hash(nueva, 10) } });
    res.json({ ok: true, mensaje: 'Contraseña actualizada' });
  } catch (err) {
    next(err);
  }
}

module.exports = { register, login, perfil, actualizarPerfil, cambiarPassword };
