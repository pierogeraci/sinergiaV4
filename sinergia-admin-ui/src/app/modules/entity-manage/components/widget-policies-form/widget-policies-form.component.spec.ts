import {ComponentFixture, TestBed} from '@angular/core/testing';

import {WidgetPolicyFormComponent} from './widget-policies-form.component';

describe('WidgetPolicyFormComponent', () => {
  let component: WidgetPolicyFormComponent;
  let fixture: ComponentFixture<WidgetPolicyFormComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [WidgetPolicyFormComponent]
    })
    .compileComponents();

    fixture = TestBed.createComponent(WidgetPolicyFormComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
