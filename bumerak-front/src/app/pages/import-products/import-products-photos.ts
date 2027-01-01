export interface Photo {
  name: string;
  file: File;
  products: string[];
}

function key(name: string) {
  return name.normalize('NFC').trim().toLowerCase();
}

export function matchPhoto(name: string, photos: Photo[]) {
  const product = key(name);
  return photos.find(p => key(p.name.replace(/\.[^.]+$/, '')) === product)
    ?? photos.filter(p => p.products.includes(product))
      .sort((a,b) => a.products.length - b.products.length)[0];
}

// Only read image files and the optional product index. Never extract paths to disk.
export async function readPhotos(zip: File): Promise<Photo[]> {
  const invalid = 'ZIP no válido. Usa un ZIP sin contraseña con fotos JPG o PNG.';
  if (zip.size > 50 * 1024 * 1024) throw Error('El ZIP supera 50 MB.');
  const bytes = await zip.arrayBuffer();
  const view = new DataView(bytes);
  const u16 = (at: number) => view.getUint16(at, true);
  const u32 = (at: number) => view.getUint32(at, true);
  let end = bytes.byteLength - 22;
  const min = Math.max(0, end - 65535);
  while (end >= min && u32(end) !== 0x06054b50) end--;
  if (end < min || u16(end+10) > 500) throw Error(invalid);
  let pos = u32(end+16);
  const decode = new TextDecoder();
  const photos: Photo[] = [];
  const names = new Set<string>();
  const index = new Map<string,string[]>();
  let total = 0;
  for (let n = 0; n < u16(end+10); n++) {
    if (pos+46 > end || u32(pos) !== 0x02014b50 || (u16(pos+8)&1)) throw Error(invalid);
    const method = u16(pos+10), length = u32(pos+20), size = u32(pos+24);
    const local = u32(pos+42);
    const path = decode.decode(bytes.slice(pos+46, pos+46+u16(pos+28)));
    pos += 46 + u16(pos+28) + u16(pos+30) + u16(pos+32);
    const name = path.split(/[\\/]/).pop() || '';
    const isIndex = key(name) === 'indice.txt';
    if (path.includes('__MACOSX/') || name.startsWith('.') || (!isIndex && !/\.(jpe?g|png)$/i.test(name))) continue;
    if (names.has(key(name))) throw Error('Nombre repetido en el ZIP: ' + name);
    names.add(key(name));
    total += size;
    if (!size || size > (isIndex ? 262144 : 5242880) || total > 52428800)
      throw Error('Límite de 5 MB por foto y 50 MB en total.');
    if (local+30 > end || u32(local) !== 0x04034b50 || ![0,8].includes(method)) throw Error(invalid);
    const start = local + 30 + u16(local+26) + u16(local+28);
    if (start + length > u32(end+16)) throw Error(invalid);
    const data = new Uint8Array(size);
    if (method === 0) {
      if (length !== size) throw Error(invalid);
      data.set(new Uint8Array(bytes, start, size));
    } else {
      const reader = zip.slice(start,start+length).stream()
        .pipeThrough(new DecompressionStream('deflate-raw')).getReader();
      let offset = 0;
      while (true) {
        const part = await reader.read();
        if (part.done) break;
        if (offset + part.value.length > size) { await reader.cancel(); throw Error(invalid); }
        data.set(part.value,offset);
        offset += part.value.length;
      }
      if (offset !== size) throw Error(invalid);
    }
    if (isIndex) {
      for (const line of decode.decode(data).split(/\r?\n/)) {
        const [filename, products] = line.split(' — ');
        if (products) index.set(key(filename), products.split(', ').map(key));
      }
    } else {
      const type = /\.png$/i.test(name) ? 'image/png' : 'image/jpeg';
      photos.push({name, file: new File([data],name,{type}), products: []});
    }
  }
  if (!photos.length) throw Error('No hay fotos JPG o PNG en el ZIP.');
  for (const p of photos) p.products = index.get(key(p.name)) ?? [];
  return photos;
}
