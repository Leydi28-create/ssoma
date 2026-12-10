const prisma = require('../lib/prisma');
const { leerIdCliente, buscarExistente, crearSinDuplicar } = require('../lib/idCliente');
const { guardarImagenBase64 } = require('../lib/archivos');
const { validarIncidente, TIPOS, GRAVEDADES, CATEGORIAS } = require('../validators/incidente.validator');
const { avisarIncidenteNuevo, avisarCambioEstado } = require('../lib/notificaciones');
const { climaEn } = require('../lib/clima');

const ESTADOS = ['EN_REVISION', 'APROBADO'];
// Estos roles ven y gestionan los incidentes de todos; el resto solo los propios.
const ROLES_GESTION = ['ADMIN', 'JEFE_SEGURIDAD'];

const incluirDetalle = {
  evidencias: true,
  obra: { select: { id: true, nombre: true } },
  usuario: { select: { id: true, nombre: true } },
};

// GET /incidentes/categorias — la app arma el desplegable con esta lista
function categorias(req, res) {
  res.json(CATEGORIAS);
}

async function crear(req, res, next) {
  try {
    const errores = validarIncidente(req.body);
    if (errores.length) return res.status(400).json({ error: errores[0], errores });

    // Si este mismo reporte ya llegó antes (reintento tras un corte de conexión), no se duplica
    const clienteId = leerIdCliente(req);
    const previo = await buscarExistente('incidente', clienteId, { include: incluirDetalle });
    if (previo) return res.status(200).json(previo);

    const { obraId, tipo, categoria, gravedad, descripcion, fecha, lat, lng, fotos = [] } = req.body;

    const obra = await prisma.obra.findUnique({ where: { id: obraId } });
    if (!obra) return res.status(404).json({ error: 'La obra no existe' });

    const urls = [];
    for (const foto of fotos) urls.push(await guardarImagenBase64(foto, 'incidentes'));

    const { registro: incidente, nuevo } = await crearSinDuplicar('incidente', clienteId, () => prisma.incidente.create({
      data: {
        tipo,
        categoria,
        gravedad,
        descripcion: descripcion.trim(),
        fecha: new Date(fecha),
        lat: lat ?? null,
        lng: lng ?? null,
        usuarioId: req.usuario.id,
        clienteId,
        obraId,
        evidencias: { create: urls.map((url) => ({ url })) },
      },
      include: incluirDetalle,
    }), { include: incluirDetalle });

    if (nuevo) {
      await avisarIncidenteNuevo(incidente, req.usuario.id);
      // Clima a la hora del incidente: en segundo plano, para no demorar la respuesta.
      // Si falla, el incidente queda igual (clima en null).
      guardarClima(incidente.id, lat ?? obra.lat, lng ?? obra.lng, incidente.fecha);
    }
    res.status(nuevo ? 201 : 200).json(incidente);
  } catch (err) {
    next(err);
  }
}

// Guarda el clima del momento del incidente (ubicación del incidente o, si no tiene GPS, la de la obra)
function guardarClima(id, lat, lng, fecha) {
  climaEn(lat, lng, fecha)
    .then((clima) => (clima ? prisma.incidente.update({ where: { id }, data: { clima } }) : null))
    .catch((err) => console.warn(`No se guardó el clima del incidente ${id}:`, err.message));
}

// GET /incidentes?estado=EN_REVISION&tipo=ACCIDENTE&gravedad=SEVERO
async function listar(req, res, next) {
  try {
    const { estado, tipo, gravedad } = req.query;
    if (estado && !ESTADOS.includes(estado)) return res.status(400).json({ error: 'estado inválido' });
    if (tipo && !TIPOS.includes(tipo)) return res.status(400).json({ error: 'tipo inválido' });
    if (gravedad && !GRAVEDADES.includes(gravedad)) return res.status(400).json({ error: 'gravedad inválida' });

    const where = { estado, tipo, gravedad };
    if (!ROLES_GESTION.includes(req.usuario.rol)) where.usuarioId = req.usuario.id;

    const incidentes = await prisma.incidente.findMany({
      where,
      orderBy: { fecha: 'desc' },
      include: incluirDetalle,
    });
    res.json(incidentes);
  } catch (err) {
    next(err);
  }
}

async function obtener(req, res, next) {
  try {
    const id = Number(req.params.id);
    if (!Number.isInteger(id)) return res.status(400).json({ error: 'id inválido' });

    const incidente = await prisma.incidente.findUnique({ where: { id }, include: incluirDetalle });
    const puedeVer =
      incidente && (ROLES_GESTION.includes(req.usuario.rol) || incidente.usuarioId === req.usuario.id);
    if (!puedeVer) return res.status(404).json({ error: 'Incidente no encontrado' });

    res.json(incidente);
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

    const existe = await prisma.incidente.findUnique({ where: { id } });
    if (!existe) return res.status(404).json({ error: 'Incidente no encontrado' });

    const incidente = await prisma.incidente.update({ where: { id }, data: { estado }, include: incluirDetalle });
    await avisarCambioEstado({
      origen: 'INCIDENTE', id, tipo: existe.tipo, estadoAnterior: existe.estado, estadoNuevo: estado,
      autorId: existe.usuarioId, actorId: req.usuario.id,
    });
    res.json(incidente);
  } catch (err) {
    next(err);
  }
}

module.exports = { categorias, crear, listar, obtener, cambiarEstado };
