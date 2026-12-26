# Identidad visual de Bumerak

La referencia visual del marketplace utiliza azul marino, azul vivo y naranja sobre superficies blancas. Los colores compartidos se definen en `src/styles.css` mediante variables CSS.

- `--brand-navy`: navegación, títulos y cabeceras de tablas.
- `--brand-blue` y `--brand-blue-hover`: acciones principales, enlaces y selección.
- `--brand-orange`: llamadas destacadas del catálogo.
- `--page-bg`, `--surface-blue`, `--border`, `--muted`: fondos, bordes y texto secundario.
- `--radius` y `--shadow`: tarjetas y contenedores.

La cabecera, el buscador, el menú de cuenta, el contador del carrito y el pie viven en `app.html`. No se deben duplicar en las páginas.

Los formularios de gestión usan `.form-page`; acceso y registro usan `.auth-card`; el área de pedidos usa `.account-layout`. Mantener las variantes Bootstrap de botones configuradas en los estilos globales. Reservar verde para estados correctos, ámbar para pendientes y rojo para errores o acciones destructivas.

Usar las variables compartidas en nuevas pantallas, etiquetas asociadas a los campos, foco de teclado visible y estados de carga/error. Comprobar escritorio y móvil; las tablas anchas deben desplazarse dentro de su contenedor, sin desbordar la página. Los importes y fechas se presentan con configuración regional española.
