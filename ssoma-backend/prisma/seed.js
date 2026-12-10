require('dotenv').config();
const bcrypt = require('bcryptjs');
const { PrismaClient } = require('@prisma/client');

const prisma = new PrismaClient();

async function main() {
  const email = (process.env.ADMIN_EMAIL || 'admin@ssoma.com').toLowerCase();
  // En internet no se permite la contraseña de ejemplo: cualquiera la conoce
  if (process.env.NODE_ENV === 'production' && (!process.env.ADMIN_PASSWORD || process.env.ADMIN_PASSWORD === 'Admin123*')) {
    throw new Error('En producción define ADMIN_PASSWORD con una contraseña propia (no Admin123*)');
  }
  const password = await bcrypt.hash(process.env.ADMIN_PASSWORD || 'Admin123*', 10);

  await prisma.usuario.upsert({
    where: { email },
    update: {},
    create: {
      nombre: process.env.ADMIN_NOMBRE || 'Administrador',
      email,
      password,
      rol: 'ADMIN',
    },
  });

  let obra = await prisma.obra.findFirst({ orderBy: { id: 'asc' } });
  if (!obra) {
    obra = await prisma.obra.create({
      data: { nombre: 'Obra Principal', ubicacion: 'Lima, Perú', lat: -12.0718, lng: -76.9507 },
    });
  }

  // Trabajadores de prueba; el contenido de su QR es el codigoQr
  const trabajadores = [
    { codigoQr: 'TRB-0001', nombre: 'Carlos Mendoza', area: 'Operaciones' },
    { codigoQr: 'TRB-0002', nombre: 'Luis Torres', area: 'Vigía de seguridad' },
    { codigoQr: 'TRB-0003', nombre: 'Ana Ríos', area: 'Mantenimiento' },
  ];
  for (const t of trabajadores) {
    await prisma.trabajador.upsert({
      where: { codigoQr: t.codigoQr },
      update: {},
      create: { ...t, obraId: obra.id },
    });
  }

  console.log('Seed listo. Admin:', email);
}

main()
  .catch((e) => { console.error(e); process.exit(1); })
  .finally(() => prisma.$disconnect());
