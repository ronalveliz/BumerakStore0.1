import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { CurrencyPipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { GuestPayment, RealPaymentState } from '../../services/guest-payment';
import { CheckoutConfig } from '../../services/checkout-config';

@Component({
  selector: 'app-payment',
  imports: [CurrencyPipe, ReactiveFormsModule, RouterLink],
  templateUrl: './payment.html',
  styleUrl: './payment.css',
})
export class PaymentComponent implements OnInit {
  private readonly router = inject(Router);
  private readonly guestPayment = inject(GuestPayment);
  private readonly cdr = inject(ChangeDetectorRef);
  private readonly fb = inject(FormBuilder).nonNullable;
  readonly checkoutConfig = inject(CheckoutConfig);

  readonly guestSession = this.guestPayment.session;
  readonly currency = this.guestSession?.receipt?.currency;
  readonly isRealGuest = this.guestSession?.receipt?.realPayment === true;
  readonly isDemoGuest = this.guestSession?.receipt?.realPayment === false;
  readonly paymentForm = this.fb.group({
    method: this.fb.control<'CARD' | 'YP'>('CARD'),
    name: ['', [Validators.required, Validators.maxLength(100)]],
    document: ['', Validators.pattern(/^(?:[0-9]{8}|[0-9]{11})$/)],
    phone: ['', Validators.pattern(/^9[0-9]{8}$/)],
  });
  realState: RealPaymentState | null = null;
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
    if (this.isRealGuest && this.currency && !this.paid) void this.refresh();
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
    if (this.isProcessing || this.paid || !this.currency) return;
    this.isProcessing = true;
    this.error = '';
    try {
      if (this.isRealGuest && this.guestSession && this.canStart && this.realState?.status === 'NOT_STARTED') {
        const state = await firstValueFrom(this.guestPayment.start(
          this.guestSession.token, this.paymentForm.getRawValue(),
        ));
        this.acceptStatus(state);
        if (state.redirectUrl) window.location.assign(state.redirectUrl);
      } else if (this.isDemoGuest && this.guestSession && this.guestOrders.length) {
        await firstValueFrom(this.guestPayment.pay(this.guestSession.token));
        this.paid = true;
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
