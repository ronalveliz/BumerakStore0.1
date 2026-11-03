import { Component, OnInit, ChangeDetectorRef, inject } from '@angular/core';
import { CartService } from '../../services/cart';
import { Auth } from '../../services/auth';
import { CurrencyPipe, CommonModule } from '@angular/common';
import { RouterLink, Router } from '@angular/router';

@Component({
  selector: 'app-cart',
  standalone: true,
  imports: [CurrencyPipe, CommonModule, RouterLink],
  templateUrl: './cart.html',
  styleUrl: './cart.css'
})
export class CartComponent implements OnInit {
  private cartService = inject(CartService);
  private authService = inject(Auth);
  private router = inject(Router);
  private cdr = inject(ChangeDetectorRef);

  cart: any = { items: [], total: 0 };
  isGuest: boolean = false;

  ngOnInit(): void {
    this.isGuest = !this.authService.isLoggedIn();
    this.loadCart();
  }

  loadCart() {
    if (this.isGuest) {
      // Si es invitado, leemos del localStorage
      const guestCart = this.cartService.getGuestCart();
      this.cart = {
        items: guestCart,
        total: guestCart.reduce((acc, item) => acc + (item.precio * item.cantidad), 0)
      };
      this.cdr.detectChanges();
    } else {
      // Si está logueado, llamamos a la API normal
      this.cartService.getCart().subscribe({
        next: (data: any) => {
          this.cart = data;
          this.cdr.detectChanges();
        },
        error: (err: any) => {
          if (err.status === 403) this.router.navigate(['/login']);
        }
      });
    }
  }

  removeItem(productId: number) {
    if (this.isGuest) {
      this.cartService.removeGuestItem(productId);
      this.loadCart(); // Recargamos la vista
    } else {
      // Si tuvieras endpoint de borrar en el backend, lo llamarías aquí
      alert('Para eliminar productos, contacta con soporte (o implementa el endpoint DELETE).');
    }
  }

    checkout() {
    if (this.isGuest) {
      // Si es invitado, lo mandamos al checkout de invitados (lo haremos luego)
      this.router.navigate(['/guest-checkout']);
    } else {
      this.cartService.checkout().subscribe({
        next: (orderResponse: any) => {
          // Capturamos el ID del pedido que nos devuelve el backend
          const orderId = orderResponse.id; 
          alert('Pedido creado. Redirigiendo al pago...');
          // Lo enviamos a la pasarela de pago con el ID del pedido
          this.router.navigate(['/payment', orderId]); 
        },
        error: (err: any) => alert('Error: ' + (err.error?.message || 'Revisa tu carrito'))
      });
    }
  }
}