import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonCheckboxComponent } from './zoon-checkbox.component';

describe('ZoonCheckboxComponent', () => {
  let component: ZoonCheckboxComponent;
  let fixture: ComponentFixture<ZoonCheckboxComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ ZoonCheckboxComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonCheckboxComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
