import { apiBase } from '../api-environment';
import { Service, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface Product {
  currencyCode: string;
  id: number;
  name: string;
  description: string | null;
  imageUrl: string | null;
  precio: number;
  stock: number;
  disponible: boolean;
  storeId: number;
  categoryId: number | null;
}

@Service()
export class ProductService {
  private apiUrl = `${apiBase}/products`;
  private http = inject(HttpClient);

  getProducts(): Observable<Product[]> {
    return this.http.get<Product[]>(this.apiUrl);
  }

  getProductsByStore(storeId: number): Observable<Product[]> {
    return this.http.get<Product[]>(`${this.apiUrl}/store/${storeId}`);
  }

  deleteProduct(productId: number): Observable<string> {
    return this.http.delete(`${this.apiUrl}/${productId}`, { responseType: 'text' });
  }
}
