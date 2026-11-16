import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ImportProducts } from './import-products';

describe('ImportProducts', () => {
  let component: ImportProducts;
  let fixture: ComponentFixture<ImportProducts>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ImportProducts],
    }).compileComponents();

    fixture = TestBed.createComponent(ImportProducts);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
