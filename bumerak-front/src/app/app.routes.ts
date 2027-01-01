import { Routes } from '@angular/router';
import { LoginComponent } from './pages/login/login';
import { CatalogComponent } from './pages/catalog/catalog';
import { CartComponent } from './pages/cart/cart';
import { CreateProductComponent } from './pages/create-product/create-product';
import { RegisterComponent } from './pages/register/register';
import { GuestCheckoutComponent } from './pages/guest-checkout/guest-checkout';
import { RequestStoreComponent } from './pages/request-store/request-store';
import { ManageEmployeesComponent } from './pages/manage-employees/manage-employees';
import { ProfileComponent } from './pages/profile/profile';
import { PaymentComponent } from './pages/payment/payment';
import { authGuard } from './guards/auth.guard';
import { adminGuard } from './guards/admin.guard';
import { EditProductComponent } from './pages/edit-product/edit-product';
import { MyOrdersComponent } from './pages/my-orders/my-orders';
// <-- Añadimos Mis Pedidos

// IMPORTAMOS LOS GUARDS

export const routes: Routes = [
  { path: '', redirectTo: 'catalog', pathMatch: 'full' },

  // PÚBLICAS
  { path: 'catalog', component: CatalogComponent },
  { path: 'tienda/:slug', component: CatalogComponent },
  { path: 'store/:id', component: CatalogComponent }, // Catálogo filtrado por tienda
  { path: 'login', component: LoginComponent },
  { path: 'register', component: RegisterComponent },
  { path: 'guest-checkout', component: GuestCheckoutComponent },
  { path: 'guest-payment', component: PaymentComponent },

  // PROTEGIDAS (Requieren estar logueado)
  { path: 'cart', component: CartComponent },
  { path: 'profile', component: ProfileComponent, canActivate: [authGuard] },
  {
    path: 'whatsapp',
    loadComponent: () => import('./pages/whatsapp/whatsapp').then(m => m.WhatsAppComponent),
    canActivate: [authGuard],
  },
  //{ path: 'my-orders', component: MyOrdersComponent, canActivate: [authGuard] },
  { path: 'create-product', component: CreateProductComponent, canActivate: [authGuard] },
  { path: 'request-store', component: RequestStoreComponent, canActivate: [authGuard] },
  { path: 'store/:id/employees', component: ManageEmployeesComponent, canActivate: [authGuard] },
  {
    path: 'store/:id/sales',
    loadComponent: () => import('./pages/store-sales/store-sales').then(m => m.StoreSalesComponent),
    canActivate: [authGuard],
  },
  {
    path: 'store/:id/settings',
    loadComponent: () => import('./pages/store-settings/store-settings').then(m => m.StoreSettingsComponent),
    canActivate: [authGuard],
  },
  { path: 'edit-product/:id', component: EditProductComponent, canActivate: [authGuard] },
  {
    path: 'import-products',
    loadComponent: () =>
      import('./pages/import-products/import-products').then((m) => m.ImportProductsComponent),
    canActivate: [authGuard],
  },
  { path: 'my-orders', component: MyOrdersComponent, canActivate: [authGuard] },

  {
    path: 'superadmin',
    loadComponent: () => import('./pages/admin/admin').then((m) => m.AdminComponent),
    canActivate: [adminGuard],
    data: { ownerOnly: true },
  },
  // SOLO ADMIN (Requieren ser Admin)
  {
    path: 'admin',
    loadComponent: () => import('./pages/admin/admin').then((m) => m.AdminComponent),
    canActivate: [adminGuard],
  },

  { path: '**', redirectTo: 'catalog' },
];
