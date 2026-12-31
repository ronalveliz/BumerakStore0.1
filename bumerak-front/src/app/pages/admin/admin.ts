import { Component, OnInit, ChangeDetectorRef, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ElementRef, ViewChild } from '@angular/core';
import { RouterLink } from '@angular/router';
import { forkJoin, Observable } from 'rxjs';
import { AdminService, StoreResponse } from '../../services/admin';
import { UserService } from '../../services/user';
import { Auth } from '../../services/auth';
type Tab = 'overview' | 'stores' | 'users' | 'products';
interface AdminUser {
  id: number;
  nombre: string;
  email: string;
  rol: string;
}
interface AdminProduct {
  id: number;
  name: string;
  precio: number;
  currencyCode: string;
  stock: number;
  storeId: number;
  disponible: boolean;
}
@Component({
  selector: 'app-admin',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './admin.html',
  styleUrl: './admin.css',
})
export class AdminComponent implements OnInit {
  @ViewChild('confirmation') set confirmation(ref: ElementRef<HTMLDialogElement> | undefined) {
    if (ref && !ref.nativeElement.open) ref.nativeElement.showModal();
  }
  private api = inject(AdminService);
  private cdr = inject(ChangeDetectorRef);
  readonly auth = inject(Auth);
  private usersApi = inject(UserService);
  passwordSaving = false;
  passwordError = '';

  saveMyPassword(dialog: HTMLDialogElement, current: string, next: string, repeat: string) {
    if (this.passwordSaving || !this.auth.isSuperAdmin()) return;
    if (!current.trim() || !next.trim() || next.length < 12) {
      this.passwordError = 'Introduce tu contraseña actual y una nueva de al menos 12 caracteres.';
      return;
    }
    if (next !== repeat || current === next) {
      this.passwordError = next !== repeat
        ? 'Las contraseñas nuevas no coinciden.'
        : 'Elige una contraseña distinta de la actual.';
      return;
    }
    this.passwordSaving = true;
    this.passwordError = '';
    this.usersApi.changePassword(current, next).subscribe({
      next: () => {
        this.passwordSaving = false;
        this.error = '';
        this.message = 'Tu contraseña se ha actualizado.';
        dialog.close();
        this.cdr.markForCheck();
      },
      error: (err) => {
        this.passwordSaving = false;
        this.passwordError = err.status === 400 && typeof err.error?.message === 'string'
          ? err.error.message : 'No se pudo cambiar la contraseña. Comprueba tu sesión.';
        this.cdr.markForCheck();
      },
    });
  }

