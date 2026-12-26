import { apiBase } from '../../api-environment';
import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting, HttpTestingController } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { AdminComponent } from './admin';
import { Auth } from '../../services/auth';

describe('AdminComponent', () => {
  let component: AdminComponent;
  let http: HttpTestingController;
  const base = `${apiBase}`;
  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [AdminComponent],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([]),
        { provide: Auth, useValue: { logout: () => {} } },
      ],
    });
    component = TestBed.createComponent(AdminComponent).componentInstance;
    http = TestBed.inject(HttpTestingController);
  });
  afterEach(() => http.verify());
  it('loads the overview and filters pending stores', () => {
    component.ngOnInit();
    http.expectOne(`${base}/admin/stores`).flush([
      { id: 1, name: 'Tienda Norte', ownerId: 2, status: 'PENDING_APPROVAL' },
      { id: 3, name: 'Tienda Sur', ownerId: 4, status: 'ACTIVE' },
    ]);
    http.expectOne(`${base}/admin/users`).flush([]);
    http.expectOne(`${base}/admin/products`).flush([]);
    expect(component.loaded).toBe(true);
    expect(component.pendingStores.length).toBe(1);
    component.setTab('stores');
    component.filter = 'PENDING_APPROVAL';
    component.search = 'norte';
    expect(component.filteredStores.map((s) => s.id)).toEqual([1]);
  });
  it('changes access only after confirmation and accepts a text response', () => {
    component.toggleUser({ id: 2, nombre: 'Ana', email: 'ana@example.com', rol: 'USER' });
    http.expectNone(`${base}/admin/users/2/toggle-status`);
    expect(component.pending).not.toBeNull();
    component.confirm();
    const request = http.expectOne(`${base}/admin/users/2/toggle-status`);
    expect(request.request.responseType).toBe('text');
    request.flush('Estado del usuario actualizado');
    http.expectOne(`${base}/admin/stores`).flush([]);
    http.expectOne(`${base}/admin/users`).flush([]);
    http.expectOne(`${base}/admin/products`).flush([]);
    expect(component.message).toContain('actualizado');
    expect(component.busy).toBe(false);
  });
  it('shows a recoverable error when loading fails', () => {
    component.refresh();
    const requests = http.match((r) => r.url.startsWith(`${base}/admin/`));
    requests[0].flush({}, { status: 403, statusText: 'Forbidden' });
    expect(component.loading).toBe(false);
    expect(component.loaded).toBe(false);
    expect(component.error).toContain('No se pudo cargar');
  });
});
