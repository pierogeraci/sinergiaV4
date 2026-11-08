import {ComponentFixture, TestBed} from '@angular/core/testing';

import {SinergiaDateTimePickerComponent} from './sinergia-date-time-picker.component';

describe('SinergiaDateTimePickerComponent', () => {
  let component: SinergiaDateTimePickerComponent;
  let fixture: ComponentFixture<SinergiaDateTimePickerComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ SinergiaDateTimePickerComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaDateTimePickerComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
