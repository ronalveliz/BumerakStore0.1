import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { signal } from '@angular/core';
import { of } from 'rxjs';
import { App } from './app';
import { Auth } from './services/auth';
import { CartService } from './services/cart';

describe('Shared marketplace navigation', () => {
  const loggedIn = signal(false);
  let admin = false;
  beforeEach(() => {
    loggedIn.set(false);
    admin = false;
    TestBed.configureTestingModule({
      imports: [App],
      providers: [
        provideRouter([]),
        provideHttpClient(),
        provideHttpClientTesting(),
        {
          provide: Auth,
          useValue: {
            isLoggedIn: loggedIn,
            isAdmin: () => admin,
            logout: () => loggedIn.set(false),
          },
        },
        {
          provide: CartService,
          useValue: {
            count: signal(0),
            getCart: () => of({ items: [] }),
            syncGuestCount: () => {},
          },
        },
      ],
    });
  });
  it('sends the search to the catalog and preserves the entered text', async () => {
    const fixture = TestBed.createComponent(App);
    const router = TestBed.inject(Router);
    const navigate = vi.spyOn(router, 'navigate').mockResolvedValue(true);
    fixture.componentInstance.search = '  auriculares  ';
    fixture.componentInstance.searchProducts();
    expect(navigate).toHaveBeenCalledWith(['/catalog'], { queryParams: { q: 'auriculares' } });
  });
  it('only offers administration to an authenticated admin', () => {
    const fixture = TestBed.createComponent(App);
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('a[href="/admin"]')).toBeNull();
    admin = true;
    loggedIn.set(true);
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('a[href="/admin"]')).not.toBeNull();
  });
  it('opens the account menu with guest authentication links', () => {
    const fixture = TestBed.createComponent(App);
    fixture.detectChanges();
    fixture.nativeElement.querySelector('.account-trigger').click();
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('#account-links a[href="/login"]')).not.toBeNull();
    expect(
      fixture.nativeElement.querySelector('.account-trigger').getAttribute('aria-expanded'),
    ).toBe('true');
  });
});
