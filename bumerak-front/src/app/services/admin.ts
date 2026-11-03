import { Service, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface StoreResponse {
  id: number;
  name: string;
  description: string;
  imageUrl: string;
  ownerId: number;
  status: string;
}

@Service()
export class AdminService {
  private apiUrl = 'http://localhost:8080/api';
  private http = inject(HttpClient);

  // Ahora apunta a /api/admin/stores
  getAllStores(): Observable<StoreResponse[]> {
    return this.http.get<StoreResponse[]>(`${this.apiUrl}/admin/stores`);
  }

  // Para aprobar sigue usando el StoreController
  approveStore(id: number): Observable<StoreResponse> {
    return this.http.put<StoreResponse>(`${this.apiUrl}/stores/${id}/approve`, {});
  }
  getAllUsers(): Observable<any[]> {
    return this.http.get<any[]>(`${this.apiUrl}/admin/users`);
  }

  getAllProducts(): Observable<any[]> {
    return this.http.get<any[]>(`${this.apiUrl}/admin/products`);
  }

  toggleUserStatus(id: number): Observable<any> {
    return this.http.put(`${this.apiUrl}/admin/users/${id}/toggle-status`, {});
  }
}