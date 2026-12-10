const { Router } = require('express');
const { resumen, mensual } = require('../controllers/dashboard.controller');
const { verificarToken, permitirRoles } = require('../middleware/auth');

const router = Router();

router.use(verificarToken, permitirRoles('ADMIN', 'JEFE_SEGURIDAD'));

router.get('/resumen', resumen);
router.get('/mensual', mensual);

module.exports = router;
