require('dotenv').config();

if (!process.env.JWT_SECRET) {
  console.error('Falta JWT_SECRET en el archivo .env');
  process.exit(1);
}
// En internet el secreto debe ser largo: con uno corto se podrían falsificar sesiones
if (process.env.NODE_ENV === 'production' && process.env.JWT_SECRET.length < 32) {
  console.error('JWT_SECRET es demasiado corto para producción (mínimo 32 caracteres)');
  process.exit(1);
}

const app = require('./app');

const PORT = process.env.PORT || 3000;

app.listen(PORT, '0.0.0.0', () => {
  console.log(`SSOMA API corriendo en el puerto ${PORT} (/api, dashboard en /admin)`);
});
