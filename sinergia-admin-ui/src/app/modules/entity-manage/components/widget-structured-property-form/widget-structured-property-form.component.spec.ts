import { ComponentFixture, TestBed } from '@angular/core/testing';

import { WidgetStructuredPropertyFormComponent } from './widget-structured-property-form.component';

describe('WidgetStructuredPropertyFormComponent', () => {
  let component: WidgetStructuredPropertyFormComponent;
  let fixture: ComponentFixture<WidgetStructuredPropertyFormComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [WidgetStructuredPropertyFormComponent]
    })
    .compileComponents();

    fixture = TestBed.createComponent(WidgetStructuredPropertyFormComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
