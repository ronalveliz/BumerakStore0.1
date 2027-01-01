import { Storefront } from '../../services/storefront';
import { Meta, Title } from '@angular/platform-browser';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { StorePricePipe } from '../../store-price.pipe';
import { Component, OnInit, ChangeDetectorRef, DestroyRef, inject } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { NgOptimizedImage } from '@angular/common';
import { ProductService, Product } from '../../services/product';

import { CartService } from '../../services/cart';
import { Auth } from '../../services/auth';
import { Store, StoreService } from '../../services/store-service';

@Component({
  selector: 'app-catalog',
  standalone: true,
  imports: [RouterLink, NgOptimizedImage, StorePricePipe],
  templateUrl: './catalog.html',
  styleUrls: ['./catalog.css', './storefront.css'],
})
export class CatalogComponent implements OnInit {
  private readonly router = inject(Router);
  private readonly title = inject(Title);
  private readonly meta = inject(Meta);
  private readonly destroyRef = inject(DestroyRef);
  private generation = 0;
  private readonly previousTitle = this.title.getTitle();
  private readonly previousDescription = this.meta.getTag('name="description"')?.content;
  readonly storefront = inject(Storefront);
  get page() { return this.storefront.current(); }
  coverFailed = false;
  isStore = false;
  pageError = '';

  ngOnDestroy() {
    this.generation++;
    this.storefront.current.set(null);
    this.title.setTitle(this.previousTitle);
    if (this.previousDescription === undefined) this.meta.removeTag('name="description"');
    else this.meta.updateTag({name:'description', content:this.previousDescription});
  }

  storeLink(id: number) {
    const slug = this.contactStores.get(id)?.slug;
    return slug ? ['/tienda', slug] : ['/store', id];
  }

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
    this.route.queryParamMap.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((params) => {
      this.search = params.get('q') || '';
      this.cdr.markForCheck();
    });
    this.route.params.pipe(takeUntilDestroyed(this.destroyRef)).subscribe(params => {
      const current = ++this.generation;
      this.whatsappUrl = null;
      this.storefront.current.set(null);
      this.coverFailed = false;
      this.pageError = '';
      this.products = [];
      this.storeId = null;
      this.isStore = !!(params['id'] || params['slug']);
      this.title.setTitle(this.isStore ? 'Tienda | Bumerak' : 'Catálogo | Bumerak');
      this.meta.updateTag({name:'description', content:'Descubre las tiendas y productos de Bumerak.'});
      if (!this.isStore) { this.loadAllProducts(); return; }
      const fail = () => {
        if (current !== this.generation) return;
        this.pageError = 'No se pudo abrir esta tienda. Comprueba el enlace o vuelve al catálogo.';
        this.title.setTitle('Tienda no disponible | Bumerak');
        this.cdr.markForCheck();
      };
      const request = params['slug'] ? this.storeService.publicPage(params['slug'])
        : this.storeService.getStoreById(Number(params['id']));
      request.subscribe({
        error: fail,
        next: store => {
          if (current !== this.generation) return;
          if (store.status !== 'ACTIVE') { fail(); return; }
          if (params['id'] && store.slug) {
            void this.router.navigate(['/tienda', store.slug], {replaceUrl:true, queryParamsHandling:'preserve', preserveFragment:true});
            return;
          }
          this.storefront.current.set(store);
          this.storeId = store.id;
          this.storeName = store.name;
          this.contactStores.set(store.id, store);
          this.title.setTitle(store.seoTitle?.trim() || store.name + ' | Bumerak');
          this.meta.updateTag({name:'description', content:store.seoDescription?.trim()
            || store.description?.trim().slice(0,180) || 'Explora el catálogo de ' + store.name + ' en Bumerak.'});
          this.whatsappUrl = this.contactUrl(store,
            `Hola, quisiera pedir un presupuesto a ${store.name}. He visto vuestra tienda en Bumerak.`);
          this.cdr.markForCheck();
          this.productService.getProductsByStore(store.id).subscribe({
            next: data => {
              if (current !== this.generation) return;
              this.products = data.filter(product => product.disponible);
              this.cdr.markForCheck();
            },
            error: fail
          });
        }
      });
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
