import { TestBed } from '@angular/core/testing';

import { SinergiaClientManageViewHeaderService } from './sinergia-client-manage-view-header.service';

describe('SinergiaClientManageViewHeaderService', () => {
  let service: SinergiaClientManageViewHeaderService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(SinergiaClientManageViewHeaderService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
