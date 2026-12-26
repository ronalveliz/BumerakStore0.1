import { apiBase } from '../api-environment';
import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { CartService } from './cart';

describe('Shared cart counter', () => {
  let cart: CartService;
  let http: HttpTestingController;
  beforeEach(() => {
    localStorage.removeItem('guestCart');
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    cart = TestBed.inject(CartService);
    http = TestBed.inject(HttpTestingController);
  });
  afterEach(() => {
    http.verify();
    localStorage.removeItem('guestCart');
  });
  it('counts quantities, updates on removal and clears on checkout for guests', () => {
    cart.addToGuestCart({ id: 1, name: 'Producto', precio: 5, storeId: 1 });
    cart.addToGuestCart({ id: 1, name: 'Producto', precio: 5, storeId: 1 });
    cart.addToGuestCart({ id: 2, name: 'Otro', precio: 8, storeId: 1 });
    expect(cart.count()).toBe(3);
    cart.removeGuestItem(1);
    expect(cart.count()).toBe(1);
    cart.clearGuestCart();
    expect(cart.count()).toBe(0);
  });
  it('uses the server quantities for the authenticated cart', () => {
    cart.getCart().subscribe();
    http
      .expectOne(`${apiBase}/cart`)
      .flush({ items: [{ cantidad: 2 }, { cantidad: 3 }] });
    expect(cart.count()).toBe(5);
  });
});
