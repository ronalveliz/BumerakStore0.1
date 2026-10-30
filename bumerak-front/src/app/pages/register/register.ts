import { Component, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { CommonModule } from '@angular/common';
import { Auth } from '../../services/auth';

@Component({
  selector: 'app-register',
  standalone: true,
  imports: [ReactiveFormsModule, CommonModule],
  templateUrl: './register.html',
  styleUrl: './register.css'
})
export class RegisterComponent {
  private fb = inject(FormBuilder);
  private authService = inject(Auth);
  private router = inject(Router);

  errorMessage = '';

  registerForm = this.fb.group({
    nombre: ['', Validators.required],
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required, Validators.minLength(6)]]
  });

  onSubmit() {
    if (this.registerForm.invalid) return;

    this.authService.register(this.registerForm.value as any).subscribe({
      next: () => {
        alert('¡Registro exitoso! Bienvenido a Bumerak Store.');
        this.router.navigate(['/catalog']);
      },
      error: (err) => {
        console.error(err);
        this.errorMessage = err.error?.message || 'Error al registrar el usuario';
      }
    });
  }

  goToLogin() {
    console.log('Navegando al login...'); // Para depurar
    this.router.navigate(['/login']);
  }
}