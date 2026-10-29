import { Component, OnInit, ChangeDetectorRef, inject } from '@angular/core';
import { CommonModule, CurrencyPipe } from '@angular/common';
import { RouterLink, Router } from '@angular/router'; // <-- Faltaba RouterLink
import { CartService } from '../../services/cart';

@Component({
  imports: [CurrencyPipe, CommonModule, RouterLink], // <-- Añadido RouterLink
  selector: 'app-cart',
  standalone: true,
  styleUrl: './cart.css',
  templateUrl: './cart.html',
})
export class CartComponent implements OnInit {
  // Inyectamos con inject()
  private cartService = inject(CartService);
  private cdr = inject(ChangeDetectorRef);
  private router = inject(Router);

  cart: any = { items: [] };

  ngOnInit(): void {
    this.loadCart();
  }

  loadCart() {
    this.cartService.getCart().subscribe({
      next: (data) => {
        this.cart = data;
        this.cdr.detectChanges();
      },
      error: (err) => {
        console.error(err);
        if (err.status === 403) this.router.navigate(['/login']);
      }
    });
  }

  checkout() {
    this.cartService.checkout().subscribe({
      next: () => {
        alert('¡Pedido realizado con éxito!');
        this.loadCart();
      },
      error: (err) => {
        console.error(err);
        alert('Error al realizar el pedido: ' + (err.error?.message || 'Revisa tu carrito'));
      }
    });
  }
}