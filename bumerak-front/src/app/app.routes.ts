import { Routes } from '@angular/router';
import { LoginComponent } from './pages/login/login';
import { CatalogComponent } from './pages/catalog/catalog';
import { CartComponent } from './pages/cart/cart';
import { Admin } from './pages/admin/admin';

export const routes: Routes = [

  { path: '', redirectTo: 'catalog', pathMatch: 'full' },

  { path: 'catalog', component: CatalogComponent },

  { path: 'login', component: LoginComponent },

  { path: 'cart', component: CartComponent },
  
  { path: 'admin', component: Admin },

  { path: '**', redirectTo: 'catalog' }

];