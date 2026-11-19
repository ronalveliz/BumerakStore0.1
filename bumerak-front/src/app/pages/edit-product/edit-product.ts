import { Component, OnInit, inject, ChangeDetectorRef } from '@angular/core';
import { CatalogCurrency } from '../../services/catalog-currency';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { HttpClient } from '@angular/common/http';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { CommonModule } from '@angular/common';

@Component({
  selector: 'app-edit-product',
  standalone: true,
  imports: [ReactiveFormsModule, CommonModule, RouterLink],
  templateUrl: './edit-product.html',
  styleUrl: './edit-product.css',
})
export class EditProductComponent implements OnInit {
  readonly catalogCurrency = inject(CatalogCurrency);
  private fb = inject(FormBuilder);
  private http = inject(HttpClient);
  private route = inject(ActivatedRoute);
  private router = inject(Router);
  private cdr = inject(ChangeDetectorRef);

  productId: number | null = null;
  isProcessing = false;
  previewUrl: string | null = null;
  returnUrl = '/profile';

  editForm = this.fb.group({
    name: ['', Validators.required],
    description: [''],
    precio: [0, [Validators.required, Validators.min(0.1)]],
    stock: [1, [Validators.required, Validators.min(0)]],
    imageUrl: [''],
  });

  ngOnInit(): void {
    this.returnUrl =
      this.route.snapshot.queryParamMap.get('returnTo') === 'admin' ? '/admin' : '/profile';
    this.route.params.subscribe((params) => {
      if (params['id']) {
        this.productId = Number(params['id']);
        this.loadProduct();
      }
    });
  }

  loadProduct() {
    if (!this.productId) return;

    this.http.get<any>(`http://localhost:8080/api/products/${this.productId}`).subscribe({
      next: (prod) => {
        // Rellenamos el formulario con los datos que vienen del backend
        this.editForm.patchValue({
          name: prod.name,
          description: prod.description,
          precio: prod.precio,
          stock: prod.stock,
          imageUrl: prod.imageUrl || '',
        });

        // Si el producto tiene imagen, mostramos la previsualización
        if (prod.imageUrl) {
          this.previewUrl = prod.imageUrl.startsWith('http')
            ? prod.imageUrl
            : 'http://localhost:8080' + prod.imageUrl;
        }

        this.cdr.detectChanges(); // Forzamos la actualización de la vista
      },
      error: (err) => {
        console.error('Error cargando producto', err);
        alert('No se pudo cargar el producto para editar');
      },
    });
  }

  onSubmit() {
    if (this.editForm.invalid || !this.productId) return;
    this.isProcessing = true;

    const updateData = {
      name: this.editForm.value.name,
      description: this.editForm.value.description,
      precio: this.editForm.value.precio,
      stock: this.editForm.value.stock,
      imageUrl: this.editForm.value.imageUrl,
    };

    this.http.put(`http://localhost:8080/api/products/${this.productId}`, updateData).subscribe({
      next: () => {
        alert('Producto actualizado correctamente');
        this.router.navigate([this.returnUrl]);
      },
      error: (err) => {
        console.error(err);
        alert('Error al actualizar: ' + (err.error?.message || 'Revisa los datos'));
        this.isProcessing = false;
      },
    });
  }
}
