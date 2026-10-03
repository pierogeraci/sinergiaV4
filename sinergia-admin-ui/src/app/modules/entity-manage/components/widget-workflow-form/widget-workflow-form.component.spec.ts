import { ComponentFixture, TestBed } from '@angular/core/testing';

import { WidgetWorkflowFormComponent } from './widget-workflow-form.component';

describe('WidgetWorkflowFormComponent', () => {
  let component: WidgetWorkflowFormComponent;
  let fixture: ComponentFixture<WidgetWorkflowFormComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [WidgetWorkflowFormComponent]
    })
    .compileComponents();

    fixture = TestBed.createComponent(WidgetWorkflowFormComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
