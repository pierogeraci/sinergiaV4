import { TestBed } from '@angular/core/testing';

import { SinergiaSnackBarService } from './sinergia-snack-bar.service';

describe('SinergiaSnackBarService', () => {
  let service: SinergiaSnackBarService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(SinergiaSnackBarService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
