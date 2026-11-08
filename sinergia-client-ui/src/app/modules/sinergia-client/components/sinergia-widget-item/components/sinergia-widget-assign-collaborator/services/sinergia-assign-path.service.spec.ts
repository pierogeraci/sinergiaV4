import { TestBed } from '@angular/core/testing';

import { SinergiaAssignPathService } from './sinergia-assign-path.service';

describe('SinergiaAssignPathService', () => {
  let service: SinergiaAssignPathService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(SinergiaAssignPathService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
