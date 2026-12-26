import { provideRouter } from '@angular/router';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { PaymentComponent } from './payment';

describe('PaymentComponent', () => {
  const storageKey = 'bumerakGuestPayment';

  beforeEach(async () => {
    sessionStorage.removeItem(storageKey);
    await TestBed.configureTestingModule({
      imports: [PaymentComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    }).compileComponents();
  });

  afterEach(() => sessionStorage.removeItem(storageKey));

  it.each(['PEN', 'MXN', 'EUR'])('shows the receipt currency %s without changing payment mode', currency => {
    sessionStorage.setItem(storageKey, JSON.stringify({
      receipt: { currency, realPayment: false, orders: [{ id: 1, total: 25, status: 'PENDING' }] },
    }));
    const fixture = TestBed.createComponent(PaymentComponent);
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('.list-group').textContent).toContain(currency);
    expect(fixture.componentInstance.isDemoGuest).toBe(true);
  });

  it('shows no amount when an old receipt has no currency', () => {
    sessionStorage.setItem(storageKey, JSON.stringify({
      receipt: { orders: [{ id: 1, total: 25, status: 'PENDING' }] },
    }));
    const fixture = TestBed.createComponent(PaymentComponent);
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('.list-group')).toBeNull();
    expect(fixture.nativeElement.querySelector('[role="alert"]').textContent).toContain('moneda');
  });
});
