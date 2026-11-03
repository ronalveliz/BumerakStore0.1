import { Component, OnInit, inject, ChangeDetectorRef } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';

import { CommonModule } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { StoreService } from '../../services/store-service';

@Component({
  selector: 'app-manage-employees',
  standalone: true,
  imports: [ReactiveFormsModule, CommonModule, RouterLink],
  templateUrl: './manage-employees.html',
  styleUrl: './manage-employees.css'
})
export class ManageEmployeesComponent implements OnInit {
  private fb = inject(FormBuilder);
  private route = inject(ActivatedRoute);
  private storeService = inject(StoreService);
  private router = inject(Router);
  private http = inject(HttpClient);
  private cdr = inject(ChangeDetectorRef);

  storeId: number | null = null;
  employees: any[] = [];

  employeeForm = this.fb.group({
    email: ['', [Validators.required, Validators.email]],
    position: ['', Validators.required]
  });

  ngOnInit(): void {
    this.route.params.subscribe(params => {
      if (params['id']) {
        this.storeId = Number(params['id']);
        this.loadEmployees(); // Opcional: si tuviéramos el GET de empleados
      }
    });
  }

  loadEmployees() {
    // Si tuvieras un endpoint GET /api/stores/{id}/employees lo llamarías aquí.
    // Por ahora, lo dejamos vacío para no fallar.
  }

  onSubmit() {
    if (this.employeeForm.invalid || !this.storeId) return;

    this.storeService.addEmployee(
      this.storeId, 
      this.employeeForm.value.email!, 
      this.employeeForm.value.position!
    ).subscribe({
      next: () => {
        alert('Empleado contratado con éxito. Se le ha asignado el rol de EMPLEADO.');
        this.employeeForm.reset();
        this.loadEmployees(); // Recargar lista
      },
      error: (err) => {
        console.error(err);
        alert('Error al contratar: ' + (err.error?.message || 'El usuario no existe o no tienes permisos.'));
      }
    });
  }
}