import { Component, OnInit, ChangeDetectorRef, inject } from '@angular/core';
import { ProductService, Product } from '../../services/product';

import { Auth } from '../../services/auth';
import { RouterLink } from '@angular/router';
import { CurrencyPipe } from '@angular/common';
import { CartService } from '../../services/cart';

@Component({
  selector: 'app-catalog',
  standalone: true,
  imports: [RouterLink, CurrencyPipe],
  templateUrl: './catalog.html',
  styleUrl: './catalog.css'
})
export class CatalogComponent implements OnInit {
  // Inyectamos con inject()
  private productService = inject(ProductService);
  private cartService = inject(CartService);
  public authService = inject(Auth); // public para el HTML
  private cdr = inject(ChangeDetectorRef);

  products: Product[] = [];

  ngOnInit(): void {
    this.productService.getProducts().subscribe({
      next: (data) => {
        this.products = data;
        this.cdr.detectChanges();
      },
      error: (err) => console.error(err)
    });
  }

  addToCart(productId: number) {
    this.cartService.addItem(productId, 1).subscribe({
      next: () => {
        alert('Añadido al carrito');
        this.cdr.detectChanges();
      },
      error: (err) => alert('Error: ' + (err.error?.message || 'Debes iniciar sesión'))
    });
  }

  onLogout() {
    this.authService.logout();
  }
}