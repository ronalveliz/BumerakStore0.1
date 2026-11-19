import { Component, OnInit, inject, ChangeDetectorRef } from '@angular/core';
import { CatalogCurrency } from '../../services/catalog-currency';
import { UserService, UserProfile } from '../../services/user';
import { Router, RouterLink } from '@angular/router';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { HttpClient } from '@angular/common/http';
import { Store, StoreService } from '../../services/store-service';

@Component({
  selector: 'app-profile',
  standalone: true,
  imports: [RouterLink, CommonModule, FormsModule],
  templateUrl: './profile.html',
  styleUrl: './profile.css'
})
export class ProfileComponent implements OnInit {
  readonly catalogCurrency = inject(CatalogCurrency);
  private userService = inject(UserService);
  private storeService = inject(StoreService);
  private http = inject(HttpClient);
  private cdr = inject(ChangeDetectorRef);
  private router = inject(Router);

  profile: UserProfile | null = null;
  myStores: Store[] = [];
  whatsappDrafts: Record<number, string> = {};
  whatsappMessages: Record<number, string> = {};
  savingWhatsapp: Record<number, boolean> = {};

  saveWhatsapp(store: Store) {
    const number = (this.whatsappDrafts[store.id] || '').trim();
    if (number && !/^[+]?[1-9][0-9]{7,14}$/.test(number)) {
      this.whatsappMessages[store.id] = 'Usa el prefijo de país y entre 8 y 15 dígitos, sin espacios.';
      return;
    }
    this.savingWhatsapp[store.id] = true;
    this.storeService.updateWhatsapp(store.id, number).subscribe({
      next: (updated) => {
        store.whatsappNumber = updated.whatsappNumber;
        this.whatsappDrafts[store.id] = updated.whatsappNumber || '';
        this.whatsappMessages[store.id] = number ? 'WhatsApp guardado.' : 'Contacto de WhatsApp desactivado.';
        this.savingWhatsapp[store.id] = false;
        this.cdr.markForCheck();
      },
      error: () => {
        this.whatsappMessages[store.id] = 'No se pudo guardar el número de WhatsApp.';
        this.savingWhatsapp[store.id] = false;
        this.cdr.markForCheck();
      }
    });
  }
  myProducts: any[] = [];

  ngOnInit(): void {
    this.userService.getMyProfile().subscribe({
      next: (data) => {
        this.profile = data;
        // SIEMPRE cargamos las tiendas, sin importar el rol
        this.loadStoresAndProducts();
        this.cdr.detectChanges();
      }
    });
  }

  loadStoresAndProducts() {
    if (!this.profile) return;

    // Si es ADMIN usamos el endpoint global, si no, el de "mis tiendas"
    const url = this.profile.rol === 'ADMIN' 
      ? 'http://localhost:8080/api/admin/stores' 
      : 'http://localhost:8080/api/stores/my-stores';

    const token = localStorage.getItem('token');

    this.http.get<Store[]>(url, {
      headers: { 'Authorization': `Bearer ${token}` }
    }).subscribe({
      next: (stores) => {
        this.myStores = stores;
        for (const store of stores) this.whatsappDrafts[store.id] = store.whatsappNumber || "";
        // Si hay tiendas, cargamos los productos de la primera
        if (stores.length > 0) {
          this.loadProductsForStore(stores[0].id);
        }
        this.cdr.detectChanges();
      },
      error: (err) => {
        console.error('Error cargando tiendas', err);
      }
    });
  }

  loadProductsForStore(storeId: number) {
    this.http.get<any[]>(`http://localhost:8080/api/products/store/${storeId}`).subscribe({
      next: (prods) => {
        this.myProducts = prods;
        this.cdr.detectChanges();
      }
    });
  }

  toggleProductStatus(productId: number) {
    this.http.patch(`http://localhost:8080/api/products/${productId}/toggle-disponible`, {}).subscribe({
      next: () => this.loadProductsForStore(this.myStores[0].id),
      error: (err) => alert('Error al cambiar estado')
    });
  }

  deleteProduct(productId: number) {
    if (confirm('¿Estás seguro de que quieres eliminar este producto?')) {
      this.http.delete(`http://localhost:8080/api/products/${productId}`).subscribe({
        next: () => {
          alert('Producto eliminado');
          this.loadProductsForStore(this.myStores[0].id);
        },
        error: (err) => alert('Error al eliminar el producto')
      });
    }
  }

  editProduct(productId: number) {
    this.router.navigate(['/edit-product', productId]);
  }
}
