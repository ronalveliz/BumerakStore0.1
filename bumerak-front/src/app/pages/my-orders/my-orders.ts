import { OrderPanel } from '../../order-panel';
import { apiBase } from '../../api-environment';
import { Component, OnInit, inject, ChangeDetectorRef } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { OrderResponse } from '../../services/order';
import { StorePricePipe } from '../../store-price.pipe';

@Component({
  selector: 'app-my-orders',
  standalone: true,
  imports: [OrderPanel, CommonModule, RouterLink, StorePricePipe],
  templateUrl: './my-orders.html',
  styleUrl: './my-orders.css',
})
export class MyOrdersComponent implements OnInit {
  private http = inject(HttpClient);
  private cdr = inject(ChangeDetectorRef);

  orders: OrderResponse[] = [];
  loading = false;
  error = '';
  expandedId: number | null = null;
  statusLabel(status: string) {
    return (
      (
        {
          PENDING: 'Pendiente de pago',
          PAID: 'Pagado', PREPARING: 'En preparación',
          SHIPPED: 'Enviado',
          COMPLETED: 'Entregado',
          CANCELLED: 'Cancelado',
        } as Record<string, string>
      )[status] || status
    );
  }

  ngOnInit(): void {
    this.loadOrders();
  }
  loadOrders() {
    this.loading = true;
    this.error = '';
    this.http.get<OrderResponse[]>(`${apiBase}/orders/my-orders`).subscribe({
      next: (data) => {
        this.orders = data;
        this.loading = false;
        this.cdr.detectChanges();
      },
      error: () => {
        this.loading = false;
        this.error = 'No pudimos cargar tus pedidos. Vuelve a intentarlo.';
        this.cdr.markForCheck();
      },
    });
  }
}
