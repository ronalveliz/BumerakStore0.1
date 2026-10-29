import { ChangeDetectorRef, Component, inject, OnInit } from '@angular/core';
import { AdminService, StoreResponse } from '../../services/admin';

@Component({
  imports: [],
  selector: 'app-admin',
  styleUrl: './admin.css',
  templateUrl: './admin.html',
})
export class Admin implements OnInit {
  private adminService = inject(AdminService);
  private cdr = inject(ChangeDetectorRef);

  stores: StoreResponse[] = [];

  ngOnInit(): void {
    this.loadPendingStores();
  }

  loadPendingStores() {
    this.adminService.getPendingStores().subscribe({
      next: (data) => {
        this.stores = data;
        this.cdr.detectChanges();
      },
      error: (err) => console.error('Error cargando tiendas', err)
    });
  }

  approve(id: number) {
    this.adminService.approveStore(id).subscribe({
      next: () => {
        alert('Tienda aprobada correctamente');
        this.loadPendingStores(); // Recargamos la lista
      },
      error: (err) => alert('Error al aprobar la tienda')
    });
  }
}