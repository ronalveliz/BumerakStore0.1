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

  recovering = false;
  resetting = false;
  recovered = false;

  switchForm(recovery: boolean) {
    this.credentials.password = '';
    this.errorMessage = '';
    this.recovered = false;
    this.recovering = recovery;
  }

  reset(code: string, password: string, repeat: string) {
    if (this.resetting) return;
    if (password !== repeat) {
      this.errorMessage = 'Las contraseñas nuevas no coinciden.';
      return;
    }
    if (password === code.trim() || !password.trim() || password.length < 12 ||
        new TextEncoder().encode(password).length > 72) {
      this.errorMessage = 'Elige una contraseña distinta de la temporal, de al menos 12 caracteres y hasta 72 bytes.';
      return;
    }
    this.errorMessage = '';
    this.resetting = true;
    this.authService.recover(this.credentials.email.trim(), code.trim(), password).subscribe({
      next: () => {
        this.resetting = false;
        this.switchForm(false);
        this.recovered = true;
        this.cdr.markForCheck();
      },
      error: (err) => {
        this.resetting = false;
        this.errorMessage = err.status === 429
          ? 'Demasiados intentos. Espera 15 minutos antes de volver a intentarlo.'
          : 'No se pudo cambiar la contraseña. Comprueba el correo y la clave temporal, y usa una contraseña nueva distinta de la anterior.';
        this.cdr.markForCheck();
      },
    });
  }

  onLogin() {
    this.recovered = false;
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
