import { StorePricePipe } from '../../store-price.pipe';
import { Component, OnInit, ChangeDetectorRef, inject, signal } from '@angular/core';
import { CartService } from '../../services/cart';
import { GuestPayment } from '../../services/guest-payment';
import { Auth } from '../../services/auth';
import { CommonModule } from '@angular/common';
import { FormControl, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink, Router } from '@angular/router';

@Component({
  selector: 'app-cart',
  standalone: true,
  imports: [StorePricePipe, CommonModule, FormsModule, ReactiveFormsModule, RouterLink],
  templateUrl: './cart.html',
  styleUrl: './cart.css',
})
export class CartComponent implements OnInit {
  private cartService = inject(CartService);
  private guestPayment = inject(GuestPayment);
  private authService = inject(Auth);
  private router = inject(Router);
  private cdr = inject(ChangeDetectorRef);

  cart: any = { items: [], total: 0 };
  isGuest: boolean = false;
  destinationCountryCode = '';
  address = '';
  phone = '';
  submitting = signal(false);
  private checkoutKey = '';
  readonly sendingProforma = signal(false);
  readonly proformaMessage = signal('');
  readonly proformaFailed = signal(false);
  readonly proformaEmail = new FormControl('', {
    nonNullable: true,
    validators: [Validators.required, Validators.email, Validators.maxLength(254)],
  });

  sendProforma() {
    if (this.sendingProforma() || !this.cart.items.length || (this.isGuest && this.proformaEmail.invalid)) return;
    this.sendingProforma.set(true);
    this.proformaMessage.set('');
    this.proformaFailed.set(false);
    const request = this.isGuest
      ? this.cartService.sendGuestProforma(this.proformaEmail.value, this.cartService.getGuestCart())
      : this.cartService.sendProforma();
    request.subscribe({
      next: () => {
        this.proformaMessage.set(this.isGuest
          ? 'Enviamos la proforma al correo indicado.'
          : 'Enviamos la proforma al correo de tu cuenta.');
        this.sendingProforma.set(false);
      },
      error: err => {
        this.proformaFailed.set(true);
        this.proformaMessage.set(err.error?.message || 'No se pudo enviar la proforma. Inténtalo de nuevo.');
        this.sendingProforma.set(false);
      },
    });
  }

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
        currencyCode: guestCart.every(item => item.currencyCode === guestCart[0]?.currencyCode)
          ? guestCart[0]?.currencyCode : null,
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
      const destination = this.destinationCountryCode.trim().toUpperCase();
      if (!/^[A-Z]{2}$/.test(destination)) {
        alert('Introduce el código de dos letras del país de entrega.');
        return;
      }
      if (this.submitting()) return;
      if (!this.address.trim() || !/^[+]?[0-9][0-9 ()-]{5,23}[0-9]$/.test(this.phone.trim())) {
        alert('Indica la dirección de entrega y un teléfono válido.'); return;
      }
      this.checkoutKey ||= crypto.randomUUID();
      this.submitting.set(true);
      this.cartService.checkout(destination, this.address.trim(), this.phone.trim(), this.checkoutKey).subscribe({
        next: () => this.router.navigate(['/my-orders']),
        error: (err: any) => { this.submitting.set(false); alert(err.error?.message || 'Comprueba Mis pedidos antes de volver a intentarlo.'); },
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
