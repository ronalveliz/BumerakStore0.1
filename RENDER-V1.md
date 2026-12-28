# Render V1 · Preparación previa al despliegue

La plantilla render.production.yaml es independiente de las pruebas locales. Seleccionarla explícitamente como Blueprint crea recursos de pago. Revisar costes antes de aplicar. El despliegue automático está desactivado.

## Construcción local desde la raíz
```powershell
docker build --progress=plain -f Dockerfile.render-prod -t bumerakstore:v1 .
```
El proceso compila Angular y ejecuta Maven con todas las pruebas. No pasar claves al build.

## Antes de publicar
- Preparar MySQL persistente externo con certificado válido para DB_HOST, base DB_NAME y puerto DB_PORT. Configurar DB_USERNAME y DB_PASSWORD para la aplicación y FLYWAY_USERNAME y FLYWAY_PASSWORD para migraciones. Verificar copia y restauración en una base aislada. El despliegue no copia MySQL local.
- Usar únicamente credenciales nuevas. Guardar SMTP_HOST, SMTP_USERNAME y SMTP_PASSWORD en Render. Ajustar SMTP_PORT si se usa otro puerto STARTTLS.
- Indicar en APP_CORS_ALLOWED_ORIGINS el origen público exacto, por ejemplo https://tienda.example.com sin barra final. El arranque admite un solo dominio HTTPS.
- Render genera JWT_SECRET y STORE_GMAIL_ENCRYPTION_KEY al crear el servicio. Conservar una copia segura de la segunda junto al plan de recuperación. Si ya hay credenciales de tienda cifradas, configurar la clave original antes de atender tráfico. No subir secretos ni copias a Git.
- El alta automática del administrador está desactivada. Verificar un procedimiento privado de alta inicial y acceso del administrador antes de abrir la tienda. No reutilizar cuentas demo. Mantener desactivados los pagos reales.
- Comprobar escritura del usuario 10001 en el disco /var/data, restaurar las imágenes necesarias en uploads y verificar que sobreviven a un reinicio. Mantener copias independientes.
- Antes de abrir al público, probar dos clientes detrás de Render y Caddy. El límite por origen usa getRemoteAddr y puede agrupar clientes en el proxy local. Resolver la identidad de origen con proxies de confianza antes de depender de ese límite. Los contadores son locales al proceso.
- Verificar catálogo, acceso, pedido y cancelación con datos de ensayo. No apuntar la prueba a la base real.
