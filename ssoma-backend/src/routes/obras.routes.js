const { Router } = require('express');
const { listar } = require('../controllers/obras.controller');
const { verificarToken } = require('../middleware/auth');

const router = Router();

router.get('/', verificarToken, listar);

module.exports = router;
