import { provideRouter } from '@angular/router';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ImportProductsComponent } from './import-products';

describe('ImportProductsComponent', () => {
  let component: ImportProductsComponent;
  let fixture: ComponentFixture<ImportProductsComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ImportProductsComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    }).compileComponents();

    fixture = TestBed.createComponent(ImportProductsComponent);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
