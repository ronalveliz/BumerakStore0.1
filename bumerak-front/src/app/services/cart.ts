import { apiBase } from '../api-environment';
import { Service, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, tap } from 'rxjs';
import { signal } from '@angular/core';
import { OrderResponse } from './order';

interface CartItem {
  productId: number;
  productName: string;
  imageUrl: string | null;
  precio: number;
  cantidad: number;
}

interface CartItemResponse extends CartItem {
  id: number;
  subtotal: number;
}

export interface CartResponse {
  id: number;
  storeId: number | null;
  currencyCode: string | null;
  items: CartItemResponse[];
  total: number;
}

export interface GuestCartItem extends CartItem {
  storeId: number;
  currencyCode?: string;
}

@Service()
export class CartService {
  readonly count = signal(0);
  syncGuestCount() {
    this.count.set(this.getGuestCart().reduce((sum, item) => sum + item.cantidad, 0));
  }
  private updateCount(cart: CartResponse) {
    this.count.set(cart.items.reduce((sum, item) => sum + item.cantidad, 0));
  }

  private apiUrl = `${apiBase}/cart`;
  private http = inject(HttpClient);

  // --- MÉTODOS PARA USUARIOS LOGUEADOS (API) ---
  getCart(): Observable<CartResponse> {
    return this.http.get<CartResponse>(this.apiUrl).pipe(tap((cart) => this.updateCount(cart)));
  }

  addItem(productId: number, cantidad: number): Observable<CartResponse> {
    return this.http
      .post<CartResponse>(`${this.apiUrl}/items`, { productId, cantidad })
      .pipe(tap((cart) => this.updateCount(cart)));
  }

  checkout(destinationCountryCode: string, address: string, phone: string, requestKey: string): Observable<OrderResponse> {
    return this.http.post<OrderResponse>(`${apiBase}/orders`, { destinationCountryCode, address, phone, requestKey });
  }

  sendProforma(): Observable<void> {
    return this.http.post<void>(`${this.apiUrl}/proforma`, null);
  }

  sendGuestProforma(email: string, cart: GuestCartItem[]): Observable<void> {
    const items = cart.map(({ productId, cantidad }) => ({ productId, cantidad }));
    return this.http.post<void>(`${this.apiUrl}/guest/proforma`, { email, items });
  }

  // --- MÉTODOS PARA INVITADOS (LOCALSTORAGE) ---
  getGuestCart(): GuestCartItem[] {
    const cart = localStorage.getItem('guestCart');
    return cart ? JSON.parse(cart) : [];
  }

  addToGuestCart(product: any) {
    const cart = this.getGuestCart();
    const existingItem = cart.find((item) => item.productId === product.id);

    if (existingItem) {
      existingItem.cantidad += 1;
      existingItem.currencyCode = product.currencyCode;
    } else {
      cart.push({
        productId: product.id,
        productName: product.name,
        precio: product.precio,
        currencyCode: product.currencyCode,
        imageUrl: product.imageUrl,
        // ¡ESTA ES LA LÍNEA CRÍTICA! Debe guardar el storeId
        storeId: product.storeId,
        cantidad: 1,
      });
    }
    localStorage.setItem('guestCart', JSON.stringify(cart));
    this.syncGuestCount();
  }

  removeGuestItem(productId: number) {
    let cart = this.getGuestCart();
    cart = cart.filter((i) => i.productId !== productId);
    localStorage.setItem('guestCart', JSON.stringify(cart));
    this.syncGuestCount();
  }

  clearGuestCart() {
    localStorage.removeItem('guestCart');
    this.syncGuestCount();
  }

  updateItemQuantity(productId: number, cantidad: number): Observable<CartResponse> {
    return this.http
      .put<CartResponse>(`${this.apiUrl}/items/${productId}?cantidad=${cantidad}`, {})
      .pipe(tap((cart) => this.updateCount(cart)));
  }
}
