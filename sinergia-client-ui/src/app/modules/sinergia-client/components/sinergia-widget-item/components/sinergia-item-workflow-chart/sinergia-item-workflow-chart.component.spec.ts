import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import {SinergiaItemWorkflowChartComponent} from './sinergia-item-workflow-chart.component';

describe('SinergiaItemWorkflowChartComponent', () => {
  let component: SinergiaItemWorkflowChartComponent;
  let fixture: ComponentFixture<SinergiaItemWorkflowChartComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ SinergiaItemWorkflowChartComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaItemWorkflowChartComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
