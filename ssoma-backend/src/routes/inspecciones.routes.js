const { Router } = require('express');
const { crearZanja, crearEpp, crearVehicular, listar, obtener, cambiarEstado } = require('../controllers/inspecciones.controller');
const { registrarIngreso, listarActivos, registrarSalida } = require('../controllers/espaciosConfinados.controller');
const { verificarToken, permitirRoles } = require('../middleware/auth');

const router = Router();

router.use(verificarToken);

router.get('/', listar);
router.post('/zanjas', crearZanja);
router.post('/epp', crearEpp);
router.post('/vehicular', crearVehicular);

// Espacios confinados (antes de '/:id' para que "espacios-confinados" no se tome como id)
router.post('/espacios-confinados', registrarIngreso);
router.get('/espacios-confinados/activos', listarActivos);
router.patch('/:id/salida', registrarSalida);

router.get('/:id', obtener);
router.patch('/:id/estado', permitirRoles('ADMIN', 'JEFE_SEGURIDAD'), cambiarEstado);

module.exports = router;
