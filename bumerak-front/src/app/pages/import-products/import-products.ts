import { apiBase } from '../../api-environment';
import { Component, inject, ChangeDetectorRef, OnInit } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router, RouterLink } from '@angular/router';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import * as XLSX from 'xlsx';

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
  previewData: any[] = [];
  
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
        // Seleccionamos la primera tienda por defecto si hay alguna
        if (this.stores.length > 0) {
          this.selectedStoreId = this.stores[0].id;
        }
        this.cdr.detectChanges();
      },
      error: (err) => console.error('Error cargando tiendas', err)
    });
  }

  onFileChange(event: any) {
    const target: DataTransfer = <DataTransfer>(event.target);
    if (target.files.length !== 1) return;

    const reader: FileReader = new FileReader();
    reader.onload = (e: any) => {
      const bstr: string = e.target.result;
      const wb: XLSX.WorkBook = XLSX.read(bstr, { type: 'binary' });
      const wsname: string = wb.SheetNames[0];
      const ws: XLSX.WorkSheet = wb.Sheets[wsname];
      
      const data = XLSX.utils.sheet_to_json(ws, { header: 1 });
      const rows = data.slice(1); // Quitamos la cabecera
      
      this.previewData = rows.map((row: any) => ({
        name: row[0],
        description: row[1],
        precio: row[2],
        stock: row[3],
        imageUrl: row[4] || ''
      }));

      this.cdr.detectChanges();
    };
    reader.readAsBinaryString(target.files[0]);
  }

  importProducts() {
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
      precio: Number(prod.precio) || 0,
      stock: Number(prod.stock) || 0,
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
