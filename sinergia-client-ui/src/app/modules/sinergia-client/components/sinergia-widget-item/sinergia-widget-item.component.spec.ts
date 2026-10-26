import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaWidgetItemComponent } from './sinergia-widget-item.component';

describe('SinergiaWidgetItemComponent', () => {
  let component: SinergiaWidgetItemComponent;
  let fixture: ComponentFixture<SinergiaWidgetItemComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ SinergiaWidgetItemComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaWidgetItemComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('shows an explicit state when no workflow instance exists', () => {
    component.item = {details: {data: {workflow: []}}} as any;
    expect(component.hasWorkflowInstance()).toBeFalse();
    expect(component.getWorkflowState()).toBe('');
  });

  it('reads the active workflow node from the workflow property', () => {
    component.item = {
      details: {
        data: {workflow: [{state: 'Calcolo protocollo', instanceId: 42}]},
        workflowInstanceId: '42'
      }
    } as any;
    (component as any)._zFormValidationSrv = {
      getFieldValue: (value: any, name?: string) => {
        const first = Array.isArray(value) ? value[0] : value;
        return name ? first?.[name] ?? '' : value;
      }
    } as any;
    expect(component.hasWorkflowInstance()).toBeTrue();
    expect(component.getWorkflowState()).toBe('Calcolo protocollo');
  });
});
