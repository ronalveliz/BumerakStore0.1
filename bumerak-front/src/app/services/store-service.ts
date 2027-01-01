import { apiBase } from '../api-environment';
import { Service, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { OrderResponse } from './order';

export interface Store {
  id: number;
  name: string;
  description: string | null;
  imageUrl: string | null;
  slug?: string;
  coverUrl?: string | null;
  seoTitle?: string | null;
  seoDescription?: string | null;
  ownerId: number;
  status: string;
  countryCode: string;
  currencyCode: string;
  whatsappNumber: string | null;
}

export interface StoreSettings {
  store: Store;
  coverUrl?: string;
  seoTitle?: string;
  seoDescription?: string;
  contactEmail: string | null;
  bankName: string | null;
  accountHolder: string | null;
  accountNumber: string | null;
  yapeNumber: string | null;
  showBankToBuyer?: boolean;
  showYapeToBuyer?: boolean;
}

export type StoreSale = Pick<OrderResponse, 'id' | 'status' | 'total' | 'currencyCode' | 'createdAt'>;

export interface StoreSettingsUpdate extends Omit<StoreSettings, 'store' | 'contactEmail'> {
  store: Pick<Store, 'name' | 'description' | 'imageUrl' | 'whatsappNumber'> & { contactEmail: string };
}

@Service()
export class StoreService {
  private apiUrl = `${apiBase}/stores`;
  private http = inject(HttpClient);

  publicPage(slug: string): Observable<Store> {
    return this.http.get<Store>(`${this.apiUrl}/public/${encodeURIComponent(slug)}`);
  }

  uploadImage(id: number, file: File) {
    const data = new FormData();
    data.append('file', file);
    return this.http.post<{url: string}>(`${this.apiUrl}/${id}/settings/image`, data);
  }

  getStoreById(id: number): Observable<Store> {
    return this.http.get<Store>(`${this.apiUrl}/${id}`);
  }

  getMyStores(): Observable<Store[]> {
    return this.http.get<Store[]>(`${this.apiUrl}/my-stores`);
  }

  getSales(id: number): Observable<StoreSale[]> {
    return this.http.get<StoreSale[]>(`${this.apiUrl}/${id}/sales`);
  }

  requestStore(data: Pick<Store, 'name' | 'description' | 'imageUrl'> & {
    countryCode: string;
    currencyCode: string;
    whatsappNumber?: string | null;
    contactEmail?: string;
  }): Observable<Store> {
    return this.http.post<Store>(`${this.apiUrl}/request`, data);
  }

  updateWhatsapp(id: number, whatsappNumber: string): Observable<Store> {
    return this.http.patch<Store>(`${this.apiUrl}/${id}/whatsapp`, { whatsappNumber });
  }

  getSettings(id: number): Observable<StoreSettings> {
    return this.http.get<StoreSettings>(`${this.apiUrl}/${id}/settings`);
  }

  getGmailConnection(id: number): Observable<{ connected: boolean }> {
    return this.http.get<{ connected: boolean }>(`${this.apiUrl}/${id}/settings/gmail`);
  }

  connectGmail(id: number, appPassword: string): Observable<{ connected: boolean }> {
    return this.http.put<{ connected: boolean }>(`${this.apiUrl}/${id}/settings/gmail`, { appPassword });
  }

  disconnectGmail(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}/settings/gmail`);
  }

  updateSettings(id: number, settings: StoreSettingsUpdate): Observable<StoreSettings> {
    return this.http.put<StoreSettings>(`${this.apiUrl}/${id}/settings`, settings);
  }

  addEmployee(storeId: number, email: string, position: string): Observable<any> {
    return this.http.post(`${this.apiUrl}/${storeId}/employees`, { email, position }, { responseType: 'text' });
  }
}
