const { Router } = require('express');
const { obtener, crearZona, eliminarZona } = require('../controllers/mapa.controller');
const { verificarToken, permitirRoles } = require('../middleware/auth');

const router = Router();

router.use(verificarToken);

router.get('/', obtener);
router.post('/zonas', permitirRoles('ADMIN', 'JEFE_SEGURIDAD'), crearZona);
router.delete('/zonas/:id', permitirRoles('ADMIN', 'JEFE_SEGURIDAD'), eliminarZona);

module.exports = router;
