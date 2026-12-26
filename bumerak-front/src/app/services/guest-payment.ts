import { apiBase } from '../api-environment';
import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { tap } from 'rxjs';

export interface GuestOrder {
  guestEmail: string;
  destinationCountryCode: string;
  storeId: number;
  items: { productId: number; cantidad: number }[];
}

interface GuestReceipt {
  currency: string;
  realPayment: boolean;
  orders: { id: number; storeName?: string; total: number; status: string }[];
}

export interface RealPaymentState {
  status: 'NOT_STARTED' | 'PENDING' | 'PAID' | 'REJECTED' | 'CANCELLED';
  redirectUrl: string | null;
}

export interface RealPaymentDetails {
  method: 'CARD' | 'YP';
  name: string;
  document: string;
  phone: string;
}

interface GuestPaymentSession {
  token: string;
  fingerprint: string;
  receipt?: GuestReceipt;
}

@Injectable({ providedIn: 'root' })
export class GuestPayment {
  private readonly http = inject(HttpClient);
  private readonly api = `${apiBase}/orders/guest`;
  private readonly storageKey = 'bumerakGuestPayment';

  get session(): GuestPaymentSession | null {
    const saved = sessionStorage.getItem(this.storageKey);
    return saved ? JSON.parse(saved) as GuestPaymentSession : null;
  }

  async prepare(orders: GuestOrder[]) {
    const bytes = await crypto.subtle.digest('SHA-256', new TextEncoder().encode(JSON.stringify(orders)));
    const fingerprint = this.toHex(new Uint8Array(bytes));
    const previous = this.session;
    const payment = previous?.fingerprint === fingerprint && !previous.receipt ? previous : {
      token: this.toHex(crypto.getRandomValues(new Uint8Array(32))),
      fingerprint,
    };
    this.save(payment);
    return this.http.post<GuestReceipt>(this.api + '/checkout', { token: payment.token, orders }).pipe(
      tap(receipt => this.save({ ...payment, receipt })),
    );
  }

  pay(token: string) {
    return this.http.post<GuestReceipt>(this.api + '/pay', { token }).pipe(
      tap(receipt => {
        const payment = this.session;
        if (payment?.token === token) this.save({ ...payment, receipt });
      }),
    );
  }

  start(token: string, details: RealPaymentDetails) {
    return this.http.post<RealPaymentState>(this.api + '/real-payment', { token, ...details }).pipe(
      tap(state => this.updateReceipt(token, state)),
    );
  }

  status(token: string) {
    return this.http.post<RealPaymentState>(this.api + '/real-payment/status', { token }).pipe(
      tap(state => this.updateReceipt(token, state)),
    );
  }

  private updateReceipt(token: string, state: RealPaymentState): void {
    const payment = this.session;
    if (payment?.token !== token || !payment.receipt) return;
    const status = state.status === 'PAID' ? 'PAID'
      : ['REJECTED', 'CANCELLED'].includes(state.status) ? 'CANCELLED' : null;
    if (status) this.save({ ...payment, receipt: {
      ...payment.receipt, orders: payment.receipt.orders.map(order => ({ ...order, status })),
    } });
  }

  finish(): void {
    sessionStorage.removeItem(this.storageKey);
  }

  private save(payment: GuestPaymentSession): void {
    sessionStorage.setItem(this.storageKey, JSON.stringify(payment));
  }

  private toHex(bytes: Uint8Array): string {
    return Array.from(bytes, byte => byte.toString(16).padStart(2, '0')).join('');
  }
}
