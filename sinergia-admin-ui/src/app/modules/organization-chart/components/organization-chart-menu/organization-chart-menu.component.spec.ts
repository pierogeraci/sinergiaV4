import { ComponentFixture, TestBed } from '@angular/core/testing';

import { OrganizationChartMenuComponent } from './organization-chart-menu.component';

describe('OrganizationChartMenuComponent', () => {
  let component: OrganizationChartMenuComponent;
  let fixture: ComponentFixture<OrganizationChartMenuComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [OrganizationChartMenuComponent]
    })
    .compileComponents();

    fixture = TestBed.createComponent(OrganizationChartMenuComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
