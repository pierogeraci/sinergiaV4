import {ComponentFixture, TestBed} from '@angular/core/testing';

import {ZoonDateTimePickerComponent} from './zoon-date-time-picker.component';

describe('ZoonDateTimePickerComponent', () => {
  let component: ZoonDateTimePickerComponent;
  let fixture: ComponentFixture<ZoonDateTimePickerComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ ZoonDateTimePickerComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonDateTimePickerComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
