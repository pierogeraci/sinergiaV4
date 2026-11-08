import { TestBed } from '@angular/core/testing';

import { ManageOrganizationChartMenuService } from './manage-organization-chart-menu.service';

describe('ManageOrganizationChartMenuService', () => {
  let service: ManageOrganizationChartMenuService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ManageOrganizationChartMenuService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
