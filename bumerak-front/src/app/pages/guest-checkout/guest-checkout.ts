import { Component, inject, ChangeDetectorRef } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { CommonModule } from '@angular/common';
import { CartService } from '../../services/cart';

@Component({
  selector: 'app-guest-checkout',
  standalone: true,
  imports: [ReactiveFormsModule, CommonModule],
  templateUrl: './guest-checkout.html',
  styleUrl: './guest-checkout.css'
})
export class GuestCheckoutComponent {
  private fb = inject(FormBuilder);
  private http = inject(HttpClient);
  private router = inject(Router);
  private cartService = inject(CartService);

  guestCart: any[] = this.cartService.getGuestCart();

  checkoutForm = this.fb.group({
    guestEmail: ['', [Validators.required, Validators.email]]
  });

  get total(): number {
    return this.guestCart.reduce((acc, item) => acc + (item.precio * item.cantidad), 0);
  }

  confirmOrder() {
    if (this.checkoutForm.invalid || this.guestCart.length === 0) return;

    // IMPORTANTE: Todos los productos deben ser de la misma tienda.
    // Para simplificar, asumimos que el primer producto define la tienda.
    // En un caso real, habría que validarlo.
    const orderData = {
      guestEmail: this.checkoutForm.value.guestEmail,
      storeId: 1, // ⚠️ Aquí deberías obtener el ID de la tienda real del producto
      items: this.guestCart.map(item => ({
        productId: item.productId,
        cantidad: item.cantidad
      }))
    };

    this.http.post('http://localhost:8080/api/orders/guest', orderData).subscribe({
      next: () => {
        alert('¡Pedido realizado con éxito! Revisa tu correo.');
        this.cartService.clearGuestCart();
        this.router.navigate(['/catalog']);
      },
      error: (err) => alert('Error: ' + (err.error?.message || 'No se pudo procesar el pedido'))
    });
  }
}