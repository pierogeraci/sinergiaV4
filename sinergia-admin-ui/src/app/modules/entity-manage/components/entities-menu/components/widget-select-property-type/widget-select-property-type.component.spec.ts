import { ComponentFixture, TestBed } from '@angular/core/testing';

import { WidgetSelectPropertyTypeComponent } from './widget-select-property-type.component';

describe('WidgetSelectPropertyTypeComponent', () => {
  let component: WidgetSelectPropertyTypeComponent;
  let fixture: ComponentFixture<WidgetSelectPropertyTypeComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [WidgetSelectPropertyTypeComponent]
    })
    .compileComponents();

    fixture = TestBed.createComponent(WidgetSelectPropertyTypeComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
