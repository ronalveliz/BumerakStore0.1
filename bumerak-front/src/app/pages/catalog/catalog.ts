import { Component, OnInit, ChangeDetectorRef, inject } from '@angular/core';
import { CatalogCurrency } from '../../services/catalog-currency';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { ProductService, Product } from '../../services/product';

import { CartService } from '../../services/cart';
import { Auth } from '../../services/auth';
import { CurrencyPipe } from '@angular/common';
import { Store, StoreService } from '../../services/store-service';

@Component({
  selector: 'app-catalog',
  standalone: true,
  imports: [RouterLink, CurrencyPipe],
  templateUrl: './catalog.html',
  styleUrl: './catalog.css',
})
export class CatalogComponent implements OnInit {
  readonly catalogCurrency = inject(CatalogCurrency);
  // Inyecciones
  private route = inject(ActivatedRoute);
  private productService = inject(ProductService);
  private storeService = inject(StoreService);
  private cartService = inject(CartService);
  public authService = inject(Auth);
  private cdr = inject(ChangeDetectorRef);

  // Variables
  products: Product[] = [];
  search = '';
  feedback = '';
  addingId: number | null = null;
  get filteredProducts() {
    return this.products.filter((product) =>
      `${product.name} ${product.description || ''}`
        .toLocaleLowerCase()
        .includes(this.search.toLocaleLowerCase()),
    );
  }
  whatsappUrl: string | null = null;
  private contactStores = new Map<number, Store>();

  private contactUrl(store: Store, message: string): string | null {
    const number = (store.whatsappNumber || '').replace(/^\+/, '');
    return /^[1-9][0-9]{7,14}$/.test(number)
      ? `https://wa.me/${number}?text=${encodeURIComponent(message)}`
      : null;
  }

  productWhatsappUrl(product: Product): string | null {
    const store = this.contactStores.get(product.storeId);
    return store ? this.contactUrl(store,
      `Hola, quisiera pedir un presupuesto para ${product.name} (referencia ${product.id}) de ${store.name}, que he visto en Bumerak.`) : null;
  }

  private loadProductContacts(products: Product[]) {
    for (const id of new Set(products.map(product => product.storeId))) {
      if (this.contactStores.has(id)) continue;
      this.storeService.getStoreById(id).subscribe({
        next: (store) => {
          this.contactStores.set(id, store);
          this.cdr.markForCheck();
        },
        error: () => { /* The catalog remains usable if contact details cannot be loaded. */ }
      });
    }
  }
  storeId: number | null = null;
  storeName: string = 'Catálogo General';
  isUserMenuOpen: boolean = false; // <-- IMPORTANTE: La variable del menú

  ngOnInit(): void {
    this.route.queryParamMap.subscribe((params) => {
      this.search = params.get('q') || '';
      this.cdr.markForCheck();
    });
    this.route.params.subscribe((params) => {
      this.whatsappUrl = null;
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
        if (this.storeId !== id) return;
        this.storeName = store.name;
        this.contactStores.set(id, store);
        this.whatsappUrl = this.contactUrl(store,
          `Hola, quisiera pedir un presupuesto a ${store.name}. He visto vuestra tienda en Bumerak.`);
        this.cdr.detectChanges();
      },
    });

    this.productService.getProductsByStore(id).subscribe({
      next: (data: Product[]) => {
        this.products = data;
        this.loadProductContacts(data);
        this.cdr.detectChanges();
      },
    });
  }

  loadAllProducts() {
    this.productService.getProducts().subscribe({
      next: (data: Product[]) => {
        this.products = data;
        this.loadProductContacts(data);
        this.cdr.detectChanges();
      },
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
    if (product.stock <= 0 || this.addingId !== null) return;
    if (this.authService.isLoggedIn()) {
      this.addingId = product.id;
      this.cartService.addItem(product.id, 1).subscribe({
        next: () => {
          this.addingId = null;
          this.feedback = `${product.name} añadido al carrito.`;
          this.cdr.markForCheck();
        },
        error: () => {
          this.addingId = null;
          this.feedback = 'No se pudo añadir el producto. Vuelve a intentarlo.';
          this.cdr.markForCheck();
        },
      });
    } else {
      this.cartService.addToGuestCart(product);
      this.feedback = `${product.name} añadido al carrito.`;
    }
  }
}
