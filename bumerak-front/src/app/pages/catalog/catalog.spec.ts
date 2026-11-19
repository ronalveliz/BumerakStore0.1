import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideRouter } from '@angular/router';
import { CatalogComponent } from './catalog';
import { ProductService } from '../../services/product';
import { StoreService } from '../../services/store-service';
import { of } from 'rxjs';

const products = [
  { id: 1, name: 'Mesa & sillas', description: '', imageUrl: '', precio: 50, stock: 2, disponible: true, storeId: 10 },
  { id: 2, name: 'Lampara', description: '', imageUrl: '', precio: 20, stock: 1, disponible: true, storeId: 20 },
];

describe('CatalogComponent', () => {
  let component: CatalogComponent;
  let fixture: ComponentFixture<CatalogComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [CatalogComponent],
      providers: [provideHttpClient(), provideRouter([]),
        { provide: ProductService, useValue: { getProducts: () => of(products) } },
        { provide: StoreService, useValue: { getStoreById: (id: number) => of({
          id, name: `Tienda ${id}`, whatsappNumber: id === 10 ? '+34612345678' : null
        }) } },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(CatalogComponent);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('shows a quote button in the general catalog for the correct store and product', () => {
    fixture.detectChanges();
    const links = fixture.nativeElement.querySelectorAll('a.whatsapp-contact') as NodeListOf<HTMLAnchorElement>;
    expect(links.length).toBe(1);
    const url = new URL(links[0].href);
    expect(url.origin + url.pathname).toBe('https://wa.me/34612345678');
    expect(url.searchParams.get('text')).toContain('Mesa & sillas');
    expect(url.searchParams.get('text')).toContain('Tienda 10');
    expect(links[0].textContent).toContain('Pedir presupuesto');
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
