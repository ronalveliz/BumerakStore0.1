import { apiBase } from '../api-environment';
import { Service, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Store } from './store-service';
import { Product } from './product';
import { UserProfile } from './user';

export type StoreResponse = Store;

@Service()
export class AdminService {
  private apiUrl = `${apiBase}`;
  private http = inject(HttpClient);

  // Métodos para las peticiones
  getAllStores(): Observable<StoreResponse[]> {
    return this.http.get<StoreResponse[]>(`${this.apiUrl}/admin/stores`);
  }

  getAllUsers(): Observable<UserProfile[]> {
    return this.http.get<UserProfile[]>(`${this.apiUrl}/admin/users`);
  }

  getAllProducts(): Observable<Product[]> {
    return this.http.get<Product[]>(`${this.apiUrl}/admin/products`);
  }

  approveStore(id: number): Observable<StoreResponse> {
    return this.http.put<StoreResponse>(`${this.apiUrl}/stores/${id}/approve`, {});
  }

  issueTemporaryPassword(id: number) {
    return this.http.post<{code: string}>(`${this.apiUrl}/admin/users/${id}/temporary-password`, {});
  }

  toggleUserStatus(id: number): Observable<any> {
    return this.http.put(
      `${this.apiUrl}/admin/users/${id}/toggle-status`,
      {},
      { responseType: 'text' },
    );
  }

  // ¡ESTE ES EL MÉTODO DEL SERVICIO PARA CAMBIAR EL ROL!
  updateUserRole(id: number, role: string): Observable<any> {
    return this.http.put(
      `${this.apiUrl}/admin/users/${id}/role?role=${role}`,
      {},
      { responseType: 'text' },
    );
  }
}
