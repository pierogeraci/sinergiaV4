import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonInputPasswordComponent } from './zoon-input-password.component';

describe('ZoonInputPasswordComponent', () => {
  let component: ZoonInputPasswordComponent;
  let fixture: ComponentFixture<ZoonInputPasswordComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ ZoonInputPasswordComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonInputPasswordComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
