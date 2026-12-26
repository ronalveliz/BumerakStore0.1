import { provideRouter } from '@angular/router';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { RequestStoreComponent } from './request-store';

describe('RequestStoreComponent', () => {
  let component: RequestStoreComponent;
  let fixture: ComponentFixture<RequestStoreComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [RequestStoreComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    }).compileComponents();

    fixture = TestBed.createComponent(RequestStoreComponent);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
