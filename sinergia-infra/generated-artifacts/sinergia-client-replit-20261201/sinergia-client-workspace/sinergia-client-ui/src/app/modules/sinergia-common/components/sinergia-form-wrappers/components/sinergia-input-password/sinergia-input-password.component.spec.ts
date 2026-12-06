import { ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaInputPasswordComponent } from './sinergia-input-password.component';

describe('SinergiaInputPasswordComponent', () => {
  let component: SinergiaInputPasswordComponent;
  let fixture: ComponentFixture<SinergiaInputPasswordComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ SinergiaInputPasswordComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaInputPasswordComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
