import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonBaseFieldComponent } from './zoon-base-field.component';

describe('ZoonBaseFieldComponent', () => {
  let component: ZoonBaseFieldComponent;
  let fixture: ComponentFixture<ZoonBaseFieldComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ ZoonBaseFieldComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonBaseFieldComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
