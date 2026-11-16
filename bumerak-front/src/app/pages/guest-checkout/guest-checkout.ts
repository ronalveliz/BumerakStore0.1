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
  isProcessing = false; // <-- Añade esto en la clase
  // ... y en confirmOrder() ...
  

  checkoutForm = this.fb.group({
    guestEmail: ['', [Validators.required, Validators.email]]
  });

  get total(): number {
    return this.guestCart.reduce((acc, item) => acc + (item.precio * item.cantidad), 0);
  }

  confirmOrder() {
    this.isProcessing = true;
    if (this.checkoutForm.invalid || this.guestCart.length === 0) return;

    const guestEmail = this.checkoutForm.value.guestEmail;
    const ordersByStore: { [key: number]: any[] } = {};

    // 1. Agrupamos los productos por el storeId REAL de cada uno
    this.guestCart.forEach(item => {
      if (!ordersByStore[item.storeId]) {
        ordersByStore[item.storeId] = [];
      }
      ordersByStore[item.storeId].push({
        productId: item.productId,
        cantidad: item.cantidad
      });
    });

    // 2. Preparamos las peticiones (una por cada tienda distinta)
    const requests = Object.keys(ordersByStore).map(storeId => {
      const orderData = {
        guestEmail: guestEmail,
        storeId: Number(storeId),
        items: ordersByStore[Number(storeId)]
      };
      return this.http.post('http://localhost:8080/api/orders/guest', orderData);
    });

    // 3. Usamos forkJoin para enviarlas todas a la vez
    import('rxjs').then(({ forkJoin }) => {
      forkJoin(requests).subscribe({
        next: (responses: any[]) => {
          // Tomamos el ID del primer pedido creado para ir a pagar
          const firstOrderId = responses[0].id;
          alert('¡Pedido realizado con éxito! Redirigiendo al pago...');
          this.cartService.clearGuestCart();
          this.router.navigate(['/payment', firstOrderId]);
        },
        error: (err: any) => {
          console.error(err);
          alert('Error: ' + (err.error?.message || 'No se pudo procesar el pedido'));
        }
      });
    });
  }
}