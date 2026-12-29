# Pruebas de PostgreSQL 17 para BumerakStore

Esta rama inicia una base vacía. La rama deploy/render-produccion-v1 conserva MySQL. No reutilizar directorios de datos, el compose.yaml de MySQL, su volcado SQL ni sus scripts de demostración. Mantener el despliegue actual hasta validar la nueva versión. El frontend y las rutas /files/ se mantienen.

## Prueba sin servicios de pago

Desde la raíz de una copia independiente de esta rama, con Docker Desktop en modo Linux:

```powershell
docker build --progress=plain -f Dockerfile.render-prod -t bumerakstore:pg-test .
```

Durante la compilación se inicializa PostgreSQL 17 en loopback con una cuenta temporal sin superusuario. Flyway aplica db/postgresql/V1 a V5. El proceso ejecuta Maven, pg_dump y pg_restore en otra base temporal y compara versiones y recuentos. El proceso finaliza con la creación de la imagen. No deja una base de desarrollo en marcha. Buscar BUILD SUCCESS, PostgreSQL backup and restore checks passed y la exportación de bumerakstore:pg-test. Para repetir las pruebas sin caché del backend usar --no-cache-filter api.

## Staging en Render

La plantilla render.production.yaml solo define la aplicación de pruebas de pago en Virginia y el disco de fotos. No aprovisiona ni modifica bases de datos. No aplicarla sobre el Blueprint de MySQL. Revisar costes antes de crear recursos.

1. Preparar una base PostgreSQL 17 vacía en Virginia. Mantener el perfil prod y dos roles de conexión separados. FLYWAY_USERNAME será propietario del esquema, con derechos de creación. DB_USERNAME debe tener CONNECT y USAGE, sin propiedad de tablas ni permisos de creación. Asignar contraseñas nuevas en el panel. En las URL, codificar los caracteres especiales de las contraseñas con percent-encoding.
2. En la nueva base, como propietario, adaptar los nombres de rol y ejecutar antes de las migraciones:

```sql
REVOKE CREATE ON SCHEMA public FROM PUBLIC;
GRANT USAGE ON SCHEMA public TO bumerak_app;
ALTER DEFAULT PRIVILEGES FOR ROLE bumerak_migrations IN SCHEMA public
  GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO bumerak_app;
ALTER DEFAULT PRIVILEGES FOR ROLE bumerak_migrations IN SCHEMA public
  GRANT USAGE, SELECT ON SEQUENCES TO bumerak_app;
```

3. Configurar cuatro variables privadas en el Web Service de main con ./Dockerfile.render-prod y disco en /var/data.
   - DATABASE_URL = postgresql://bumerak_app:CLAVE_CODIFICADA@HOST_EXTERNO:5432/bumerak_staging
   - FLYWAY_DATABASE_URL = URL externa del propietario bumerak_migrations para la misma base.
   - JWT_SECRET = secreto aleatorio de al menos 32 caracteres.
   - STORE_GMAIL_ENCRYPTION_KEY = 32 bytes aleatorios en Base64 estándar. Conservar la clave original si ya hay credenciales cifradas.

   Usar las URL sin parámetros ni fragmentos. El perfil prod aplica verify-full con el almacén de Java. Limitar acceso externo a las IP de salida del servicio. Si faltan ambas URL se mantienen DB_HOST, DB_PORT (5432), DB_NAME, DB_USERNAME, DB_PASSWORD, FLYWAY_USERNAME y FLYWAY_PASSWORD.
4. Render proporciona RENDER_EXTERNAL_URL para CORS. Para dominio propio definir APP_CORS_ALLOWED_ORIGINS con el origen HTTPS sin barra final. Sin SMTP_HOST solo envían correo las tiendas con Gmail conectado. Para activar correo general definir SMTP_HOST, SMTP_USERNAME, SMTP_PASSWORD y opcionalmente SMTP_PORT (587).
5. Tras migrar, como propietario ejecutar REVOKE INSERT, UPDATE, DELETE ON public.flyway_schema_history FROM bumerak_app; y revisar privilegios. Confirmar que el usuario 10001 escribe en /var/data/uploads y que se mantiene tras reiniciar.
6. Antes de publicar verificar el administrador, registro, compra, cancelación, stock, historial, WhatsApp y permisos de tiendas. Comprobar la IP efectiva detrás de Caddy. Mantener pagos reales desactivados.

## Datos y recuperación

La prueba del build no sustituye una copia de los datos reales. Para PostgreSQL usar pg_dump -Fc y pg_restore --exit-on-error en una base nueva y aislada. Respaldar también el disco de fotos y custodiar las claves fuera del repositorio. Antes de transferir datos MySQL preparar un proceso independiente de conversión y comprobar correos duplicados por mayúsculas, identificadores, secuencias, fechas, importes y rutas de fotos. No compartir credenciales entre entornos.
