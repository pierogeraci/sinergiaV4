import { TestBed } from '@angular/core/testing';

import { HttpRuleService } from './http-rule.service';

describe('HttpRuleService', () => {
  let service: HttpRuleService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(HttpRuleService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
