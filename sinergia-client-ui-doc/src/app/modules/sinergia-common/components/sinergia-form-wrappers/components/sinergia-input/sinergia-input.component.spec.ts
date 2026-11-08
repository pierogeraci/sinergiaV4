import { ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaInputComponent } from './sinergia-input.component';

describe('SinergiaInputComponent', () => {
  let component: SinergiaInputComponent;
  let fixture: ComponentFixture<SinergiaInputComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ SinergiaInputComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaInputComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
