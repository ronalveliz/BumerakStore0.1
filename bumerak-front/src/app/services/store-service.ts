import { Service, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface Store {
  id: number;
  name: string;
  description: string;
  imageUrl: string;
  ownerId: number;
  status: string;
}

@Service()
export class StoreService {
  private apiUrl = 'http://localhost:8080/api/stores';
  private http = inject(HttpClient);

  // ESTE ES EL MÉTODO QUE FALTABA
  getStoreById(id: number): Observable<Store> {
    return this.http.get<Store>(`${this.apiUrl}/${id}`);
  }

  getMyStores(): Observable<Store[]> {
    return this.http.get<Store[]>(`${this.apiUrl}/my-stores`);
  }

  requestStore(data: { name: string, description: string, imageUrl: string }): Observable<Store> {
    return this.http.post<Store>(`${this.apiUrl}/request`, data);
  }

  addEmployee(storeId: number, email: string, position: string): Observable<any> {
    return this.http.post(`${this.apiUrl}/${storeId}/employees`, { email, position });
  }
}