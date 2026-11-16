import { Component, OnInit, ChangeDetectorRef, inject } from '@angular/core';
import { AdminService, StoreResponse } from '../../services/admin';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';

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
      error: (err: any) => console.error(err)
    });
  }

  loadUsers() {
    this.adminService.getAllUsers().subscribe({
      next: (data) => { this.users = data; this.cdr.detectChanges(); },
      error: (err: any) => console.error(err)
    });
  }

  loadProducts() {
    this.adminService.getAllProducts().subscribe({
      next: (data) => { this.products = data; this.cdr.detectChanges(); },
      error: (err: any) => console.error(err)
    });
  }

  approveStore(id: number) {
    this.adminService.approveStore(id).subscribe({
      next: () => {
        alert('Tienda aprobada');
        this.loadStores();
      },
      error: (err: any) => alert('Error al aprobar')
    });
  }

  toggleUser(id: number) {
    this.adminService.toggleUserStatus(id).subscribe({
      next: () => this.loadUsers(),
      error: (err: any) => alert('Error al cambiar estado del usuario')
    });
  }

  // AQUÍ VA EL MÉTODO DEL COMPONENTE
  changeRole(userId: number, event: any) {
    const newRole = event.target.value;
    
    this.adminService.updateUserRole(userId, newRole).subscribe({
      next: () => {
        alert('Rol actualizado correctamente. El usuario debe volver a loguearse para aplicar los cambios.');
        this.loadUsers(); 
      },
      error: (err: any) => {
        console.error(err);
        alert('Error al actualizar el rol: ' + (err.error?.message || 'Revisa la consola'));
      }
    });
  }
}