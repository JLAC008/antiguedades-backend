# Antigüedades en Hostinger VPS

## Primera instalación

1. Usa el nombre público asignado por Hostinger (`srv….hstgr.cloud`) o un dominio propio cuyo registro A apunte a la IPv4 del VPS. Permite el tráfico web entrante en los puertos 80 y 443 para que Caddy obtenga el certificado HTTPS.
2. Publica los archivos de producción en `master` de `antiguedades-backend`. El Compose construye el backend desde `master` y Angular desde `develop` de `antiguedades-front` directamente en GitHub.
3. En **Administrador de Docker → Componer → Componer desde URL**, importa [compose.production.yml](https://github.com/JLAC008/antiguedades-backend/blob/master/compose.production.yml) y usa `antiguedades-production` como nombre del proyecto.
4. Completa las variables de entorno del proyecto en Hostinger. Usa el dominio sin `https://`, el correo del administrador, contraseñas independientes para PostgreSQL y el administrador web, y una clave JWT generada con `openssl rand -base64 32`.

   | Variable | Valor |
   | --- | --- |
   | `SITE_DOMAIN` | Nombre público de Hostinger, dominio o subdominio |
   | `DB_MIGRATION_PASSWORD` | Contraseña de PostgreSQL para Flyway |
   | `DB_APP_PASSWORD` | Contraseña de PostgreSQL para la aplicación |
   | `SUPERUSER_USERNAME` | Correo del administrador |
   | `SUPERUSER_PASSWORD` | Contraseña del administrador |
   | `JWT_SECRET` | Clave de firma generada en el servidor |

5. Despliega el proyecto. Docker crea el volumen `antiguedades-production-pgdata` la primera vez. Flyway inicializa el esquema, el catálogo comienza sin piezas y el backend crea el administrador configurado. El servicio `prepare-uploads` prepara `/opt/subidaficheros` en el VPS y termina cuando la carpeta está lista.

Si la importación por URL te pide desplegar antes de poder introducir las variables, puedes hacer la instalación desde la consola del VPS. Descarga el Compose desde GitHub y crea el archivo privado junto a él.

```sh
install -d -m 0750 /opt/antiguedades
cd /opt/antiguedades
curl -fsSLo compose.production.yml https://raw.githubusercontent.com/JLAC008/antiguedades-backend/refs/heads/master/compose.production.yml
umask 077
touch .env.production
chmod 600 .env.production
```

Completa `.env.production` en el VPS con las variables de la tabla y ejecuta `docker compose --env-file .env.production -f compose.production.yml up -d --build`.

## Actualizaciones

Publica los cambios en las mismas ramas. Para reconstruir las imágenes con el código actual de GitHub, ejecuta este comando desde la carpeta del proyecto que administra Hostinger si allí se guardan el Compose y `.env` con sus nombres predeterminados.

```sh
docker compose -p antiguedades-production up -d --build
```

Si hiciste la instalación desde la consola, ejecuta lo siguiente desde `/opt/antiguedades`. Vuelve a descargar `compose.production.yml` si cambió el propio archivo en GitHub.

```sh
docker compose --env-file .env.production -f compose.production.yml up -d --build
```

Las actualizaciones reutilizan `antiguedades-production-pgdata` y `/opt/subidaficheros`. Las fotos mantienen las subcarpetas que genera la aplicación por fecha de subida. Conserva los valores de las variables de producción y guarda copias de la base de datos y de la carpeta de fotos.

## Cambiar a un dominio propio

Apunta el registro A del nuevo dominio a la IPv4 del VPS, cambia `SITE_DOMAIN` en las variables privadas de Hostinger o en `.env.production` y vuelve a desplegar el mismo proyecto. Caddy solicitará el certificado para el nuevo dominio y se reutilizarán el volumen de PostgreSQL y la carpeta de fotos.
