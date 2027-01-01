import { Component, effect, inject, signal } from '@angular/core';
import { NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { filter } from 'rxjs';
import { Storefront } from './services/storefront';
import { Auth } from './services/auth';
import { CartService } from './services/cart';

@Component({
  imports: [RouterOutlet, RouterLink, RouterLinkActive, FormsModule],
  selector: 'app-root',
  styleUrl: './app.css',
  templateUrl: './app.html',
})
export class App {
  readonly storefront = inject(Storefront);
  readonly auth = inject(Auth);
  readonly cart = inject(CartService);
  readonly router = inject(Router);
  readonly menuOpen = signal(false);
  search = '';
  constructor() {
    effect(() => {
      if (this.auth.isLoggedIn())
        this.cart.getCart().subscribe({ error: () => this.cart.count.set(0) });
      else this.cart.syncGuestCount();
    });
    this.router.events
      .pipe(
        filter((event) => event instanceof NavigationEnd),
        takeUntilDestroyed(),
      )
      .subscribe(() => {
        this.menuOpen.set(false);
        this.search = this.router.parseUrl(this.router.url).queryParams['q'] || '';
      });
  }
  searchProducts() {
    this.router.navigate(this.storefront.home(), { fragment: this.storefront.current() ? 'productos' : undefined, queryParams: { q: this.search.trim() || null } });
  }
}
