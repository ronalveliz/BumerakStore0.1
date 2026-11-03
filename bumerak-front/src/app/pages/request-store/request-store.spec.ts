import { ComponentFixture, TestBed } from '@angular/core/testing';
import { RequestStore } from './request-store';

describe('RequestStore', () => {
  let component: RequestStore;
  let fixture: ComponentFixture<RequestStore>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [RequestStore],
    }).compileComponents();

    fixture = TestBed.createComponent(RequestStore);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
