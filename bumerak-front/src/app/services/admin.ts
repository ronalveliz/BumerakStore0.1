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
  private apiUrl = 'http://localhost:8080/api/stores';
  private http = inject(HttpClient);

  getPendingStores(): Observable<StoreResponse[]> {
    return this.http.get<StoreResponse[]>(`${this.apiUrl}/pending`);
  }

  approveStore(id: number): Observable<StoreResponse> {
    return this.http.put<StoreResponse>(`${this.apiUrl}/${id}/approve`, {});
  }
}