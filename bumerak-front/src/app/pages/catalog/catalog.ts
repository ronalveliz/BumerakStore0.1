import { Component, OnInit, ChangeDetectorRef, inject } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { ProductService, Product } from '../../services/product';

import { CartService } from '../../services/cart';
import { Auth } from '../../services/auth';
import { CurrencyPipe } from '@angular/common';
import { StoreService } from '../../services/store-service';
import { Observable } from 'rxjs';

@Component({
  selector: 'app-catalog',
  standalone: true,
  imports: [RouterLink, CurrencyPipe],
  templateUrl: './catalog.html',
  styleUrl: './catalog.css'
})
export class CatalogComponent implements OnInit {
  private route = inject(ActivatedRoute);
  private productService = inject(ProductService);
  private storeService = inject(StoreService);
  private cartService = inject(CartService);
  public authService = inject(Auth);
  private cdr = inject(ChangeDetectorRef);

  products: Product[] = [];
  storeId: number | null = null;
  storeName: string = 'Catálogo General';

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
    // 1. Nombre de la tienda
    this.storeService.getStoreById(id).subscribe({
      next: (store) => {
        this.storeName = store.name;
        this.cdr.detectChanges();
      }
    });

    // 2. Productos de la tienda
    this.productService.getProductsByStore(id).subscribe({
      next: (data: Product[]) => { // Le ponemos el tipo Product[] para que no falle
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

  addToCart(product: Product) {
    if (this.authService.isLoggedIn()) {
      // AÑADIMOS EL SEGUNDO ARGUMENTO: 1 (cantidad por defecto)
      this.cartService.addItem(product.id, 1).subscribe({
        next: () => alert('Producto añadido al carrito'),
        error: (err: any) => alert('Error: ' + (err.error?.message || 'No se pudo añadir'))
      });
    } else {
      // Invitado
      this.cartService.addToGuestCart(product);
      alert('Producto añadido (Invitado)');
    }
  }

  onLogout() {
    this.authService.logout();
  }
}