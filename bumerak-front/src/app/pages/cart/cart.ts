import { Component, OnInit, ChangeDetectorRef, inject } from '@angular/core';
import { CatalogCurrency } from '../../services/catalog-currency';
import { CartService } from '../../services/cart';
import { GuestPayment } from '../../services/guest-payment';
import { Auth } from '../../services/auth';
import { CurrencyPipe, CommonModule } from '@angular/common';
import { RouterLink, Router } from '@angular/router';

@Component({
  selector: 'app-cart',
  standalone: true,
  imports: [CurrencyPipe, CommonModule, RouterLink],
  templateUrl: './cart.html',
  styleUrl: './cart.css',
})
export class CartComponent implements OnInit {
  readonly catalogCurrency = inject(CatalogCurrency);
  private cartService = inject(CartService);
  private guestPayment = inject(GuestPayment);
  private authService = inject(Auth);
  private router = inject(Router);
  private cdr = inject(ChangeDetectorRef);

  cart: any = { items: [], total: 0 };
  isGuest: boolean = false;

  get hasPendingGuestPayment(): boolean {
    return this.isGuest && this.guestPayment.session?.receipt?.orders.some(order => order.status === 'PENDING') === true;
  }

  ngOnInit(): void {
    this.isGuest = !this.authService.isLoggedIn();
    this.loadCart();
  }

  loadCart() {
    if (this.isGuest) {
      // Invitado: leemos del localStorage
      const guestCart = this.cartService.getGuestCart();
      this.cartService.syncGuestCount();
      this.cart = {
        items: guestCart,
        total: guestCart.reduce((acc, item) => acc + item.precio * item.cantidad, 0),
      };
      this.cdr.detectChanges();
    } else {
      // Logueado: leemos del backend
      this.cartService.getCart().subscribe({
        next: (data: any) => {
          this.cart = data;
          this.cdr.detectChanges();
        },
        error: (err: any) => {
          if (err.status === 403) this.router.navigate(['/login']);
        },
      });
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
        error: (err: any) => alert('Error: ' + (err.error?.message || 'Revisa tu carrito')),
      });
    }
  }

  increaseQty(productId: number) {
    const item = this.cart.items.find((i: any) => i.productId === productId);
    if (!item) return;

    const newQty = item.cantidad + 1;

    if (this.isGuest) {
      // LÓGICA PARA INVITADO: Solo modificamos el localStorage
      const cart = this.cartService.getGuestCart();
      const guestItem = cart.find((i) => i.productId === productId);
      if (guestItem) {
        guestItem.cantidad = newQty;
        localStorage.setItem('guestCart', JSON.stringify(cart));
        this.loadCart(); // Recargamos la vista
      }
    } else {
      // LÓGICA PARA LOGUEADO: Llamamos al backend
      this.cartService.updateItemQuantity(productId, newQty).subscribe({
        next: () => this.loadCart(),
        error: (err) => alert('Error al actualizar cantidad'),
      });
    }
  }

  decreaseQty(productId: number) {
    const item = this.cart.items.find((i: any) => i.productId === productId);
    if (!item) return;

    const newQty = item.cantidad - 1;

    if (newQty <= 0) {
      this.removeItem(productId); // Si llega a 0, lo borramos
      return;
    }

    if (this.isGuest) {
      // LÓGICA PARA INVITADO
      const cart = this.cartService.getGuestCart();
      const guestItem = cart.find((i) => i.productId === productId);
      if (guestItem) {
        guestItem.cantidad = newQty;
        localStorage.setItem('guestCart', JSON.stringify(cart));
        this.loadCart();
      }
    } else {
      // LÓGICA PARA LOGUEADO
      this.cartService.updateItemQuantity(productId, newQty).subscribe({
        next: () => this.loadCart(),
        error: (err) => alert('Error al actualizar cantidad'),
      });
    }
  }

  removeItem(productId: number) {
    if (this.isGuest) {
      // LÓGICA PARA INVITADO
      this.cartService.removeGuestItem(productId);
      this.loadCart();
    } else {
      // LÓGICA PARA LOGUEADO (si tuviéramos endpoint de borrar)
      alert('Para eliminar productos, contacta con soporte (o implementa el endpoint DELETE).');
    }
  }
}
