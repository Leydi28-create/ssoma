const { Router } = require('express');
const { listar } = require('../controllers/reportes.controller');
const { verificarToken } = require('../middleware/auth');

const router = Router();

router.use(verificarToken);

router.get('/', listar);

module.exports = router;
