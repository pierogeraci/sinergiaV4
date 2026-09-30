import { TestBed } from '@angular/core/testing';

import { ZoonCheckViewSpinnerFullPageService } from './zoon-check-view-spinner-full-page.service';

describe('ZoonCheckViewSpinnerFullPageService', () => {
  let service: ZoonCheckViewSpinnerFullPageService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ZoonCheckViewSpinnerFullPageService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
