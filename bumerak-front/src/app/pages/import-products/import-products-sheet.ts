export const columns = ['Nombre', 'Descripción', 'Precio', 'Stock', 'Imagen URL'];

export function parseProducts(rows: unknown[][]) {
  const clean = (v: unknown) => String(v ?? '').trim();
  const key = (v: unknown) => clean(v).normalize('NFD').toLowerCase().replace(/[^a-z]/g, '');
  const aliases = [['nombre','name','nombreproducto','nombredelproducto'], ['descripcion','description'],
    ['precio','price','precios','preciopen','preciousd','precioeur'], ['stock','cantidad'],
    ['imagenurl','urlimagen','urldelaimagen','urldeimagen','imageurl','imagen','url','imagenurlopcional']];
  const header = rows[0] ?? [];
  if (aliases.some((options, i) => (i !== 4 || clean(header[i])) && !options.includes(key(header[i])))
      || header.slice(5).some(clean)) {
    throw new Error('Revisa la primera hoja. Usa las columnas de la plantilla en el mismo orden.');
  }
  const products = [];
  for (const [index, row] of rows.entries()) {
    if (!index || !row.some(clean)) continue;
    const fail = (message: string) => { throw new Error('Fila ' + (index + 1) + '. ' + message); };
    const [name, description, price, units, imageUrl] = Array.from({length: 5}, (_, i) => clean(row[i]));
    const precio = Number(price.replace(',', '.'));
    const stock = Number(units);
    if (row.slice(5).some(clean)) fail('Hay datos fuera de las cinco columnas.');
    if (!name || name.length > 255) fail('Indica un nombre de hasta 255 caracteres.');
    if (description.length > 1000) fail('La descripción supera los 1000 caracteres.');
    if (!/^\d+([.,]\d+)?$/.test(price) || !Number.isFinite(precio) || precio <= 0)
      fail('Introduce un precio positivo sin símbolo de moneda.');
    if (!/^\d+$/.test(units) || stock > 2147483647) fail('Indica el stock en unidades enteras desde cero.');
    if (imageUrl && (imageUrl.length > 500 || !/^(https?:\/\/[^/\s]+|\/files\/\S+)/i.test(imageUrl)))
      fail('Revisa el enlace de imagen o deja la celda vacía.');
    products.push({name, description, precio, stock, imageUrl});
  }
  if (!products.length) throw new Error('Añade productos debajo de los encabezados de la primera hoja.');
  return products;
}
