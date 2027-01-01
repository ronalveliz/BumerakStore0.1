import type { Product } from '../../services/product';
import { apiBase } from '../../api-environment';
import { Component, inject, ChangeDetectorRef, OnInit } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import * as XLSX from 'xlsx';

import { firstValueFrom } from 'rxjs';
import { matchPhoto, readPhotos, type Photo } from './import-products-photos';
import { columns, parseProducts } from './import-products-sheet';

@Component({
  selector: 'app-import-products',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './import-products.html',
  styleUrl: './import-products.css'
})
export class ImportProductsComponent implements OnInit {
  private http = inject(HttpClient);
  private router = inject(Router);
  private cdr = inject(ChangeDetectorRef);

  isProcessing = false;
  previewData: ReturnType<typeof parseProducts> = [];
  fileError = '';
  reading = false;
  photos: (Photo & {url:string})[] = [];
  choices: string[] = [];
  completed = 0;
  zipError = '';
  uploadError = '';

  repair = false;
  existingIds: number[] = [];
  savedPhotos = 0;

  resetMode(repair: boolean) {
    this.clearPhotos();
    this.previewData = [];
    this.existingIds = [];
    this.completed = this.savedPhotos = 0;
    this.fileError = '';
    this.repair = repair;
  }

  async loadMissing() {
    if (!this.selectedStoreId || this.reading || this.isProcessing) return;
    this.resetMode(true);
    this.reading = true;
    const storeId = this.selectedStoreId;
    try {
      const products = await firstValueFrom(this.http.get<Product[]>(`${apiBase}/products/store/${storeId}`));
      const rows = products.filter(x => x.storeId === storeId && !x.imageUrl?.trim());
      this.existingIds = rows.map(x => x.id);
      this.previewData = rows.map(x => ({name:x.name, description:x.description ?? '', precio:x.precio, stock:x.stock, imageUrl:''}));
      if (!rows.length) this.fileError = 'Esta tienda no tiene productos sin foto.';
    } catch {
      this.fileError = 'No se pudieron consultar los productos de la tienda.';
    } finally {
      this.reading = false;
      if (!this.destroyed) this.cdr.detectChanges();
    }
  }

  get matched() {
    return this.choices.filter(Boolean).length;
  }

  photoUrl(name: string) {
    return this.photos.find(p => p.name === name)?.url;
  }

  clearPhotos() {
    for (const p of this.photos) URL.revokeObjectURL(p.url);
    this.photos = [];
    this.choices = [];
    this.zipError = '';
    this.uploadError = '';
  }

  private destroyed = false;

  ngOnDestroy() {
    this.destroyed = true;
    this.clearPhotos();
  }

  async onZip(event: Event) {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    if (!file || this.reading || this.isProcessing || this.completed) return;
    this.clearPhotos();
    this.reading = true;
    try {
      const photos = await readPhotos(file);
      if (this.destroyed) return;
      this.photos = photos.map(p => ({...p, url: URL.createObjectURL(p.file)}));
      this.choices = this.previewData.map(row => row.imageUrl ? '' : matchPhoto(row.name, photos)?.name ?? '');
    } catch (e) {
      this.zipError = e instanceof Error ? e.message : 'No se pudo leer el ZIP.';
      input.value = '';
    } finally {
      this.reading = false;
      if (!this.destroyed) this.cdr.detectChanges();
    }
  }

  private async uploadRows(storeId: number, headers: {Authorization:string}) {
    this.uploadError = '';
    try {
      while (this.completed < this.previewData.length) {
        const row = this.previewData[this.completed];
        const photo = this.photos.find(p => p.name === this.choices[this.completed]);
        if (this.repair && !photo) {
          this.completed++;
          continue;
        }
        const form = new FormData();
        form.append('name', row.name);
        if (!this.repair) {
        form.append('description', row.description);
        form.append('precio', String(row.precio));
        form.append('stock', String(row.stock));
        }
        form.append('storeId', String(storeId));
        if (photo) form.append('file', photo.file);
        else if (row.imageUrl) form.append('imageUrl', row.imageUrl);
        if (this.repair) {
          const id = this.existingIds[this.completed];
          const updated = await firstValueFrom(this.http.post<Product>(`${apiBase}/products/${id}/missing-photo`, form, {headers}));
          if (updated.id !== id || !updated.imageUrl) throw Error('Foto sin confirmar');
          this.savedPhotos++;
        } else {
          await firstValueFrom(this.http.post(`${apiBase}/products/upload`, form, {headers}));
        }
        if (this.destroyed) return;
        this.completed++;
        if (!this.destroyed) this.cdr.detectChanges();
      }
      if (this.repair) {
        alert('Fotos guardadas: ' + this.savedPhotos + '. Sin asignar: ' + (this.completed - this.savedPhotos));
        this.router.navigate(['/store',storeId]);
        return;
      }
      alert('Se importaron ' + this.completed + ' productos.');
      this.router.navigate(['/profile']);
    } catch (e: any) {
      this.uploadError = 'Se detuvo en ' + this.previewData[this.completed]?.name + '. ' +
        (e.error?.message || 'Revisa la conexión y comprueba si el producto ya se guardó antes de reintentar.');
    } finally {
      this.isProcessing = false;
      if (!this.destroyed) this.cdr.detectChanges();
    }
  }
  
