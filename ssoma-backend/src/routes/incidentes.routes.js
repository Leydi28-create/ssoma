const { Router } = require('express');
const { categorias, crear, listar, obtener, cambiarEstado } = require('../controllers/incidentes.controller');
const { verificarToken, permitirRoles } = require('../middleware/auth');

const router = Router();

router.use(verificarToken);

router.get('/', listar);
router.post('/', crear);
router.get('/categorias', categorias);
router.get('/:id', obtener);
router.patch('/:id/estado', permitirRoles('ADMIN', 'JEFE_SEGURIDAD'), cambiarEstado);

module.exports = router;
