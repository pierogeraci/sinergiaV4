import { TestBed } from '@angular/core/testing';

import { ZoonAssignPathService } from './zoon-assign-path.service';

describe('ZoonAssignPathService', () => {
  let service: ZoonAssignPathService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ZoonAssignPathService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