  // NUEVO: Lista de tiendas y tienda seleccionada
  stores: any[] = [];
  selectedStoreId: number | null = null;

  get currencyCode(): string | undefined {
    return this.stores.find(store => store.id === this.selectedStoreId)?.currencyCode;
  }

  ngOnInit() {
    // Cargamos TODAS las tiendas (solo el Admin puede hacer esto)
    this.http.get<any[]>(`${apiBase}/admin/stores`).subscribe({
      next: (data) => {
        this.stores = data;
        if (!this.destroyed) this.cdr.detectChanges();
      },
      error: (err) => console.error('Error cargando tiendas', err)
    });
  }

  downloadTemplate() {
    const book = XLSX.utils.book_new();
    const sheet = XLSX.utils.aoa_to_sheet([columns]);
    sheet['!cols'] = [37, 65, 16, 12, 55].map(wch => ({wch}));
    XLSX.utils.book_append_sheet(book, sheet, 'Productos');
    const guide = XLSX.utils.aoa_to_sheet([
      ['Campo', 'Cómo rellenar la hoja Productos'],
      ['Productos', 'Mantén el orden de las columnas. Añade un producto por fila desde la fila 2.'],
      ['Nombre', 'Obligatorio. Máximo de 255 caracteres.'],
      ['Descripción', 'Opcional. Hasta 1000 caracteres. Incluye tallas y código si corresponde.'],
      ['Precio', 'Número positivo sin símbolo de moneda. Se usa la moneda de la tienda.'],
      ['Stock', 'Cantidad entera desde cero.'],
      ['Imagen URL', 'Opcional. Usa una URL pública HTTPS o deja la celda vacía para usar el ZIP.'],
      ['ZIP', 'Nombra la foto como el producto. Ejemplo: Anillo Luna.jpg. Puedes cambiarla en la vista previa.'],
      [], columns, ['Anillo Luna', 'Talla 7', 39.9, 4, '']
    ]);
    guide['!cols'] = [22, 90, 14, 12, 35].map(wch => ({wch}));
    XLSX.utils.book_append_sheet(book, guide, 'Guía');
    XLSX.writeFile(book, 'Plantilla_BumerakStore.xlsx');
  }

  async onFileChange(event: Event) {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    if (!file || this.reading || this.isProcessing || this.completed) return;
    this.clearPhotos();
    this.previewData = [];
    this.fileError = '';
    this.reading = true;
    try {
      const book = XLSX.read(await file.arrayBuffer(), { type: 'array', sheets: 0 });
      const sheet = book.Sheets[book.SheetNames[0]];
      const rows = XLSX.utils.sheet_to_json<unknown[]>(sheet, {header: 1, blankrows: true, defval: null});
      this.previewData = parseProducts(rows);
    } catch (error) {
      this.fileError = error instanceof Error ? error.message : 'No se pudo leer el archivo Excel.';
      input.value = '';
    } finally {
      this.reading = false;
      if (!this.destroyed) this.cdr.detectChanges();
    }
  }

  importProducts() {
    if (this.isProcessing || this.reading || this.zipError) return;
    // Validamos que haya tienda seleccionada y productos cargados
    if (this.previewData.length === 0 || !this.selectedStoreId) {
      alert('Por favor, selecciona una tienda y carga un archivo válido.');
      return;
    }
    
    if (this.repair && (!this.photos.length || !this.matched || this.existingIds.length !== this.previewData.length)) return;
    if (!this.repair && !this.matched && this.previewData.every(row => !row.imageUrl)
        && !confirm('Los productos se crearán sin imágenes. Si ya existen, cancela y usa «Completar fotos de productos existentes». ¿Crear productos sin fotos?')) return;
    this.isProcessing = true;
    const token = localStorage.getItem('token');
    
    if (this.photos.length) {
      void this.uploadRows(this.selectedStoreId, {Authorization: `Bearer ${token}`});
      return;
    }
    // Asignamos el storeId seleccionado a TODOS los productos
    const bulkData = this.previewData.map(prod => ({
      name: prod.name,
      description: prod.description,
      precio: prod.precio,
      stock: prod.stock,
      storeId: this.selectedStoreId, // <-- Usamos la tienda seleccionada
      categoryId: null,
      imageUrl: prod.imageUrl || null
    }));

    this.http.post(`${apiBase}/products/bulk`, bulkData, {
      headers: { 'Authorization': `Bearer ${token}` }
    }).subscribe({
      next: () => {
        alert(`¡Se han importado ${bulkData.length} productos con éxito en la tienda seleccionada!`);
        this.router.navigate(['/profile']);
      },
      error: (err) => {
        console.error(err);
        alert('Error al importar: ' + (err.error?.message || 'Revisa el archivo'));
        this.isProcessing = false;
      }
    });
  }
}
