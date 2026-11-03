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

export const routes: Routes = [

  { path: '', redirectTo: 'catalog', pathMatch: 'full' },

  { path: 'catalog', component: CatalogComponent },

  { path: 'login', component: LoginComponent },

  { path: 'cart', component: CartComponent },

  { path: 'admin', component: AdminComponent },

  { path: 'create-product', component: CreateProductComponent },

  { path: 'register', component: RegisterComponent },

  { path: 'guest-checkout', component: GuestCheckoutComponent },
  
  { path: 'request-store', component: RequestStoreComponent },

  { path: 'store/:id/employees', component: ManageEmployeesComponent},

  { path: 'profile', component: ProfileComponent },
  
  { path: 'payment/:orderId', component: PaymentComponent, },
  

  { path: '**', redirectTo: 'catalog' }

];