import { StorePricePipe } from '../../store-price.pipe';
import { ChangeDetectorRef, Component, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { CommonModule } from '@angular/common';
import { firstValueFrom } from 'rxjs';
import { CartService } from '../../services/cart';
import { GuestOrder, GuestPayment } from '../../services/guest-payment';

@Component({
  selector: 'app-guest-checkout',
  imports: [ReactiveFormsModule, CommonModule, StorePricePipe],
  templateUrl: './guest-checkout.html',
  styleUrl: './guest-checkout.css',
})
export class GuestCheckoutComponent {
  private readonly fb = inject(FormBuilder);
  private readonly router = inject(Router);
  private readonly cartService = inject(CartService);
  private readonly payment = inject(GuestPayment);
  private readonly cdr = inject(ChangeDetectorRef);

  guestCart = this.cartService.getGuestCart();
  isProcessing = false;
  error = '';
  readonly checkoutForm = this.fb.nonNullable.group({
    guestEmail: ['', [Validators.required, Validators.email]],
    destinationCountryCode: ['', [Validators.required, Validators.pattern(/^[A-Za-z]{2}$/)]],
  });

  ngOnInit(): void {
    if (this.payment.session?.receipt?.orders.some(order => order.status === 'PENDING')) {
      void this.router.navigate(['/guest-payment'], { replaceUrl: true });
    }
  }

  get total(): number {
    return this.guestCart.reduce((sum, item) => sum + item.precio * item.cantidad, 0);
  }

  get currencyCode(): string | null {
    const code = this.guestCart[0]?.currencyCode;
    return code && this.guestCart.every(item => item.currencyCode === code) ? code : null;
  }

  async confirmOrder(): Promise<void> {
    if (this.isProcessing || this.checkoutForm.invalid || !this.currencyCode) return;

    this.isProcessing = true;
    this.error = '';
    const values = this.checkoutForm.getRawValue();
    const guestEmail = values.guestEmail.trim();
    const destinationCountryCode = values.destinationCountryCode.toUpperCase();
    const byStore = new Map<number, GuestOrder>();
    for (const item of this.guestCart) {
      const order: GuestOrder = byStore.get(item.storeId) ?? {
        guestEmail, destinationCountryCode, storeId: item.storeId, items: []
      };
      order.items.push({ productId: item.productId, cantidad: item.cantidad });
      byStore.set(item.storeId, order);
    }

    try {
      const checkout = await this.payment.prepare(Array.from(byStore.values()));
      await firstValueFrom(checkout);
      this.cartService.clearGuestCart();
      this.guestCart = [];
      await this.router.navigate(['/guest-payment']);
    } catch (error) {
      const response = error as { error?: { message?: string } };
      this.error = response.error?.message || 'No se pudo continuar al pago. Vuelve a intentarlo.';
    } finally {
      this.isProcessing = false;
      this.cdr.markForCheck();
    }
  }
}
