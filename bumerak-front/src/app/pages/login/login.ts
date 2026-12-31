import { Component, ChangeDetectorRef, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Auth } from '../../services/auth';
import { Router } from '@angular/router';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [FormsModule],
  templateUrl: './login.html',
  styleUrl: './login.css',
})
export class LoginComponent {
  // Inyectamos con inject()
  private authService = inject(Auth);
  private router = inject(Router);
  private cdr = inject(ChangeDetectorRef);

  credentials = { email: '', password: '' };
  errorMessage = '';

  onLogin() {
    this.authService.login(this.credentials).subscribe({
      next: () => {
        this.router.navigate([this.authService.isSuperAdmin() ? '/superadmin' : this.authService.isAdmin() ? '/admin' : '/profile']);
      },
      error: (err) => {
        this.errorMessage = 'Credenciales incorrectas.';
        this.cdr.detectChanges();
      },
    });
  }

  goToRegister() {
    console.log('¡Haciendo clic en Registro!'); // <-- ESTO ES CLAVE
    this.router.navigate(['/register']);
  }
}
