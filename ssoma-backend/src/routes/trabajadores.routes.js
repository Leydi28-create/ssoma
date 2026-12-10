const { Router } = require('express');
const { listar, buscarPorQr, crear, actualizar } = require('../controllers/trabajadores.controller');
const { verificarToken, permitirRoles } = require('../middleware/auth');

const router = Router();

router.use(verificarToken);

router.get('/', listar);
router.get('/qr/:codigo', buscarPorQr);
router.post('/', permitirRoles('ADMIN', 'JEFE_SEGURIDAD'), crear);
router.patch('/:id', permitirRoles('ADMIN', 'JEFE_SEGURIDAD'), actualizar);

module.exports = router;
