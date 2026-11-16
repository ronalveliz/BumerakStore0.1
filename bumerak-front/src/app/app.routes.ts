import { Routes } from '@angular/router';
import { LoginComponent } from './pages/login/login';
import { CatalogComponent } from './pages/catalog/catalog';
import { CartComponent } from './pages/cart/cart';
import { AdminComponent } from './pages/admin/admin';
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
import { ImportProductsComponent } from './pages/import-products/import-products';
import { MyOrdersComponent } from './pages/my-orders/my-orders';
// <-- Añadimos Mis Pedidos

// IMPORTAMOS LOS GUARDS


export const routes: Routes = [

  { path: '', redirectTo: 'catalog', pathMatch: 'full' },

  // PÚBLICAS
  { path: 'catalog', component: CatalogComponent },
  { path: 'store/:id', component: CatalogComponent }, // Catálogo filtrado por tienda
  { path: 'login', component: LoginComponent },
  { path: 'register', component: RegisterComponent },
  { path: 'guest-checkout', component: GuestCheckoutComponent },
  
  // PROTEGIDAS (Requieren estar logueado)
  { path: 'cart', component: CartComponent}, 
  { path: 'profile', component: ProfileComponent, canActivate: [authGuard] },
  //{ path: 'my-orders', component: MyOrdersComponent, canActivate: [authGuard] },
  { path: 'create-product', component: CreateProductComponent, canActivate: [authGuard] },
  { path: 'request-store', component: RequestStoreComponent, canActivate: [authGuard] },
  { path: 'store/:id/employees', component: ManageEmployeesComponent, canActivate: [authGuard] },
  { path: 'payment/:orderId', component: PaymentComponent, canActivate: [authGuard] },
  { path: 'edit-product/:id', component: EditProductComponent, canActivate: [authGuard] },
  { path: 'import-products', component: ImportProductsComponent, canActivate: [authGuard] },
  { path: 'my-orders', component: MyOrdersComponent, canActivate: [authGuard] },

  // SOLO ADMIN (Requieren ser Admin)
  { path: 'admin', component: AdminComponent, canActivate: [adminGuard] },

  { path: '**', redirectTo: 'catalog' }

];