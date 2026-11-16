import { Component, OnInit, inject } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { HttpClient } from '@angular/common/http';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';

@Component({
  selector: 'app-payment',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './payment.html',
  styleUrl: './payment.css'
})
export class PaymentComponent implements OnInit {
  private route = inject(ActivatedRoute);
  private router = inject(Router);
  private http = inject(HttpClient);

  orderId: number | null = null;
  isProcessing = false;

  // Datos simulados de la tarjeta
  cardNumber = '4242 4242 4242 4242';
  cardExpiry = '12/26';
  cardCvc = '123';

  ngOnInit(): void {
    this.route.params.subscribe(params => {
      if (params['orderId']) {
        this.orderId = Number(params['orderId']);
      }
    });
  }

  pay() {
    if (!this.orderId) return;
    this.isProcessing = true;

    // Simulamos un retraso de 2 segundos como si hablaramos con Stripe
    setTimeout(() => {
      this.http.put(`http://localhost:8080/api/orders/${this.orderId}/pay`, {}).subscribe({
        next: () => {
          alert('¡Pago realizado con éxito!');
          this.router.navigate(['/profile']); // Lo enviamos a su perfil o catálogo
        },
        error: (err) => {
          alert('Error al procesar el pago: ' + (err.error?.message || ''));
          this.isProcessing = false;
        }
      });
    }, 2000);
  }
  
}