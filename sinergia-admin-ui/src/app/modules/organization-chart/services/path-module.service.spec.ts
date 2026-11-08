import { TestBed } from '@angular/core/testing';

import { PathModuleService } from './path-module.service';

describe('PathModuleService', () => {
  let service: PathModuleService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(PathModuleService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
