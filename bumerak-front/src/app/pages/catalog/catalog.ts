import { Component, OnInit, ChangeDetectorRef, inject } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { ProductService, Product } from '../../services/product';

import { CartService } from '../../services/cart';
import { Auth } from '../../services/auth';
import { CurrencyPipe } from '@angular/common';
import { StoreService } from '../../services/store-service';

@Component({
  selector: 'app-catalog',
  standalone: true,
  imports: [RouterLink, CurrencyPipe],
  templateUrl: './catalog.html',
  styleUrl: './catalog.css'
})
export class CatalogComponent implements OnInit {
  // Inyecciones
  private route = inject(ActivatedRoute);
  private productService = inject(ProductService);
  private storeService = inject(StoreService);
  private cartService = inject(CartService);
  public authService = inject(Auth);
  private cdr = inject(ChangeDetectorRef);

  // Variables
  products: Product[] = [];
  storeId: number | null = null;
  storeName: string = 'Catálogo General';
  isUserMenuOpen: boolean = false; // <-- IMPORTANTE: La variable del menú

  ngOnInit(): void {
    this.route.params.subscribe(params => {
      if (params['id']) {
        this.storeId = Number(params['id']);
        this.loadStoreData(this.storeId);
      } else {
        this.storeId = null;
        this.storeName = 'Catálogo General';
        this.loadAllProducts();
      }
    });
  }

  loadStoreData(id: number) {
    this.storeService.getStoreById(id).subscribe({
      next: (store) => {
        this.storeName = store.name;
        this.cdr.detectChanges();
      }
    });

    this.productService.getProductsByStore(id).subscribe({
      next: (data: Product[]) => {
        this.products = data;
        this.cdr.detectChanges();
      }
    });
  }

  loadAllProducts() {
    this.productService.getProducts().subscribe({
      next: (data: Product[]) => {
        this.products = data;
        this.cdr.detectChanges();
      }
    });
  }

  // --- ESTA ES LA FUNCIÓN QUE FALTA ---
  toggleUserMenu(event: Event) {
    event.preventDefault();
    this.isUserMenuOpen = !this.isUserMenuOpen;
  }

  // --- ESTA ES LA OTRA FUNCIÓN ---
  onLogout() {
    this.authService.logout();
    this.isUserMenuOpen = false;
  }

  addToCart(product: Product) {
    if (this.authService.isLoggedIn()) {
      this.cartService.addItem(product.id, 1).subscribe({
        next: () => alert('Producto añadido al carrito')
      });
    } else {
      this.cartService.addToGuestCart(product);
      alert('Producto añadido (Invitado)');
    }
  }
}