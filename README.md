# BumerakStore

Plataforma multitienda con Angular 22, Spring Boot, Java 21 y MySQL 8. Para configurar las variables de entorno, consulta la [guía de despliegue](Backend/Backend/DEPLOYMENT.md).

## Comprobaciones antes de publicar

Ejecuta cada bloque desde la raíz del repositorio. Usa una base de pruebas aislada y credenciales de prueba. Nunca apuntes las pruebas a producción.

### API y migraciones

Con JDK 21 y las variables de prueba configuradas, ejecuta el wrapper de Maven.

```bash
cd Backend/Backend
sh mvnw clean verify
```

En Windows usa `mvnw.cmd clean verify`. Comprueba en una base vacía que Flyway aplica las migraciones y que el segundo arranque conserva los datos.

### Tienda web

Usa Node compatible con Angular 22 y npm 11.12.1.

```bash
cd bumerak-front
npm ci
npm test -- --watch=false
npm run build
```

Publica `bumerak-front/dist/bumerak-front/browser/`. En desarrollo, `npm start` usa el proxy local. En producción, el servidor web debe enviar `/api/` y `/files/` a Spring antes de aplicar la redirección de rutas de Angular a `index.html`.

## Criterios para abrir la tienda

- [ ] Activar el perfil `prod` en preproducción con secretos propios y desactivar el alta inicial del administrador tras verificar su acceso.
- [ ] Montar `UPLOAD_DIR` fuera del repositorio. Subir una imagen, reiniciar y confirmar que sigue disponible. Restaurar juntos una copia de MySQL y los archivos en un entorno aislado.
- [ ] Comprobar con dos tiendas de prueba que cada vendedor solo puede leer y modificar sus propios pedidos y productos.
- [ ] Probar la compra como invitado y con cuenta. Confirmar que los pedidos pendientes no se muestran como pagados y que se recibe la proforma.
- [ ] Mantener `DLOCAL_MODE=disabled` y `DLOCAL_LIVE_ENABLED=false` en el primer despliegue. Antes de activar cobros, probar en sandbox aprobación, rechazo, cancelación y notificaciones duplicadas.

## Archivos locales

El `.gitignore` solo afecta a archivos sin seguimiento. Antes de retirar imágenes ya versionadas, copia los originales al almacenamiento persistente y comprueba las referencias del catálogo. Conserva los archivos de configuración compartidos que necesite el equipo.
