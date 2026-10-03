import { TestBed } from '@angular/core/testing';

import { ManageEntityMenuService } from './manage-entity-menu.service';

describe('ManageEntityMenuService', () => {
  let service: ManageEntityMenuService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ManageEntityMenuService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