  activeTab: Tab = 'overview';
  stores: StoreResponse[] = [];
  users: AdminUser[] = [];
  products: AdminProduct[] = [];
  search = '';
  filter = '';
  loading = false;
  loaded = false;
  busy = false;
  message = '';
  error = '';
  pending: { title: string; description: string; action: () => void } | null = null;
  readonly tabs: { id: Tab; label: string; icon: string }[] = [
    { id: 'overview', label: 'Vista general', icon: 'bi-grid-1x2' },
    { id: 'stores', label: 'Tiendas', icon: 'bi-shop' },
    { id: 'users', label: 'Usuarios y permisos', icon: 'bi-people' },
    { id: 'products', label: 'Productos', icon: 'bi-box-seam' },
  ];
  get title() {
    return this.tabs.find((t) => t.id === this.activeTab)!.label;
  }
  get pendingStores() {
    return this.stores.filter((s) => s.status === 'PENDING_APPROVAL');
  }
  get activeStores() {
    return this.stores.filter((s) => s.status === 'ACTIVE').length;
  }
  get lowStock() {
    return this.products.filter((p) => p.stock <= 5).length;
  }
  private matches(...values: unknown[]) {
    return values.join(' ').toLocaleLowerCase().includes(this.search.trim().toLocaleLowerCase());
  }
  get filteredStores() {
    return this.stores.filter(
      (s) => this.matches(s.name, s.id, s.ownerId) && (!this.filter || s.status === this.filter),
    );
  }
  get filteredUsers() {
    return this.users.filter(
      (u) => this.matches(u.nombre, u.email, u.id) && (!this.filter || u.rol === this.filter),
    );
  }
  get filteredProducts() {
    return this.products.filter(
      (p) =>
        this.matches(p.name, p.id, p.storeId) &&
        (!this.filter || (this.filter === 'low' ? p.stock <= 5 : p.disponible)),
    );
  }
  get resultCount() {
    return this.activeTab === 'stores'
      ? this.filteredStores.length
      : this.activeTab === 'users'
        ? this.filteredUsers.length
        : this.filteredProducts.length;
  }
  ngOnInit() {
    this.refresh();
  }
  setTab(tab: Tab) {
    this.activeTab = tab;
    this.search = '';
    this.filter = '';
  }
  storeName(id: number) {
    return this.stores.find((s) => s.id === id)?.name || `Tienda #${id}`;
  }
  statusLabel(status: string) {
    return (
      (
        {
          ACTIVE: 'Activa',
          PENDING_APPROVAL: 'Pendiente',
          REJECTED: 'Rechazada',
          SUSPENDED: 'Suspendida',
        } as Record<string, string>
      )[status] || status
    );
  }
  refresh() {
    this.loading = true;
    this.error = '';
    forkJoin({
      stores: this.api.getAllStores(),
      users: this.api.getAllUsers(),
      products: this.api.getAllProducts(),
    }).subscribe({
      next: (data) => {
        this.stores = data.stores;
        this.users = data.users;
        this.products = data.products;
        this.loading = false;
        this.loaded = true;
        this.cdr.markForCheck();
      },
      error: () => {
        this.loading = false;
        this.error = 'No se pudo cargar el panel. Comprueba tu conexión y vuelve a intentarlo.';
        this.cdr.markForCheck();
      },
    });
  }
  approveStore(store: StoreResponse) {
    this.pending = {
      title: 'Aprobar tienda',
      description: `¿Aprobar «${store.name}»? La tienda podrá empezar a operar en Bumerak.`,
      action: () => this.run(this.api.approveStore(store.id), 'Tienda aprobada correctamente.'),
    };
  }
  protectedRole(user: AdminUser): boolean {
    return user.rol === 'SUPERADMIN' || (user.rol === 'ADMIN' && !this.auth.isSuperAdmin());
  }

  accessUser: AdminUser | null = null;
  generating = false;
  temporaryCode = '';
  accessError = '';

  openAccess(user: AdminUser, dialog: HTMLDialogElement) {
    if (this.protectedRole(user)) return;
    this.accessUser = user;
    this.accessError = this.temporaryCode = '';
    dialog.showModal();
  }

  issueCode(user: AdminUser) {
    if (!this.auth.isSuperAdmin() || this.protectedRole(user) || this.generating || this.temporaryCode) return;
    this.generating = true;
    this.accessError = '';
    this.api.issueTemporaryPassword(user.id).subscribe({
      next: ({code}) => {
        this.generating = false;
        this.temporaryCode = code;
        this.cdr.markForCheck();
      },
      error: () => {
        this.generating = false;
        this.accessError = 'No se pudo generar la clave. Comprueba que la cuenta esté activa y que sigas conectado.';
        this.cdr.markForCheck();
      },
    });
  }

  toggleUser(user: AdminUser) {
    this.pending = {
      title: 'Cambiar acceso del usuario',
      description: `Se invertirá el acceso de ${user.nombre || user.email}: si está activo se bloqueará y, si está bloqueado, se activará. El estado actual no está disponible.`,
      action: () => this.run(this.api.toggleUserStatus(user.id), 'Acceso del usuario actualizado.'),
    };
  }
  changeRole(user: AdminUser, event: Event) {
    const select = event.target as HTMLSelectElement;
    const role = select.value;
    select.value = user.rol;
    if (role === user.rol) return;
    this.pending = {
      title: 'Actualizar permisos',
      description: `¿Cambiar el rol de ${user.nombre || user.email} de ${user.rol} a ${role}? El usuario deberá iniciar sesión de nuevo.`,
      action: () =>
        this.run(
          this.api.updateUserRole(user.id, role),
          'Rol actualizado. El usuario debe volver a iniciar sesión.',
        ),
    };
  }
  confirm() {
    const action = this.pending?.action;
    this.pending = null;
    action?.();
  }
  private run(request: Observable<unknown>, success: string) {
    this.busy = true;
    this.error = '';
    this.message = '';
    request.subscribe({
      next: () => {
        this.busy = false;
        this.message = success;
        this.refresh();
      },
      error: () => {
        this.busy = false;
        this.error = 'No se pudo completar la acción. Comprueba tus permisos e inténtalo de nuevo.';
        this.cdr.markForCheck();
      },
    });
  }
}
