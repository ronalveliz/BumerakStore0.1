import { Component, EventEmitter, Input, OnInit, Output, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { HttpClient, HttpParams } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { apiBase } from './api-environment';
import { StorePricePipe } from './store-price.pipe';
import type { OrderResponse } from './services/order';

interface Details {
  order: OrderResponse;
  contact: string;
  delivery: {address:string; phone:string} | null;
  options: string[];
  payment?: {
    bank: {name: string; holder: string; number: string} | null;
    yape: string | null;
  } | null;
  events: {status:string; at:string}[];
}
@Component({
  selector: 'app-order-panel',
  standalone: true,
  imports: [DatePipe, FormsModule, StorePricePipe],
  styles: [`
    :host {display:block;white-space:normal;color:#102e50;font-size:.94rem}
    article {background:#f5f8fc;border:1px solid #dfe7ef;border-radius:14px;padding:1rem}
    header,footer,.line {display:flex;flex-wrap:wrap;justify-content:space-between;align-items:center;gap:.6rem}
    .line {border-bottom:1px solid #dae4ed;padding:.6rem 0}
    .info {display:grid;grid-template-columns:repeat(auto-fit,minmax(min(100%,230px),1fr));gap:1rem;margin:1rem 0}
    .info section {background:white;border-radius:10px;padding:1rem;overflow-wrap:anywhere}
    h3 {font-size:1rem;font-weight:700}
    ol {padding-left:1.2rem;margin:0}
    small {display:block;color:#526881}
    .choices {display:flex;flex-wrap:wrap;align-items:center;gap:.75rem}
    input {max-width:22rem}
    .payment {background:white;border:1px solid #c9dfee;border-radius:12px;padding:1rem;margin-bottom:1rem}
    .payment details {border-top:1px solid #dee8f1;padding:.8rem 0;overflow-wrap:anywhere}
    .payment summary {font-weight:600;color:#0058a8;cursor:pointer}
    .payment p {margin:.5rem 0}
    .payment bdi {font-variant-numeric:tabular-nums;font-weight:700}
    .confirm {padding:.9rem;background:white;border-left:4px solid #1672c2}
  `],
  template: `
    @if (error()) { <p class="alert alert-danger" role="alert">{{error()}}</p>
      <button class="btn btn-link" (click)="reload()">Actualizar pedido</button> }
    @if (data(); as d) {
      <article [attr.aria-busy]="busy()">
        <header><strong>Pedido #{{id}} · {{labels[d.order.status] || d.order.status}}</strong>
          <button type="button" class="btn btn-outline-primary btn-sm" [disabled]="busy()" (click)="download()">Descargar proforma PDF</button>
        </header>
        @if (storeId) {
          @for (i of d.order.items; track i.id) {
            <div class="line"><span>{{i.productName}}<small>{{i.cantidad}} × {{i.unitPrice | storePrice:d.order.currencyCode}}</small></span>
            <strong>{{i.subtotal | storePrice:d.order.currencyCode}}</strong></div>
          }
          <div class="line"><strong>Total</strong><strong>{{d.order.total | storePrice:d.order.currencyCode}}</strong></div>
        }
        <div class="info">
          <section><h3>Entrega y contacto</h3>
            {{d.contact}}<br>
            @if (d.delivery; as delivery) {
              {{delivery.phone}}<br>{{delivery.address}} · {{d.order.destinationCountryCode}}
            } @else { <small>Sin dirección registrada · {{d.order.destinationCountryCode}}</small> }
          </section>
          <section><h3>Historial</h3><ol>
            @for (e of d.events; track $index) {
              <li>{{labels[e.status] || e.status}} <small>{{e.at | date:'dd/MM/yyyy HH:mm'}}</small></li>
            }
          </ol></section>
        </div>
        @if (!storeId && d.order.status === 'PENDING') {
          <section class="payment">
            <h3>Formas de pago · {{d.order.total | storePrice:d.order.currencyCode}}</h3>
            @if (d.payment; as methods) {
              <p>Elige una opción y paga desde tu aplicación. Verifica los datos del destinatario antes de enviar el dinero.</p>
              @if (methods.yape; as yape) {
                <details>
                  <summary>Yape</summary>
                  <p>Celular de la tienda: <bdi>{{yape}}</bdi></p>
                </details>
              }
              @if (methods.bank; as bank) {
                <details>
                  <summary>Transferencia bancaria</summary>
                  <p>Banco: <bdi>{{bank.name}}</bdi></p>
                  <p>Titular: <bdi>{{bank.holder}}</bdi></p>
                  <p>Número de cuenta: <bdi>{{bank.number}}</bdi></p>
                </details>
              }
              <small>Indica «Pedido #{{id}}» como referencia si tu aplicación lo permite. Si ya pagaste, conserva el comprobante y espera la confirmación de la tienda. No repitas el pago.</small>
            } @else {
              <p>Esta tienda aún no ha habilitado formas de pago para este pedido. Contacta con la tienda antes de pagar.</p>
            }
          </section>
        }
        @if (choice; as next) {
          <section class="confirm">
            <h3>{{actions[next]}}</h3>
            @if (next === 'PAID') {
              <p>Confirma solo si ya recibiste {{d.order.total | storePrice:d.order.currencyCode}}. Esta acción registra el pago manual y no cobra al cliente.</p>
              <label class="mb-2">Referencia del cobro
                <input class="form-control" maxlength="100" [(ngModel)]="reference" placeholder="Número de operación">
              </label>
            } @else if (next === 'CANCELLED') {
              <p>Se devolverán todas las unidades al inventario. La cancelación es definitiva.</p>
            } @else { <p>El pedido pasará a «{{labels[next]}}».</p> }
            <div class="choices">
              <button class="btn btn-primary" [disabled]="busy() || (next === 'PAID' && !reference.trim())" (click)="save(next)">Confirmar</button>
              <button class="btn btn-outline-secondary" [disabled]="busy()" (click)="choice=''">Volver</button>
            </div>
          </section>
        } @else {
          <footer>
            @for (s of d.options; track s) {
              <button class="btn btn-sm" [class.btn-primary]="s !== 'CANCELLED'" [class.btn-outline-danger]="s === 'CANCELLED'"
                [disabled]="busy()" (click)="choice=s">{{actions[s]}}</button>
            }
          </footer>
        }
      </article>
    } @else if (busy()) { <p role="status">Cargando pedido…</p> }
  `
})
export class OrderPanel implements OnInit {
  @Input({required:true}) id!: number;
  @Input() storeId?: number;
  @Output() changed = new EventEmitter<string>();
  private http = inject(HttpClient);
  data = signal<Details|null>(null);
  busy = signal(false);
  error = signal('');
  reference = '';
  choice = '';
  labels:Record<string,string> = {CREATED:'Pedido creado',PENDING:'Pendiente de pago',PAID:'Pagado',PREPARING:'En preparación',SHIPPED:'Enviado',COMPLETED:'Entregado',CANCELLED:'Cancelado'};
  actions:Record<string,string> = {PAID:'Registrar cobro',PREPARING:'Iniciar preparación',SHIPPED:'Marcar como enviado',COMPLETED:'Confirmar entrega',CANCELLED:'Cancelar pedido'};
  private get params() {return this.storeId == null ? new HttpParams() : new HttpParams().set('storeId',this.storeId);}
  private get url() {return apiBase+'/orders/'+this.id;}
  ngOnInit() {this.reload();}
  private accept = (d:Details) => {
    this.data.set(d); this.busy.set(false); this.choice=''; this.reference='';
    this.changed.emit(d.order.status);
  };
  private failed = () => {
    this.busy.set(false); this.choice=''; this.data.set(null);
    this.error.set('No se pudo completar la operación. Actualiza el pedido para comprobar su estado.');
  };
  reload() {
    this.busy.set(true); this.error.set('');
    this.http.get<Details>(this.url+'/details',{params:this.params}).subscribe({next:this.accept,error:this.failed});
  }
  save(status:string) {
    if(this.busy()) return;
    this.busy.set(true);
    this.http.post<Details>(this.url+'/status',{status,reference:this.reference.trim()},{params:this.params})
      .subscribe({next:this.accept,error:this.failed});
  }
  download() {
    this.busy.set(true);
    this.http.get(this.url+'/proforma',{params:this.params,responseType:'blob'}).subscribe({
      next:file=>{
        const link=document.createElement('a');
        link.href=URL.createObjectURL(file); link.download='proforma-'+this.id+'.pdf';
        link.click(); setTimeout(()=>URL.revokeObjectURL(link.href),30000); this.busy.set(false);
      },error:this.failed
    });
  }
}
