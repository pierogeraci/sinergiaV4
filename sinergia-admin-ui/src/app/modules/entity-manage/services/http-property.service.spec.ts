import { TestBed } from '@angular/core/testing';

import { HttpPropertyService } from './http-property.service';

describe('HttpPropertyService', () => {
  let service: HttpPropertyService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(HttpPropertyService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
