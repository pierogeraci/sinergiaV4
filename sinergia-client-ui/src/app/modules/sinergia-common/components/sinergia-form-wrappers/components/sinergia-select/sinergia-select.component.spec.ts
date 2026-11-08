import { ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaSelectComponent } from './sinergia-select.component';

describe('SinergiaSelectComponent', () => {
  let component: SinergiaSelectComponent;
  let fixture: ComponentFixture<SinergiaSelectComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ SinergiaSelectComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaSelectComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
