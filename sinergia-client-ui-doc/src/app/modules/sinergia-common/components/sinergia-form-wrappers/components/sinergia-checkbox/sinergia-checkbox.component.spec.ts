import { ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaCheckboxComponent } from './sinergia-checkbox.component';

describe('SinergiaCheckboxComponent', () => {
  let component: SinergiaCheckboxComponent;
  let fixture: ComponentFixture<SinergiaCheckboxComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ SinergiaCheckboxComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaCheckboxComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
