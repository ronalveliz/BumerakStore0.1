import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { HttpClient } from '@angular/common/http';
import { CurrencyPipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { GuestPayment, RealPaymentState } from '../../services/guest-payment';
import { CatalogCurrency } from '../../services/catalog-currency';

@Component({
  selector: 'app-payment',
  imports: [CurrencyPipe, ReactiveFormsModule, RouterLink],
  templateUrl: './payment.html',
  styleUrl: './payment.css',
})
export class PaymentComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly http = inject(HttpClient);
  private readonly guestPayment = inject(GuestPayment);
  private readonly cdr = inject(ChangeDetectorRef);
  private readonly fb = inject(FormBuilder).nonNullable;
  readonly checkoutConfig = inject(CatalogCurrency);

  readonly isGuest = this.route.snapshot.data['guest'] === true;
  readonly guestSession = this.isGuest ? this.guestPayment.session : null;
  readonly currency = this.guestSession?.receipt?.currency ?? 'EUR';
  readonly isRealGuest = this.isGuest && this.currency === 'PEN';
  readonly paymentForm = this.fb.group({
    method: this.fb.control<'CARD' | 'YP'>('CARD'),
    name: ['', [Validators.required, Validators.maxLength(100)]],
    document: ['', Validators.pattern(/^(?:[0-9]{8}|[0-9]{11})$/)],
    phone: ['', Validators.pattern(/^9[0-9]{8}$/)],
  });
  realState: RealPaymentState | null = null;
  orderId: number | null = null;
  isProcessing = false;
  paid = this.guestOrders.length > 0 && this.guestOrders.every(order => order.status === 'PAID');
  error = '';

  get guestOrders() {
    return this.guestSession?.receipt?.orders ?? [];
  }

  get total(): number {
    return this.guestOrders.reduce((sum, order) => sum + Number(order.total), 0);
  }

  ngOnInit(): void {
    this.route.paramMap.subscribe(params => {
      this.orderId = Number(params.get('orderId')) || null;
    });
    if (this.isRealGuest && this.guestSession && !this.paid) void this.refresh();
  }

  async refresh(): Promise<void> {
    if (!this.guestSession || this.isProcessing) return;
    this.isProcessing = true;
    this.error = '';
    try {
      this.acceptStatus(await firstValueFrom(this.guestPayment.status(this.guestSession.token)));
    } catch {
      this.error = 'No se pudo consultar el estado del pago.';
    } finally {
      this.isProcessing = false;
      this.cdr.markForCheck();
    }
  }

  private acceptStatus(state: RealPaymentState): void {
    this.realState = state;
    this.paid = state.status === 'PAID';
  }

  get canStart(): boolean {
    const { method, name, document, phone } = this.paymentForm.getRawValue();
    return this.paymentForm.valid && !!name.trim() && !!document && (method !== 'YP' || !!phone);
  }

  async pay(): Promise<void> {
    if (this.isProcessing || this.paid) return;
    this.isProcessing = true;
    this.error = '';
    try {
      if (this.isRealGuest && this.guestSession && this.canStart && this.realState?.status === 'NOT_STARTED') {
        const state = await firstValueFrom(this.guestPayment.start(
          this.guestSession.token, this.paymentForm.getRawValue(),
        ));
        this.acceptStatus(state);
        if (state.redirectUrl) window.location.assign(state.redirectUrl);
      } else if (this.isGuest && !this.isRealGuest && this.guestSession && this.guestOrders.length) {
        await firstValueFrom(this.guestPayment.pay(this.guestSession.token));
        this.paid = true;
      } else if (!this.isGuest && this.orderId) {
        await firstValueFrom(this.http.put(`http://localhost:8080/api/orders/${this.orderId}/pay`, {}));
        await this.router.navigate(['/profile']);
      }
    } catch (error) {
      const response = error as { error?: { message?: string } };
      this.error = response.error?.message || 'No se pudo procesar el pago. Vuelve a intentarlo.';
    } finally {
      this.isProcessing = false;
      this.cdr.markForCheck();
    }
  }

  finish(): void {
    this.guestPayment.finish();
    void this.router.navigate(['/catalog']);
  }
}
