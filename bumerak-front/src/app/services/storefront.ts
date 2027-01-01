import { Service, computed, signal } from '@angular/core';
import type { Store } from './store-service';

@Service()
export class Storefront {
  readonly current = signal<Store | null>(null);
  readonly home = computed(() => {
    const store = this.current();
    if (!store) return ['/catalog'];
    return store.slug ? ['/tienda', store.slug] : ['/store', String(store.id)];
  });

  hideBrokenLogo(url: string) {
    this.current.update(store => store?.imageUrl === url ? {...store, imageUrl: null} : store);
  }
}
