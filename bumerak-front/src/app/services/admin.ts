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
  whatsappNumber?: string | null;
}

@Service()
export class AdminService {
  private apiUrl = 'http://localhost:8080/api';
  private http = inject(HttpClient);

  // Métodos para las peticiones
  getAllStores(): Observable<StoreResponse[]> {
    return this.http.get<StoreResponse[]>(`${this.apiUrl}/admin/stores`);
  }

  getAllUsers(): Observable<any[]> {
    return this.http.get<any[]>(`${this.apiUrl}/admin/users`);
  }

  getAllProducts(): Observable<any[]> {
    return this.http.get<any[]>(`${this.apiUrl}/admin/products`);
  }

  approveStore(id: number): Observable<StoreResponse> {
    return this.http.put<StoreResponse>(`${this.apiUrl}/stores/${id}/approve`, {});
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
