const path = require('path');
const express = require('express');
const cors = require('cors');
const morgan = require('morgan');
const routes = require('./routes');
const { CARPETA_UPLOADS } = require('./lib/archivos');
const { noEncontrado, manejarErrores } = require('./middleware/errorHandler');

const app = express();

// En Railway la app está detrás de un proxy: así req.ip es la IP real del celular (límite de login)
app.set('trust proxy', 1);
// No anunciar que el servidor usa Express
app.disable('x-powered-by');
app.use((req, res, next) => {
  res.set('X-Content-Type-Options', 'nosniff');
  next();
});

app.use(cors());
// Hasta 5 fotos en base64 por reporte
app.use(express.json({ limit: '15mb' }));
app.use(morgan(process.env.NODE_ENV === 'production' ? 'short' : 'dev'));

// Fotos de evidencia guardadas por la API (ver src/lib/archivos.js)
app.use('/uploads', express.static(CARPETA_UPLOADS));
app.use('/api', routes);

// Dashboard web del administrador: http://localhost:3000/admin
app.use('/admin', express.static(path.join(__dirname, '..', 'public', 'admin')));

app.use(noEncontrado);
app.use(manejarErrores);

module.exports = app;
