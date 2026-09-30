import { TestBed } from '@angular/core/testing';

import { ZoonFormValidationService } from './zoon-form-validation.service';

describe('ZoonFormValidationService', () => {
  let service: ZoonFormValidationService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ZoonFormValidationService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
