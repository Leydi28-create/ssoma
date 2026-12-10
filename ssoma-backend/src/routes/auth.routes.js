const { Router } = require('express');
const { register, login, perfil, actualizarPerfil, cambiarPassword } = require('../controllers/auth.controller');
const { verificarToken } = require('../middleware/auth');
const { limitarLogin } = require('../middleware/limiteIntentos');

const router = Router();

router.post('/register', register);
router.post('/login', limitarLogin, login);
router.get('/perfil', verificarToken, perfil);
router.patch('/perfil', verificarToken, actualizarPerfil);
router.patch('/password', verificarToken, cambiarPassword);

module.exports = router;
