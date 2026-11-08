import { ComponentFixture, TestBed } from '@angular/core/testing';

import { WidgetActionsFormComponent } from './widget-actions-form.component';

describe('WidgetActionsFormComponent', () => {
  let component: WidgetActionsFormComponent;
  let fixture: ComponentFixture<WidgetActionsFormComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [WidgetActionsFormComponent]
    })
    .compileComponents();

    fixture = TestBed.createComponent(WidgetActionsFormComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
