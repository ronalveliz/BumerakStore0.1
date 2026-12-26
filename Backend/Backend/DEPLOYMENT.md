# Primer despliegue de BumerakStore

## Base de datos y backend

- Crea una base MySQL 8 vacía con `utf8mb4` en almacenamiento persistente. Flyway aplica las migraciones pendientes al arrancar. Si la base ya tiene historial Flyway, revisa sus migraciones antes de desplegar y conserva una copia de seguridad.
- Arranca con `SPRING_PROFILES_ACTIVE=prod`. Configura `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD`, `FLYWAY_USERNAME` y `FLYWAY_PASSWORD`. Usa credenciales separadas para migraciones y ejecución. El certificado de MySQL debe ser de confianza para Java y coincidir con `DB_HOST`.
- Inyecta `JWT_SECRET`, `SMTP_HOST`, `SMTP_PORT`, `SMTP_USERNAME` y `SMTP_PASSWORD` desde el gestor de secretos del entorno. Verifica la entrega de una proforma con el SMTP de preproducción.
- Si el usuario SMTP y el remitente general son distintos, define `SMTP_FROM`. Para conectar Gmail por tienda, inyecta `STORE_GMAIL_ENCRYPTION_KEY` con 32 bytes aleatorios codificados en Base64. Guarda esta clave en el gestor de secretos y conserva una copia bajo el mismo control de acceso que los secretos de producción. El propietario introduce una contraseña de aplicación de Google en los ajustes de la tienda. La contraseña se guarda cifrada después de que Gmail acepte el mensaje de prueba.
- Para tiendas sin una conexión Gmail, puedes autorizar un remitente con el proveedor del SMTP general y configurar `SMTP_STORE_FROM_<id>` con esa dirección. Si la tienda carece de correo, se usa el remitente general.
- Monta `UPLOAD_DIR` en un volumen persistente con permiso de escritura para la aplicación. Programa copias de MySQL e imágenes y prueba la restauración de ambas en preproducción.
- Para el primer arranque, suministra `ADMIN_BOOTSTRAP_ENABLED=true`, `ADMIN_BOOTSTRAP_EMAIL` y `ADMIN_BOOTSTRAP_PASSWORD`. Después de comprobar el acceso, desactiva el bootstrap y retira la contraseña del entorno.

## Angular y dominio público

Ejecuta `npm ci` y `npm run build` desde `bumerak-front` con una versión de Node compatible con el Angular CLI del proyecto. Publica `dist/bumerak-front/browser` en el dominio de la tienda con HTTPS.

Angular usa el mismo origen para el sitio, la API y las imágenes. Configura el proxy público para enviar `/api/*` y `/files/*` al backend, conservando sus rutas y encabezados. Sirve `index.html` para las demás rutas de Angular cuando el archivo no exista. Restringe el puerto interno de Spring a la red del proxy. El proxy de `ng serve` ya enruta el entorno local.

## Pagos dLocal

Mantén `DLOCAL_MODE=disabled` y `DLOCAL_LIVE_ENABLED=false` en el primer despliegue. En un entorno de preproducción usa `DLOCAL_MODE=sandbox`, las credenciales de sandbox y los orígenes HTTPS públicos `DLOCAL_FRONTEND_ORIGIN` y `DLOCAL_BACKEND_ORIGIN`. Configura `DLOCAL_SELLER_<id>` para cada tienda peruana de prueba. El pedido proporciona la moneda a dLocal y el flujo admite tiendas de Perú que venden en PEN.

Valida la redirección, el webhook firmado, la conciliación de referencia, importe, país y moneda, y el resultado de un rechazo o cancelación. Confirma con dLocal que los métodos de pago y la distribución entre vendedores están activos para la cuenta. Activa `DLOCAL_MODE=live` y `DLOCAL_LIVE_ENABLED=true` únicamente después de completar la prueba con la cuenta de sandbox. Los pedidos registrados se crean como pendientes y el flujo integrado de dLocal corresponde a pedidos de invitado.
