const { Router } = require('express');
const { listar, contarNoLeidas, marcarLeida, marcarTodas } = require('../controllers/notificaciones.controller');
const { verificarToken } = require('../middleware/auth');

const router = Router();

router.use(verificarToken);

router.get('/', listar);
router.get('/no-leidas', contarNoLeidas);
// Antes de '/:id/leida' para que "leer-todas" no se tome como id
router.patch('/leer-todas', marcarTodas);
router.patch('/:id/leida', marcarLeida);

module.exports = router;
