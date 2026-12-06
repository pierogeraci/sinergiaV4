import { TestBed } from '@angular/core/testing';

import { SinergiaTagsListsManageService } from './sinergia-tags-lists-manage.service';

describe('SinergiaTagListsManageService', () => {
  let service: SinergiaTagsListsManageService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(SinergiaTagsListsManageService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
