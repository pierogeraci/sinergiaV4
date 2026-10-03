import { TestBed } from '@angular/core/testing';

import { PathRuleService } from './path-rule.service';

describe('PathRuleService', () => {
  let service: PathRuleService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(PathRuleService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
