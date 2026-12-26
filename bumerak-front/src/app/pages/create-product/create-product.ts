import { apiBase } from '../../api-environment';
import { Component, inject, OnInit, ChangeDetectorRef } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { HttpClient } from '@angular/common/http';
import { Router, RouterLink } from '@angular/router';
import { CommonModule } from '@angular/common';

@Component({
  selector: 'app-create-product',
  standalone: true,
  imports: [ReactiveFormsModule, CommonModule, RouterLink],
  templateUrl: './create-product.html',
  styleUrl: './create-product.css'
})
export class CreateProductComponent implements OnInit {
  private fb = inject(FormBuilder);
  private http = inject(HttpClient);
  private router = inject(Router);
  private cdr = inject(ChangeDetectorRef);

  selectedFile: File | null = null;
  previewUrl: string | null = null;
  stores: any[] = []; // <-- Aquí guardaremos las tiendas del usuario

  productForm = this.fb.group({
    name: ['', Validators.required],
    description: [''],
    precio: [0, [Validators.required, Validators.min(0.1)]],
    stock: [1, [Validators.required, Validators.min(1)]],
    storeId: this.fb.control<number | null>(null, Validators.required),
    imageUrl: ['']
  });

  get currencyCode(): string | undefined {
    return this.stores.find(store => store.id === this.productForm.controls.storeId.value)?.currencyCode;
  }

  ngOnInit() {
    // Cargamos las tiendas del usuario logueado
    this.http.get<any[]>(`${apiBase}/stores/my-stores`).subscribe({
      next: (data) => {
        this.stores = data;
        if (this.stores.length > 0) {
          // Seleccionamos la primera tienda por defecto
          this.productForm.patchValue({ storeId: this.stores[0].id });
        }
        this.cdr.detectChanges();
      },
      error: (err) => console.error('Error cargando tiendas', err)
    });
  }

  onFileSelected(event: any) {
    const file = event.target.files[0];
    if (file) {
      this.selectedFile = file;
      const reader = new FileReader();
      reader.onload = () => this.previewUrl = reader.result as string;
      reader.readAsDataURL(file);
    }
  }
  onSubmit() {
    // 1. Validación estricta
    if (this.productForm.invalid) {
      alert('Por favor, rellena todos los campos obligatorios (especialmente el nombre).');
      return;
    }

    const formData = new FormData();
    
    // 2. Usamos String() para asegurarnos de que se envía como texto y no como nulo
    formData.append('name', this.productForm.value.name || 'Producto sin nombre'); 
    formData.append('description', this.productForm.value.description || '');
    formData.append('precio', String(this.productForm.value.precio || 0));
    formData.append('stock', String(this.productForm.value.stock || 0));
    formData.append('storeId', String(this.productForm.value.storeId));
    
    if (this.selectedFile) {
      formData.append('file', this.selectedFile);
    } else if (this.productForm.value.imageUrl) {
      formData.append('imageUrl', this.productForm.value.imageUrl);
    }

    const token = localStorage.getItem('token');

    this.http.post(`${apiBase}/products/upload`, formData, {
      headers: { 'Authorization': `Bearer ${token}` }
    }).subscribe({
      next: () => {
        alert('Producto creado con éxito');
        this.router.navigate(['/catalog']);
      },
      error: (err) => {
        console.error(err);
        alert('Error: ' + (err.error?.message || 'No se pudo crear el producto'));
      }
    });
  }
}
