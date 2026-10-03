import { TestBed } from '@angular/core/testing';

import { HttpApplicationRoleService } from './http-application-role.service';

describe('HttpApplicationRoleService', () => {
  let service: HttpApplicationRoleService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(HttpApplicationRoleService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
