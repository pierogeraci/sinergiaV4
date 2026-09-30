import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonRecoveryPasswordComponent } from './zoon-recovery-password.component';

describe('ZoonRecoveryPasswordComponent', () => {
  let component: ZoonRecoveryPasswordComponent;
  let fixture: ComponentFixture<ZoonRecoveryPasswordComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ ZoonRecoveryPasswordComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonRecoveryPasswordComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
