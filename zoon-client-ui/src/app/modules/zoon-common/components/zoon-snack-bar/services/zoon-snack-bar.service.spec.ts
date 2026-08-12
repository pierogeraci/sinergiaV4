import { TestBed } from '@angular/core/testing';

import { ZoonSnackBarService } from './zoon-snack-bar.service';

describe('ZoonSnackBarService', () => {
  let service: ZoonSnackBarService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ZoonSnackBarService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
