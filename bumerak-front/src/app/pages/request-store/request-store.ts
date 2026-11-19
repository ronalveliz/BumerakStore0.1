import { Component, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';

import { Router } from '@angular/router';
import { CommonModule } from '@angular/common';
import { StoreService } from '../../services/store-service';

@Component({
  selector: 'app-request-store',
  standalone: true,
  imports: [ReactiveFormsModule, CommonModule],
  templateUrl: './request-store.html',
  styleUrl: './request-store.css'
})
export class RequestStoreComponent {
  private fb = inject(FormBuilder);
  private storeService = inject(StoreService);
  private router = inject(Router);

  storeForm = this.fb.group({
    name: ['', Validators.required],
    description: ['', Validators.required],
    imageUrl: [''],
    whatsappNumber: ['', Validators.pattern(/^[+]?[1-9][0-9]{7,14}$/)]
  });

  onSubmit() {
    if (this.storeForm.invalid) return;

    this.storeService.requestStore(this.storeForm.value as any).subscribe({
      next: () => {
        alert('Solicitud enviada. Espera a que el Admin la apruebe.');
        this.router.navigate(['/my-store']);
      },
      error: (err) => alert('Error al solicitar la tienda: ' + err.error?.message)
    });
  }
}