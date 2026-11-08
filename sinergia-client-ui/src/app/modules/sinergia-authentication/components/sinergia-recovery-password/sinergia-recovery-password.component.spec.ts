import { ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaRecoveryPasswordComponent } from './sinergia-recovery-password.component';

describe('SinergiaRecoveryPasswordComponent', () => {
  let component: SinergiaRecoveryPasswordComponent;
  let fixture: ComponentFixture<SinergiaRecoveryPasswordComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ SinergiaRecoveryPasswordComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaRecoveryPasswordComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
