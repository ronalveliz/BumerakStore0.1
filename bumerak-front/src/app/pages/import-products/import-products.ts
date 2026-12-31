import { apiBase } from '../../api-environment';
import { Component, inject, ChangeDetectorRef, OnInit } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import * as XLSX from 'xlsx';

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
        this.cdr.detectChanges();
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
      ['Imagen URL', 'Opcional. Usa una URL pública HTTPS. Las fotos incrustadas no se importan.'],
      [], columns, ['Anillo Luna', 'Talla 7', 39.9, 4, '']
    ]);
    guide['!cols'] = [22, 90, 14, 12, 35].map(wch => ({wch}));
    XLSX.utils.book_append_sheet(book, guide, 'Guía');
    XLSX.writeFile(book, 'Plantilla_BumerakStore.xlsx');
  }

  async onFileChange(event: Event) {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    if (!file || this.reading || this.isProcessing) return;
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
      this.cdr.detectChanges();
    }
  }

  importProducts() {
    if (this.isProcessing || this.reading) return;
    // Validamos que haya tienda seleccionada y productos cargados
    if (this.previewData.length === 0 || !this.selectedStoreId) {
      alert('Por favor, selecciona una tienda y carga un archivo válido.');
      return;
    }
    
    this.isProcessing = true;
    const token = localStorage.getItem('token');
    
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
