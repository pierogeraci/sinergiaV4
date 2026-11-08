import { ComponentFixture, TestBed } from '@angular/core/testing';

import { WidgetOrganizationChartHomeComponent } from './widget-organization-chart-home.component';

describe('WidgetOrganizationChartHomeComponent', () => {
  let component: WidgetOrganizationChartHomeComponent;
  let fixture: ComponentFixture<WidgetOrganizationChartHomeComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [WidgetOrganizationChartHomeComponent]
    })
    .compileComponents();

    fixture = TestBed.createComponent(WidgetOrganizationChartHomeComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
