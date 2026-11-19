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
  whatsappNumber?: string | null;
}

export interface StoreSettings {
  store: Store;
  bankName: string | null;
  accountHolder: string | null;
  accountNumber: string | null;
  yapeNumber: string | null;
}

export interface StoreSettingsUpdate extends Omit<StoreSettings, 'store'> {
  store: Pick<Store, 'name' | 'description' | 'imageUrl' | 'whatsappNumber'>;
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

  requestStore(data: { name: string, description: string, imageUrl: string, whatsappNumber?: string | null }): Observable<Store> {
    return this.http.post<Store>(`${this.apiUrl}/request`, data);
  }

  updateWhatsapp(id: number, whatsappNumber: string): Observable<Store> {
    return this.http.patch<Store>(`${this.apiUrl}/${id}/whatsapp`, { whatsappNumber });
  }

  getSettings(id: number): Observable<StoreSettings> {
    return this.http.get<StoreSettings>(`${this.apiUrl}/${id}/settings`);
  }

  updateSettings(id: number, settings: StoreSettingsUpdate): Observable<StoreSettings> {
    return this.http.put<StoreSettings>(`${this.apiUrl}/${id}/settings`, settings);
  }

  addEmployee(storeId: number, email: string, position: string): Observable<any> {
    return this.http.post(`${this.apiUrl}/${storeId}/employees`, { email, position });
  }
}
