const { Router } = require('express');

const router = Router();

router.get('/health', (req, res) => res.json({ ok: true, servicio: 'SSOMA API' }));
router.use('/auth', require('./auth.routes'));
router.use('/obras', require('./obras.routes'));
router.use('/trabajadores', require('./trabajadores.routes'));
router.use('/inspecciones', require('./inspecciones.routes'));
router.use('/incidentes', require('./incidentes.routes'));
router.use('/reportes', require('./reportes.routes'));
router.use('/mapa', require('./mapa.routes'));
router.use('/dashboard', require('./dashboard.routes'));
router.use('/usuarios', require('./usuarios.routes'));
router.use('/notificaciones', require('./notificaciones.routes'));

module.exports = router;
