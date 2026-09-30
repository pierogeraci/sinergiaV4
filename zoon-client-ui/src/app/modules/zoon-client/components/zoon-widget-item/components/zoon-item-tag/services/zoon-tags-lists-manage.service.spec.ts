import { TestBed } from '@angular/core/testing';

import { ZoonTagsListsManageService } from './zoon-tags-lists-manage.service';

describe('ZoonTagListsManageService', () => {
  let service: ZoonTagsListsManageService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ZoonTagsListsManageService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
