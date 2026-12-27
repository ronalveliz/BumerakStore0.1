import { OrderPanel } from '../../order-panel';
import { AsyncPipe, DatePipe } from '@angular/common';
import { Component, inject } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { catchError, forkJoin, map, of, startWith, switchMap } from 'rxjs';
import { StoreService } from '../../services/store-service';
import { StorePricePipe } from '../../store-price.pipe';

@Component({
  selector: 'app-store-sales',
  imports: [OrderPanel, AsyncPipe, DatePipe, RouterLink, StorePricePipe],
  templateUrl: './store-sales.html',
})
export class StoreSalesComponent {
  expanded: number | null = null;
  private readonly stores = inject(StoreService);
  private readonly route = inject(ActivatedRoute);

  readonly statusLabels: Record<string, string> = {
    PENDING: 'Pendiente de pago',
    PAID: 'Pagado', PREPARING: 'En preparación',
    SHIPPED: 'Enviado',
    COMPLETED: 'Entregado',
    CANCELLED: 'Cancelado',
  };

  readonly history = this.route.paramMap.pipe(
    switchMap(params => {
      const id = Number(params.get('id'));
      return forkJoin({
        store: this.stores.getStoreById(id),
        sales: this.stores.getSales(id),
      }).pipe(
        map(data => ({ status: 'ready' as const, ...data })),
        catchError(error => of({
          status: 'error' as const,
          message: error.status === 403
            ? 'No tienes permiso para consultar las ventas de esta tienda.'
            : 'No se pudo cargar el historial de ventas.',
        })),
        startWith({ status: 'loading' as const }),
      );
    }),
  );
}
