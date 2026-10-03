import { TestBed } from '@angular/core/testing';

import { SecondHeaderService } from './second-header.service';

describe('SecondHeaderService', () => {
  let service: SecondHeaderService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(SecondHeaderService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
