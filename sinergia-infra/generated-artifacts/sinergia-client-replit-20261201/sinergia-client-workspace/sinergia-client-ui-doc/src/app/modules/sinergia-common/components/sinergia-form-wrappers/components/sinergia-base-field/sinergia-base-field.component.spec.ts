import { ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaBaseFieldComponent } from './sinergia-base-field.component';

describe('SinergiaBaseFieldComponent', () => {
  let component: SinergiaBaseFieldComponent;
  let fixture: ComponentFixture<SinergiaBaseFieldComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ SinergiaBaseFieldComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaBaseFieldComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
