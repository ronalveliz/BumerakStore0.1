import { Service, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface Product {
  id: number;
  name: string;
  description: string;
  imageUrl: string;
  precio: number;
  stock: number;
  disponible: boolean;
  storeId: number;
}

@Service()
export class ProductService {
  private apiUrl = 'http://localhost:8080/api/products';
  private http = inject(HttpClient);

  getProducts(): Observable<Product[]> {
    return this.http.get<Product[]>(this.apiUrl);
  }

  getProductsByStore(storeId: number): Observable<Product[]> {
    return this.http.get<Product[]>(`${this.apiUrl}/store/${storeId}`);
  }

  deleteProduct(productId: number): Observable<any> {
    return this.http.delete(`http://localhost:8080/api/products/${productId}`);
  }
}