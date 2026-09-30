import { TestBed } from '@angular/core/testing';

import { ZoonClientManageViewHeaderService } from './zoon-client-manage-view-header.service';

describe('ZoonClientManageViewHeaderService', () => {
  let service: ZoonClientManageViewHeaderService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ZoonClientManageViewHeaderService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
