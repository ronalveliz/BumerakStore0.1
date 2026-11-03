import { Component, OnInit, ChangeDetectorRef, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { AdminService, StoreResponse } from '../../services/admin';

@Component({
  selector: 'app-admin',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './admin.html',
  styleUrl: './admin.css'
})
export class AdminComponent implements OnInit {
  private adminService = inject(AdminService);
  private cdr = inject(ChangeDetectorRef);

  activeTab: string = 'stores';

  stores: StoreResponse[] = [];
  users: any[] = [];
  products: any[] = [];

  ngOnInit(): void {
    this.loadStores();
  }

  setTab(tab: string) {
    this.activeTab = tab;
    if (tab === 'stores') this.loadStores();
    if (tab === 'users') this.loadUsers();
    if (tab === 'products') this.loadProducts();
  }

  loadStores() {
    this.adminService.getAllStores().subscribe({
      next: (data) => { this.stores = data; this.cdr.detectChanges(); },
      error: (err) => console.error(err)
    });
  }

  loadUsers() {
    this.adminService.getAllUsers().subscribe({
      next: (data) => { this.users = data; this.cdr.detectChanges(); },
      error: (err) => console.error(err)
    });
  }

  loadProducts() {
    this.adminService.getAllProducts().subscribe({
      next: (data) => { this.products = data; this.cdr.detectChanges(); },
      error: (err) => console.error(err)
    });
  }

  // ESTA ES LA FUNCIÓN QUE FALTABA O TENÍA OTRO NOMBRE
  approveStore(id: number) {
    this.adminService.approveStore(id).subscribe({
      next: () => {
        alert('Tienda aprobada');
        this.loadStores();
      },
      error: (err) => alert('Error al aprobar')
    });
  }

  toggleUser(id: number) {
    this.adminService.toggleUserStatus(id).subscribe({
      next: () => this.loadUsers(),
      error: (err) => alert('Error al cambiar estado del usuario')
    });
  }
}