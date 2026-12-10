# SSOMA — Sistema móvil de Seguridad, Salud Ocupacional y Medio Ambiente

App Android para registrar inspecciones de obra (zanjas, espacios confinados, EPP, control vehicular),
reportar incidentes con fotos y GPS, ver zonas de riesgo en un mapa y recibir notificaciones.
Incluye un dashboard web para el administrador.

| Carpeta | Qué es | Tecnología |
|---|---|---|
| `ssoma-backend/` | API REST + dashboard web (`/admin`) | Node.js 20+, Express, Prisma, MySQL 8 |
| `ssoma-android/` | App móvil | Kotlin, Jetpack Compose, Retrofit, Google Maps, CameraX + ML Kit (QR) |
| `docs/capturas/` | Capturas de la app y del panel | — |

Versión publicada: https://ssoma-api-production.up.railway.app (dashboard en `/admin`).

## Capturas

### App móvil

<table>
  <tr>
    <td align="center"><img src="docs/capturas/app-bienvenida.png" width="200" alt="Pantalla de bienvenida"><br><sub>Bienvenida</sub></td>
    <td align="center"><img src="docs/capturas/app-ingreso.png" width="200" alt="Inicio de sesión"><br><sub>Inicio de sesión</sub></td>
    <td align="center"><img src="docs/capturas/app-menu-clima.png" width="200" alt="Menú principal con el clima de la obra"><br><sub>Menú con el clima de la obra</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/capturas/app-control-epp.png" width="200" alt="Checklist de EPP"><br><sub>Control de EPP</sub></td>
    <td align="center"><img src="docs/capturas/app-reporte-incidente.png" width="200" alt="Reporte de incidentes"><br><sub>Reporte de incidentes</sub></td>
    <td></td>
  </tr>
</table>

### Panel web del administrador

| Inicio con el clima de la obra | Detalle de un incidente con su clima |
|---|---|
| ![Panel: inicio con indicadores y clima](docs/capturas/panel-inicio-clima.png) | ![Panel: detalle de incidente con el clima del momento](docs/capturas/panel-incidente-clima.png) |

![Panel: pantalla de ingreso](docs/capturas/panel-ingreso.png)

> Los datos del panel en las capturas son de ejemplo.

---

## 1. Backend (en una PC)

Requisitos: **Node.js 20 o más nuevo** y **MySQL 8**.

```bash
cd ssoma-backend
cp .env.example .env        # en Windows: copy .env.example .env
# Editar .env: poner usuario/contraseña de MySQL en DATABASE_URL
npm install                 # instala dependencias y genera el cliente Prisma
npx prisma migrate deploy   # crea las tablas
npm run seed                # crea admin, obra y 3 trabajadores de prueba
npm run dev                 # servidor en http://localhost:3000
```

- API: `http://localhost:3000/api`
- Dashboard: `http://localhost:3000/admin`
- Usuario inicial: el de `ADMIN_EMAIL` / `ADMIN_PASSWORD` del `.env` (por defecto `admin@ssoma.com` / `Admin123*`, **solo para pruebas locales**).
- Códigos QR de los trabajadores de prueba: `TRB-0001`, `TRB-0002`, `TRB-0003`.

### Publicar en Railway
Variables del servicio: `DATABASE_URL` (referencia a la MySQL de Railway), `JWT_SECRET` (32+ caracteres aleatorios),
`ADMIN_PASSWORD` (propia, no la de ejemplo), `NODE_ENV=production`, `UPLOADS_DIR=/data/uploads` y un volumen montado en `/data`.
`npm start` aplica las migraciones, carga los datos iniciales y enciende el servidor.

---

## 2. App Android

Requisitos: **Android Studio** (JDK 17 incluido) y un celular con Android 7.0+.

1. Abrir la carpeta `ssoma-android/` en Android Studio y esperar a que sincronice Gradle.
2. Crear el archivo `ssoma-android/local.properties` (no viene incluido porque lleva claves privadas):
   ```properties
   sdk.dir=C\:\\Users\\TU_USUARIO\\AppData\\Local\\Android\\Sdk
   # Clave de Google Maps (sin ella todo funciona menos el mapa)
   MAPS_API_KEY=tu_clave_de_google_maps
   # Servidor al que se conecta la app
   SERVER_URL=https://ssoma-api-production.up.railway.app/api/
   ```
   Para usar el backend local con el celular por USB: `SERVER_URL=http://localhost:3000/api/`
   y ejecutar `adb reverse tcp:3000 tcp:3000`.
3. Ejecutar con ▶ (Run). La dirección del servidor también se puede cambiar desde la pantalla de bienvenida.

> La llave de firma de la versión final (`keystore/` y `keystore.properties`) **no se incluye** a propósito:
> es privada de la autora. Sin ella se puede compilar y probar normalmente (versión debug).

---

## Funciones principales

- Inspección de zanjas con checklist, foto, GPS y firma del supervisor.
- Espacios confinados: escaneo QR del trabajador, medición de gases (H₂S, O₂, LEL) y cronómetro de permanencia.
- Control de EPP y control vehicular con fotos.
- Reporte de incidentes (accidente / casi accidente) con gravedad y hasta 5 fotos.
- Historial de reportes con aprobación por el jefe de seguridad o el administrador.
- Mapa con zonas de riesgo y zonas seguras.
- Notificaciones (campanita + avisos con sonido en el celular).
- **Modo sin conexión**: los reportes se guardan en el celular y se envían solos al volver la señal, sin duplicarse.
- **Clima de la obra** (Open-Meteo, gratis y sin clave): temperatura, viento, lluvia, UV y pronóstico por hora,
  con **alertas de seguridad** automáticas (viento fuerte → suspender trabajos en altura, lluvia → revisar
  zanjas, UV alto, calor, tormenta). Cada incidente guarda además el clima de la hora en que ocurrió.
- **Configuración**: modo oscuro, idioma español / inglés, notificaciones con o sin sonido y confirmar al salir.
- Dashboard web: resumen, gráficos, clima de la obra, reportes, trabajadores (con QR), usuarios y reporte mensual en PDF.

## Seguridad

Contraseñas cifradas con bcrypt, sesiones con JWT (8 h), roles (ADMIN, JEFE_SEGURIDAD, SUPERVISOR, CAMPO),
bloqueo tras 10 intentos fallidos de inicio de sesión, verificación de usuario activo en cada petición
y protección contra reportes duplicados.
