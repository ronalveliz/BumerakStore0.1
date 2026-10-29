import { Service, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

@Service()
export class CartService {
  private apiUrl = 'http://localhost:8080/api/cart';
  
  private http = inject(HttpClient);

  getCart(): Observable<any> {
    return this.http.get<any>(this.apiUrl);
  }

  addItem(productId: number, cantidad: number): Observable<any> {
    return this.http.post<any>(`${this.apiUrl}/items`, { productId, cantidad });
  }

  checkout(): Observable<any> {
    return this.http.post('http://localhost:8080/api/orders', {});
  }
}