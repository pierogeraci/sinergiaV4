import { ComponentFixture, TestBed } from '@angular/core/testing';

import { WidgetRulesFormComponent } from './widget-rules-form.component';

describe('WidgetRulesFormComponent', () => {
  let component: WidgetRulesFormComponent;
  let fixture: ComponentFixture<WidgetRulesFormComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [WidgetRulesFormComponent]
    })
    .compileComponents();

    fixture = TestBed.createComponent(WidgetRulesFormComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
