import { TestBed } from '@angular/core/testing';

import { SinergiaFormValidationService } from './sinergia-form-validation.service';

describe('SinergiaFormValidationService', () => {
  let service: SinergiaFormValidationService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(SinergiaFormValidationService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
