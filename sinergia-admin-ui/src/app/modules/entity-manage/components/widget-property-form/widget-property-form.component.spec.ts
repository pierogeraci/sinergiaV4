import { ComponentFixture, TestBed } from '@angular/core/testing';

import { WidgetPropertyFormComponent } from './widget-property-form.component';

describe('WidgetPropertyFormComponent', () => {
  let component: WidgetPropertyFormComponent;
  let fixture: ComponentFixture<WidgetPropertyFormComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [WidgetPropertyFormComponent]
    })
    .compileComponents();

    fixture = TestBed.createComponent(WidgetPropertyFormComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
