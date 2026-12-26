import { apiBase } from '../api-environment';
import { Injectable, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { firstValueFrom, timeout } from 'rxjs';

@Injectable({ providedIn: 'root' })
export class CheckoutConfig {
  private readonly http = inject(HttpClient);
  readonly mode = signal('disabled');

  async load(): Promise<void> {
    try {
      const config = await firstValueFrom(this.http.get<{ mode: string }>(
        `${apiBase}/checkout/config`,
      ).pipe(timeout(3000)));
      this.mode.set(config.mode);
    } catch {
      // Keep the default mode when the configuration cannot be loaded.
    }
  }
}
