import { apiBase } from '../api-environment';
import { Service, signal, inject } from '@angular/core'; // <-- Añadimos inject
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { tap } from 'rxjs';

@Service()
export class Auth {
  private apiUrl = `${apiBase}/auth`;
  
  // Usamos inject() en lugar del constructor
  private http = inject(HttpClient);
  private router = inject(Router);

  public isLoggedIn = signal<boolean>(!!localStorage.getItem('token'));

  recover(email: string, code: string, newPassword: string) {
    return this.http.post<void>(`${this.apiUrl}/recover`, { email, code, newPassword });
  }

  login(credentials: { email: string; password: string }) {
    return this.http.post<{ token: string; email: string; rol: string }>(`${this.apiUrl}/login`, credentials)
      .pipe(
        tap(response => {
          localStorage.setItem('token', response.token);
          localStorage.setItem('rol', response.rol);
          this.isLoggedIn.set(true);
        })
      );
  }
  
  register(userData: { email: string; password: string; nombre: string }) {
    return this.http.post<{ token: string; email: string; rol: string }>(`${this.apiUrl}/register`, userData)
      .pipe(
        tap(response => {
          // Al registrarse, el backend nos devuelve un token automáticamente
          localStorage.setItem('token', response.token);
          localStorage.setItem('rol', response.rol);
          this.isLoggedIn.set(true);
        })
      );
  }

  logout() {
    localStorage.removeItem('token');
    localStorage.removeItem('rol');
    this.isLoggedIn.set(false);
    this.router.navigate(['/login']);
  }

   isAdmin(): boolean {
    return localStorage.getItem('rol') === 'ADMIN' || this.isSuperAdmin();
  }

  isSuperAdmin(): boolean {
    return localStorage.getItem('rol') === 'SUPERADMIN';
  }
}