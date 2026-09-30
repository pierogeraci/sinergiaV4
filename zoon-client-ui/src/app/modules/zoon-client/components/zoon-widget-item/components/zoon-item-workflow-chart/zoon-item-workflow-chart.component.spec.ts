import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import {ZoonItemWorkflowChartComponent} from './zoon-item-workflow-chart.component';

describe('ZoonItemWorkflowChartComponent', () => {
  let component: ZoonItemWorkflowChartComponent;
  let fixture: ComponentFixture<ZoonItemWorkflowChartComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ ZoonItemWorkflowChartComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonItemWorkflowChartComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
