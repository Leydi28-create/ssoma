const { Router } = require('express');
const { listar, actualizar } = require('../controllers/usuarios.controller');
const { verificarToken, permitirRoles } = require('../middleware/auth');

const router = Router();

router.use(verificarToken, permitirRoles('ADMIN'));

router.get('/', listar);
router.patch('/:id', actualizar);

module.exports = router;
