import { Service, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

@Service()
export class CartService {
  
  private apiUrl = 'http://localhost:8080/api/cart';
  private http = inject(HttpClient);

  // --- MÉTODOS PARA USUARIOS LOGUEADOS (API) ---
  getCart(): Observable<any> {
    return this.http.get<any>(this.apiUrl);
  }

  addItem(productId: number, cantidad: number): Observable<any> {
    return this.http.post<any>(`${this.apiUrl}/items`, { productId, cantidad });
  }

  checkout(): Observable<any> {
    return this.http.post('http://localhost:8080/api/orders', {});
  }

  // --- MÉTODOS PARA INVITADOS (LOCALSTORAGE) ---
  getGuestCart(): any[] {
    const cart = localStorage.getItem('guestCart');
    return cart ? JSON.parse(cart) : [];
  }

  addToGuestCart(product: any) {
    const cart = this.getGuestCart();
    const existingItem = cart.find(item => item.productId === product.id);

    if (existingItem) {
      existingItem.cantidad += 1;
    } else {
      cart.push({
        productId: product.id,
        productName: product.name,
        precio: product.precio,
        imageUrl: product.imageUrl,
        // ¡ESTA ES LA LÍNEA CRÍTICA! Debe guardar el storeId
        storeId: product.storeId, 
        cantidad: 1
      });
    }
    localStorage.setItem('guestCart', JSON.stringify(cart));
  }

  removeGuestItem(productId: number) {
    let cart = this.getGuestCart();
    cart = cart.filter(i => i.productId !== productId);
    localStorage.setItem('guestCart', JSON.stringify(cart));
  }

  clearGuestCart() {
    localStorage.removeItem('guestCart');
  }

  updateItemQuantity(productId: number, cantidad: number): Observable<any> {
    return this.http.put<any>(`${this.apiUrl}/items/${productId}?cantidad=${cantidad}`, {});
  }
}